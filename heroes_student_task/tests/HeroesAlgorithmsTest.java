import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.Program;
import com.battle.heroes.util.GameSpeedUtil;
import programs.GeneratePresetImpl;
import programs.SimulateBattleImpl;
import programs.SuitableForAttackUnitsFinderImpl;
import programs.UnitTargetPathFinderImpl;

import java.lang.reflect.Field;
import java.util.*;

public class HeroesAlgorithmsTest {
    static Unit u(String name, String type, int hp, int atk, int cost, int x, int y) {
        return new Unit(name, type, hp, atk, cost, "Close combat",
                new HashMap<>(), new HashMap<>(), x, y);
    }

    static int[] bfs(int sx, int sy, int gx, int gy, boolean[][] blocked) {
        int W = 27, H = 21;
        int[][] d = new int[W][H];
        for (int[] r : d) Arrays.fill(r, -1);
        ArrayDeque<int[]> q = new ArrayDeque<>();
        d[sx][sy] = 0;
        q.add(new int[]{sx, sy});
        int[][] dirs = {{-1,0},{1,0},{0,-1},{0,1},{-1,-1},{1,1},{-1,1},{1,-1}};
        while (!q.isEmpty()) {
            int[] c = q.poll();
            if (c[0] == gx && c[1] == gy) return new int[]{d[c[0]][c[1]], 0};
            for (int[] dir : dirs) {
                int nx = c[0] + dir[0], ny = c[1] + dir[1];
                if (nx < 0 || nx >= W || ny < 0 || ny >= H) continue;
                if (nx != gx || ny != gy) if (blocked[nx][ny]) continue;
                if (d[nx][ny] == -1) {
                    d[nx][ny] = d[c[0]][c[1]] + 1;
                    q.add(new int[]{nx, ny});
                }
            }
        }
        return null;
    }

    static void testSuitable() {
        SuitableForAttackUnitsFinderImpl f = new SuitableForAttackUnitsFinderImpl();
        Unit a0 = u("a0", "A", 10, 1, 1, 0, 0);
        Unit a1 = u("a1", "A", 10, 1, 1, 0, 1);
        Unit b0 = u("b0", "B", 10, 1, 1, 1, 0);
        Unit c0 = u("c0", "C", 10, 1, 1, 2, 0);
        Unit c1 = u("c1", "C", 10, 1, 1, 2, 1);
        Unit deadC = u("deadC", "C", 10, 1, 1, 2, 2);
        deadC.setAlive(false);
        Unit c2deadBlocker = u("c2d", "C", 10, 1, 1, 2, 3);
        c2deadBlocker.setAlive(false);
        Unit a3 = u("a3", "A", 10, 1, 1, 0, 3);
        Unit b3 = u("b3", "B", 10, 1, 1, 1, 3);
        b3.setAlive(false);

        List<List<Unit>> leftRows = List.of(
                List.of(a0, a1, a3),
                List.of(b0, b3),
                List.of(c0, c1, deadC, c2deadBlocker)
        );
        Set<Unit> left = new HashSet<>(f.getSuitableUnits(leftRows, true));
        Set<Unit> expLeft = new HashSet<>(List.of(c0, c1, a1, a3));
        check("suitable left", left.equals(expLeft), left + " != " + expLeft);

        // right army rows x=24..26 ascending; attacker on left
        Unit r24y0 = u("r24y0", "A", 10, 1, 1, 24, 0);
        Unit r25y0 = u("r25y0", "A", 10, 1, 1, 25, 0);
        Unit r26y0 = u("r26y0", "A", 10, 1, 1, 26, 0);
        Unit r24y1 = u("r24y1", "A", 10, 1, 1, 24, 1);
        Unit r26y2 = u("r26y2", "A", 10, 1, 1, 26, 2);
        List<List<Unit>> rightRows = List.of(
                List.of(r24y0, r24y1),
                List.of(r25y0),
                List.of(r26y0, r26y2)
        );
        Set<Unit> right = new HashSet<>(f.getSuitableUnits(rightRows, false));
        Set<Unit> expRight = new HashSet<>(List.of(r24y0, r24y1, r26y2));
        check("suitable right", right.equals(expRight), right + " != " + expRight);

        check("suitable empty", f.getSuitableUnits(List.of(List.of(), List.of(), List.of()), true).isEmpty(), "not empty");
        check("suitable null", f.getSuitableUnits(null, true).isEmpty(), "not empty");
    }

