package nye.progtech.service;

import nye.progtech.model.map.Direction;
import nye.progtech.model.map.ExitSide;
import nye.progtech.model.map.GridCoordinate;
import nye.progtech.model.map.Level;
import nye.progtech.model.map.Obstacles;
import nye.progtech.model.map.TargetGoal;
import nye.progtech.model.map.Vehicle;

import java.util.List;

// A mozgás érvényességét ellenőrzi a GameSession helyett: a pálya határait,
// az akadályokat és a jármű-ütközéseket vizsgálja. A GameSession a lépések
// szimulációja közben hívja; a szabályok a SavedVehicleValidator-ban használt
// logikával rokonok, de itt a járművek "tervezett" pozícióit is figyelembe
// veszi (a lépéssorozat közbenső állapotait is).
final class MoveRules {
    private MoveRules() {
    }

    // Azt ellenőrzi, hogy a jármű a megadott pozícióba mozdulása
    // lehetséges-e: minden új cellára a táblahatárt, az akadályokat
    // és a többi járművel való ütközést vizsgálja. Hibánál magyar
    // magyarázó szöveget ad vissza, siker esetén null-t.
    static String movementProblem(
            Level level,
            List<Vehicle> currentVehicles,
            int vehicleIndex,
            Vehicle vehicle,
            int row,
            int column,
            Direction direction
    ) {
        TargetGoal goal = vehicle.target()
                ? level.targetGoal(vehicle.targetOwner()) : null;
        // A céljármű az saját kijárat-celláján "kívül" is állhat; ez az
        // egyetlen megengedett táblán-kívüli pozíció.
        boolean targetLeavingThroughExit = goal != null
                && ((direction == Direction.RIGHT && goal.exitSide() == ExitSide.RIGHT)
                    || (direction == Direction.LEFT && goal.exitSide() == ExitSide.LEFT))
                && row == goal.exitCoordinate().rowIndex(level.rowCount());

        for (Obstacles.Cell occupiedCell : vehicle.occupiedCellsAt(row, column)) {
            int occupiedRow = occupiedCell.row();
            int occupiedColumn = occupiedCell.column();
            if (occupiedRow < 0 || occupiedRow >= level.rowCount()) {
                return "A mozgás kilépne a pálya szélén.";
            }
            if (occupiedColumn < 0 || occupiedColumn >= level.columnCount()) {
                if (targetLeavingThroughExit
                        && goal.isExitCell(occupiedRow, occupiedColumn,
                                level.rowCount(), level.columnCount())) {
                    // A céljármű a saját kijárat-celláján áthaladhat.
                    continue;
                }
                return "A mozgás kilépne a pálya szélén, nem a kijáraton keresztül.";
            }
            if (level.obstacles().cells().contains(
                    new Obstacles.Cell(occupiedRow, occupiedColumn))) {
                return "A mozgás akadályba ütközne a "
                        + GridCoordinate.fromGrid(occupiedRow, occupiedColumn,
                                level.rowCount(), level.columnCount())
                        + " mezőn.";
            }
            for (int otherIndex = 0; otherIndex < currentVehicles.size(); otherIndex++) {
                if (otherIndex != vehicleIndex
                        && currentVehicles.get(otherIndex)
                                .occupies(occupiedRow, occupiedColumn)) {
                    return "A mozgás egy másik autóval ütközne a "
                            + GridCoordinate.fromGrid(occupiedRow, occupiedColumn,
                                    level.rowCount(), level.columnCount())
                            + " mezőn.";
                }
            }
        }
        return null;
    }
}
