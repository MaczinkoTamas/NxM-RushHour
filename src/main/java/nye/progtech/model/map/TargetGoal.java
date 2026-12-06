package nye.progtech.model.map;

import java.util.Objects;

// Egy játékos célját leíró immutable értékobjektum: melyik jármű,
// melyik oldalon és milyen koordinátán éri el a pálya szélét.
// A Level.targetGoal(owner) gyártja a pálya adataiból.

public record TargetGoal(
        // A cél tulajdonosa: HUMAN (ember) vagy AI (bot).
        TargetOwner owner,
        // A céljármű azonosítója (pl. "RR" az emberé, "BB" az AI-é).
        String vehicleId,
        // A cél felé mutató táblaél.
        ExitSide exitSide,
        // A kijárat koordinátája a felhasználói jelölésrendszerben.
        GridCoordinate exitCoordinate
) {
    // Validálja, hogy egyik mező sem null.
    public TargetGoal {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(vehicleId, "vehicleId");
        Objects.requireNonNull(exitSide, "exitSide");
        Objects.requireNonNull(exitCoordinate, "exitCoordinate");
    }

    // Megmondja, hogy az adott jármű éppen a céljánál áll-e: a cél sorában
    // kell lennie, és a vízszintes oldalon a jármű vége el kell érje a táblaszélt.
    public boolean isAtExit(Vehicle vehicle, int rowCount, int columnCount) {
        if (vehicle.targetOwner() != owner
                || vehicle.row() != exitCoordinate.rowIndex(rowCount)) {
            return false;
        }
        return switch (exitSide) {
            case RIGHT -> vehicle.column() + vehicle.length() - 1 >= columnCount;
            case LEFT -> vehicle.column() < 0;
            case TOP, BOTTOM -> false;
        };
    }

    // Megmondja, hogy a megadott rácspont pontosan a kijárat-cellája-e:
    // a cél sorában, a táblán kívüli oszlopindexen (RIGHT -> columnCount, LEFT -> -1).
    public boolean isExitCell(int row, int column, int rowCount, int columnCount) {
        int exitColumn = switch (exitSide) {
            case RIGHT -> columnCount;
            case LEFT -> -1;
            case TOP, BOTTOM -> Integer.MIN_VALUE;
        };
        return row == exitCoordinate.rowIndex(rowCount) && column == exitColumn;
    }
}