    static void testGenerate() {
        List<Unit> available = new ArrayList<>(List.of(
                u("Knight", "Knight", 30, 5, 50, 0, 0),
                u("Swordsman", "Swordsman", 20, 4, 40, 0, 0),
                u("Pikeman", "Pikeman", 15, 3, 30, 0, 0),
                u("Archer", "Archer", 10, 2, 20, 0, 0)
        ));
        List<Unit> snapshot = new ArrayList<>(available);
        Army army = new GeneratePresetImpl().generate(available, 1500);
        int totalCost = 0, totalAttack = 0, totalHealth = 0;
        Map<String, Integer> counts = new HashMap<>();
        Set<String> coords = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (Unit unit : army.getUnits()) {
            totalCost += unit.getCost();
            totalAttack += unit.getBaseAttack();
            totalHealth += unit.getHealth();
            counts.merge(unit.getUnitType(), 1, Integer::sum);
            check("coord unique", coords.add(unit.getxCoordinate() + "," + unit.getyCoordinate()), "dup coord");
            check("coord bounds", unit.getxCoordinate() >= 0 && unit.getxCoordinate() <= 2 && unit.getyCoordinate() >= 0 && unit.getyCoordinate() <= 20, "bad coord " + unit.getxCoordinate() + "," + unit.getyCoordinate());
            check("name unique", names.add(unit.getName()), "dup name " + unit.getName());
            check("name format", unit.getName().matches(unit.getUnitType() + " \\d+"), "bad name " + unit.getName());
        }
        check("generate cost <= 1500", totalCost <= 1500, "cost " + totalCost);
        check("generate points", army.getPoints() == totalCost, "points " + army.getPoints() + " vs " + totalCost);
        for (var e : counts.entrySet()) check("type limit", e.getValue() <= 11, "too many " + e);
        check("generate stats", totalAttack == 150 && totalHealth == 805, "atk=" + totalAttack + " hp=" + totalHealth + " counts=" + counts);
        check("generate input intact", available.equals(snapshot), "input mutated");
        check("generate standard counts", counts.get("Knight") == 11 && counts.get("Swordsman") == 11 && counts.get("Pikeman") == 11 && counts.get("Archer") == 9, "counts=" + counts);

        Army all = new GeneratePresetImpl().generate(List.of(
                u("Knight", "Knight", 30, 5, 50, 0, 0),
                u("Swordsman", "Swordsman", 20, 4, 40, 0, 0),
                u("Pikeman", "Pikeman", 15, 3, 30, 0, 0),
                u("Archer", "Archer", 10, 2, 20, 0, 0)
        ), 1_000_000);
        check("generate all 44", all.getUnits().size() == 44, "size=" + all.getUnits().size());
        // efficiency ratio ordering test
        Unit strong = u("Str", "Strong", 1, 100, 10, 0, 0);
        Unit tank = u("Tank", "Tank", 100, 1, 10, 0, 0);
        Army eff = new GeneratePresetImpl().generate(List.of(tank, strong), 25);
        check("ratio greedy", eff.getUnits().size() == 2 && eff.getUnits().get(0).getUnitType().equals("Strong") && eff.getUnits().get(1).getUnitType().equals("Strong"), "wrong choice " + eff.getUnits().stream().map(Unit::getUnitType).toList());
        Army empty = new GeneratePresetImpl().generate(null, 1500);
        check("generate null", empty != null && empty.getUnits().isEmpty() && empty.getPoints() == 0, "bad null");
    }

