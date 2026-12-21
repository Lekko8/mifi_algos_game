package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {

    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        List<Unit> suitableUnits = new ArrayList<>();
        if (unitsByRow == null || unitsByRow.isEmpty()) {
            return suitableUnits;
        }

        int rowsCount = unitsByRow.size();

        // Для каждого слоя по x (каждый список в unitsByRow) храним y-координаты
        // живых юнитов этого слоя. Это позволяет проверять наличие блокера за O(1).
        List<Set<Integer>> occupiedYByRow = new ArrayList<>(rowsCount);
        for (int i = 0; i < rowsCount; i++) {
            Set<Integer> occupiedY = new HashSet<>();
            List<Unit> row = unitsByRow.get(i);
            if (row != null) {
                for (Unit unit : row) {
                    if (unit != null && unit.isAlive()) {
                        occupiedY.add(unit.getyCoordinate());
                    }
                }
            }
            occupiedYByRow.add(occupiedY);
        }

        // Направление, в котором от цели находится атакующая армия:
        // isLeftArmyTarget == true  -> левая армия (x = 0..2) атакуется справа,
        //                              блокер находится в слое i + 1;
        // isLeftArmyTarget == false -> правая армия (x = 24..26) атакуется слева,
        //                              блокер находится в слое i - 1.
        int blockerOffset = isLeftArmyTarget ? 1 : -1;

        for (int i = 0; i < rowsCount; i++) {
            List<Unit> row = unitsByRow.get(i);
            if (row == null) {
                continue;
            }

            int blockerRowIndex = i + blockerOffset;
            boolean hasBlockerRow = blockerRowIndex >= 0 && blockerRowIndex < rowsCount;
            Set<Integer> blockers = hasBlockerRow
                    ? occupiedYByRow.get(blockerRowIndex)
                    : Collections.emptySet();

            for (Unit unit : row) {
                if (unit == null || !unit.isAlive()) {
                    continue;
                }
                // Юнит подходит для атаки, если в соседнем слое в сторону атакующей
                // армии нет живого юнита с той же y-координатой.
                if (!hasBlockerRow || !blockers.contains(unit.getyCoordinate())) {
                    suitableUnits.add(unit);
                }
            }
        }

        return suitableUnits;
    }
}
