package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GeneratePresetImpl implements GeneratePreset {

    private static final int MAX_UNITS_PER_TYPE = 11;
    private static final int LEFT_ARMY_COLUMNS = 3;
    private static final int BOARD_HEIGHT = 21;
    private static final int LEFT_ARMY_CELLS = LEFT_ARMY_COLUMNS * BOARD_HEIGHT;

    /**
     * Сортировка типов юнитов по убыванию эффективности:
     * сначала по отношению атаки к стоимости, затем по отношению здоровья к стоимости.
     * Отношения сравниваются умножением, чтобы избежать погрешностей double.
     */
    private static final Comparator<Unit> EFFICIENCY_COMPARATOR = (first, second) -> {
        long attackLeft = (long) second.getBaseAttack() * first.getCost();
        long attackRight = (long) first.getBaseAttack() * second.getCost();
        int byAttack = Long.compare(attackLeft, attackRight);
        if (byAttack != 0) {
            return byAttack;
        }

        long healthLeft = (long) second.getHealth() * first.getCost();
        long healthRight = (long) first.getHealth() * second.getCost();
        return Long.compare(healthLeft, healthRight);
    };

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        Army army = new Army();
        if (unitList == null || unitList.isEmpty() || maxPoints <= 0) {
            army.setPoints(0);
            return army;
        }

        List<Unit> sortedTypes = new ArrayList<>(unitList.size());
        for (Unit unit : unitList) {
            if (unit != null) {
                sortedTypes.add(unit);
            }
        }
        sortedTypes.sort(EFFICIENCY_COMPARATOR);

        Map<String, Integer> countByType = new HashMap<>();
        int remainingPoints = maxPoints;
        int totalPoints = 0;
        int placedCells = 0;

        for (Unit prototype : sortedTypes) {
            if (remainingPoints <= 0 || placedCells >= LEFT_ARMY_CELLS) {
                break;
            }

            int cost = prototype.getCost();
            if (cost <= 0) {
                continue;
            }

            String unitType = prototype.getUnitType();
            int alreadyTaken = countByType.getOrDefault(unitType, 0);
            int availableByType = MAX_UNITS_PER_TYPE - alreadyTaken;
            if (availableByType <= 0) {
                continue;
            }

            int affordable = remainingPoints / cost;
            int toTake = Math.min(availableByType, affordable);
            for (int i = 0; i < toTake && placedCells < LEFT_ARMY_CELLS; i++) {
                int ordinal = alreadyTaken + i + 1;
                int[] coordinates = coordinatesForCell(placedCells++);
                Unit newUnit = new Unit(
                        unitType + " " + ordinal,
                        unitType,
                        prototype.getHealth(),
                        prototype.getBaseAttack(),
                        cost,
                        prototype.getAttackType(),
                        prototype.getAttackBonuses(),
                        prototype.getDefenceBonuses(),
                        coordinates[0],
                        coordinates[1]
                );
                army.getUnits().add(newUnit);
                remainingPoints -= cost;
                totalPoints += cost;
            }

            countByType.put(unitType, alreadyTaken + toTake);
        }

        army.setPoints(totalPoints);
        return army;
    }

    /**
     * Детерминированно распределяет юнитов по левой части поля (x = 0..2, y = 0..20),
     * заполняя сначала переднюю линию x = 2, затем x = 1 и x = 0.
     * Все координаты различны, поэтому юниты не перекрываются.
     */
    private static int[] coordinatesForCell(int cellIndex) {
        int columnFromFront = cellIndex / BOARD_HEIGHT;
        int y = cellIndex % BOARD_HEIGHT;
        int x = LEFT_ARMY_COLUMNS - 1 - columnFromFront;
        return new int[]{x, y};
    }
}