    static void testPath() {
        UnitTargetPathFinderImpl pf = new UnitTargetPathFinderImpl();
        Unit atk = u("atk", "A", 10, 1, 1, 1, 2);
        Unit tgt = u("tgt", "B", 10, 1, 1, 0, 0);
        List<Edge> path = pf.getTargetPath(atk, tgt, List.of(atk, tgt));
        System.out.println("path no obstacles: " + path.stream().map(e -> "(" + e.getX() + "," + e.getY() + ")").toList());
        check("path len no obs", path.size() == 3, "len " + path.size());
        check("path starts/ends", sameCell(path.get(0), 1, 2) && sameCell(path.get(path.size() - 1), 0, 0), "bad endpoints");

        // Unreachable full wall at x=10
        List<Unit> wall = new ArrayList<>();
        for (int y = 0; y < 21; y++) wall.add(u("w" + y, "W", 10, 1, 1, 10, y));
        Unit atkRight = u("atkRight", "A", 10, 1, 1, 12, 2);
        wall.add(atkRight);
        wall.add(tgt);
        List<Edge> none = pf.getTargetPath(atkRight, tgt, wall);
        check("path unreachable", none.isEmpty(), "expected empty got " + none.size());

        // Dead units do not block; target and attacker cells ignored
        Unit dead = u("dead", "D", 10, 1, 1, 1, 1);
        dead.setAlive(false);
        Unit sameAsStart = u("startDup", "D", 10, 1, 1, 1, 2);
        List<Edge> path2 = pf.getTargetPath(atk, tgt, List.of(atk, tgt, dead, sameAsStart));
        check("path ignore dead/start", path2.size() == 3, "len " + path2.size());

        // Random obstacles compare shortest length with BFS
        Random rnd = new Random(42);
        for (int iter = 0; iter < 300; iter++) {
            boolean[][] blocked = new boolean[27][21];
            List<Unit> units = new ArrayList<>();
            int sx = rnd.nextInt(27), sy = rnd.nextInt(21);
            int gx = rnd.nextInt(27), gy = rnd.nextInt(21);
            for (int k = 0; k < 150; k++) {
                int x = rnd.nextInt(27), y = rnd.nextInt(21);
                if ((x == sx && y == sy) || (x == gx && y == gy)) continue;
                if (!blocked[x][y]) {
                    blocked[x][y] = true;
                    units.add(u("o" + k, "O", 10, 1, 1, x, y));
                }
            }
            Unit a = u("a", "A", 10, 1, 1, sx, sy);
            Unit g = u("g", "B", 10, 1, 1, gx, gy);
            units.add(a); units.add(g);
            List<Edge> p = pf.getTargetPath(a, g, units);
            int[] ref = bfs(sx, sy, gx, gy, blocked);
            if (ref == null) {
                check("random unreachable", p.isEmpty(), "iter " + iter);
            } else {
                int expectedSteps = ref[0];
                check("random reachable", !p.isEmpty(), "iter " + iter + " got empty expected " + expectedSteps);
                check("random length", p.size() == expectedSteps + 1, "iter " + iter + " len " + p.size() + " expected " + (expectedSteps + 1));
                check("random start", sameCell(p.get(0), sx, sy), "start");
                check("random goal", sameCell(p.get(p.size() - 1), gx, gy), "goal");
                for (int i = 0; i < p.size(); i++) {
                    Edge e = p.get(i);
                    check("path in bounds", e.getX() >= 0 && e.getX() < 27 && e.getY() >= 0 && e.getY() < 21, "bounds");
                    if (i > 0) {
                        Edge prev = p.get(i - 1);
                        check("path step", Math.max(Math.abs(e.getX() - prev.getX()), Math.abs(e.getY() - prev.getY())) == 1, "step");
                    }
                    if (blocked[e.getX()][e.getY()]) check("path avoids blocked", false, "blocked cell at " + i);
                }
            }
        }
        // Same cell
        Unit same = u("same", "A", 10, 1, 1, 2, 2);
        List<Edge> sp = pf.getTargetPath(same, u("s2", "B", 10, 1, 1, 2, 2), List.of(same));
        check("same cell path", sp.size() == 1 && sameCell(sp.get(0), 2, 2), "same cell");
    }

    static boolean sameCell(Edge e, int x, int y) { return e.getX() == x && e.getY() == y; }
    static void check(String name, boolean ok, String msg) {
        if (!ok) throw new AssertionError(name + ": " + msg);
    }

    static class MockProgram extends Program {
        Runnable attackAction;
        MockProgram(Unit unit, Army ally, Army enemy, Runnable action) {
            super(unit, ally, enemy, new GameSpeedUtil(0));
            this.attackAction = action;
        }
        @Override public Unit attack() throws InterruptedException {
            attackAction.run();
            return null;
        }
    }

    static class KillProgram extends Program {
        Unit fixedTarget;
        List<String> log;
        KillProgram(Unit unit, Army ally, Army enemy, Unit target, List<String> log) {
            super(unit, ally, enemy, new GameSpeedUtil(0));
            this.fixedTarget = target;
            this.log = log;
        }
        @Override public Unit attack() throws InterruptedException {
            log.add(unit.getName());
            Unit target = fixedTarget;
            if (target == null || !target.isAlive()) {
                for (Unit e : enemyArmy.getUnits()) if (e.isAlive()) { target = e; break; }
            }
            if (target != null && target.isAlive()) {
                target.setAlive(false);
                return target;
            }
            return null;
        }
    }

