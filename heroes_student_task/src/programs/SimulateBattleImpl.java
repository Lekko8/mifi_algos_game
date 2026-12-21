package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SimulateBattleImpl implements SimulateBattle {
    private PrintBattleLog printBattleLog; // Позволяет логировать. Использовать после каждой атаки юнита

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        if (playerArmy == null || computerArmy == null) {
            return;
        }

        // Атака юнитов не меняется в ходе боя, поэтому достаточно отсортировать
        // каждый список один раз: в каждом раунде живые юниты будут идти в том же
        // порядке по убыванию базовой атаки.
        List<Unit> playerUnits = sortedByAttackDescending(playerArmy.getUnits());
        List<Unit> computerUnits = sortedByAttackDescending(computerArmy.getUnits());

        while (hasAliveUnit(playerUnits) && hasAliveUnit(computerUnits)) {
            int playerIndex = 0;
            int computerIndex = 0;

            // В рамках раунда ходы чередуются: игрок, компьютер, игрок, компьютер...
            // Если у одной из армий больше нет живых юнитов, оставшиеся юниты второй
            // армии продолжают ходить, пока не завершат раунд.
            while (true) {
                Unit playerUnit = null;
                while (playerIndex < playerUnits.size()) {
                    Unit candidate = playerUnits.get(playerIndex++);
                    if (candidate.isAlive()) {
                        playerUnit = candidate;
                        break;
                    }
                }
                if (playerUnit != null) {
                    performAttack(playerUnit);
                }

                Unit computerUnit = null;
                while (computerIndex < computerUnits.size()) {
                    Unit candidate = computerUnits.get(computerIndex++);
                    if (candidate.isAlive()) {
                        computerUnit = candidate;
                        break;
                    }
                }
                if (computerUnit != null) {
                    performAttack(computerUnit);
                }

                if (playerUnit == null && computerUnit == null) {
                    break;
                }
            }
        }
    }

    private void performAttack(Unit attackingUnit) throws InterruptedException {
        Unit target = attackingUnit.getProgram().attack();
        if (printBattleLog != null) {
            printBattleLog.printBattleLog(attackingUnit, target);
        }
    }

    private static List<Unit> sortedByAttackDescending(List<Unit> units) {
        List<Unit> result = new ArrayList<>();
        if (units != null) {
            for (Unit unit : units) {
                if (unit != null) {
                    result.add(unit);
                }
            }
        }
        result.sort(Comparator.comparingInt(Unit::getBaseAttack).reversed());
        return result;
    }

    private static boolean hasAliveUnit(List<Unit> units) {
        for (Unit unit : units) {
            if (unit.isAlive()) {
                return true;
            }
        }
        return false;
    }
}