    static void testSimulate() throws Exception {
        List<String> attackSequence = new ArrayList<>();
        List<String> logSequence = new ArrayList<>();
        Army player = new Army();
        Army computer = new Army();
        Unit p1 = u("P1", "A", 10, 10, 1, 0, 0);
        Unit p2 = u("P2", "A", 10, 9, 1, 0, 1);
        Unit c1 = u("C1", "B", 10, 8, 1, 24, 0);
        Unit c2 = u("C2", "B", 10, 7, 1, 24, 1);
        player.setUnits(new ArrayList<>(List.of(p2, p1))); // unsorted
        computer.setUnits(new ArrayList<>(List.of(c2, c1)));
        p1.setProgram(new KillProgram(p1, player, computer, c1, attackSequence));
        p2.setProgram(new KillProgram(p2, player, computer, c1, attackSequence));
        c1.setProgram(new KillProgram(c1, computer, player, p2, attackSequence));
        c2.setProgram(new KillProgram(c2, computer, player, p2, attackSequence));
        SimulateBattleImpl sim = new SimulateBattleImpl();
        Field field = SimulateBattleImpl.class.getDeclaredField("printBattleLog");
        field.setAccessible(true);
        field.set(sim, (PrintBattleLog) (attacker, target) -> logSequence.add(attacker.getName() + "->" + (target == null ? "null" : target.getName())));
        sim.simulate(player, computer);
        System.out.println("simulate seq: " + attackSequence + " logs: " + logSequence);
        // Round1: P1 (atk10) kills C1; computer skips dead C1, C2 kills P2; next P2 dead, no computer -> end round.
        // Round2: P1 kills C2 (fallback target) -> battle over.
        check("simulate seq", attackSequence.equals(List.of("P1", "C2", "P1")), "seq " + attackSequence);
        check("simulate logs", logSequence.equals(List.of("P1->C1", "C2->P2", "P1->C2")), "logs " + logSequence);

        // Test alternating skip dead without killing attacker-side target too early + finish round after wipe
        List<String> seq2 = new ArrayList<>();
        List<String> logs2 = new ArrayList<>();
        Army pa = new Army(); Army ca = new Army();
        Unit a1 = u("A1", "A", 10, 100, 1, 0, 0);
        Unit a2 = u("A2", "A", 10, 1, 1, 0, 1);
        Unit b1 = u("B1", "B", 10, 1, 1, 24, 0);
        pa.setUnits(new ArrayList<>(List.of(a2, a1)));
        ca.setUnits(new ArrayList<>(List.of(b1)));
        a1.setProgram(new KillProgram(a1, pa, ca, b1, seq2));
        a2.setProgram(new MockProgram(a2, pa, ca, () -> seq2.add("A2")));
        b1.setProgram(new MockProgram(b1, ca, pa, () -> seq2.add("B1")));
        SimulateBattleImpl sim2 = new SimulateBattleImpl();
        field.set(sim2, (PrintBattleLog) (attacker, target) -> logs2.add(attacker.getName() + "->" + (target == null ? "null" : target.getName())));
        sim2.simulate(pa, ca);
        System.out.println("simulate2 seq: " + seq2 + " logs: " + logs2);
        check("simulate2 seq", seq2.equals(List.of("A1", "A2")), "seq2 " + seq2);
        check("simulate2 logs", logs2.equals(List.of("A1->B1", "A2->null")), "logs2 " + logs2);

        // Empty army returns immediately
        Army empty = new Army();
        List<String> seq3 = new ArrayList<>();
        SimulateBattleImpl sim3 = new SimulateBattleImpl();
        Unit x = u("X", "A", 10, 10, 1, 0, 0);
        x.setProgram(new MockProgram(x, pa, ca, () -> seq3.add("X")));
        pa.setUnits(new ArrayList<>(List.of(x)));
        sim3.simulate(pa, empty);
        check("simulate empty", seq3.isEmpty(), "acted on empty");
    }

    public static void main(String[] args) throws Exception {
        testSuitable();
        System.out.println("Suitable OK");
        testGenerate();
        System.out.println("Generate OK");
        testPath();
        System.out.println("Path OK");
        testSimulate();
        System.out.println("Simulate OK");
        System.out.println("ALL TESTS PASSED");
    }
}
