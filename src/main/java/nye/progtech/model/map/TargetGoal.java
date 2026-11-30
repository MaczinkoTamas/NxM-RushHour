package nye.progtech.model.map;

import java.util.Objects;

public record TargetGoal(
        TargetOwner owner,
        String vehicleId,
        ExitSide exitSide,
        GridCoordinate exitCoordinate
) {
    public TargetGoal {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(vehicleId, "vehicleId");
        Objects.requireNonNull(exitSide, "exitSide");
        Objects.requireNonNull(exitCoordinate, "exitCoordinate");
    }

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

    public boolean isExitCell(int row, int column, int rowCount, int columnCount) {
        int exitColumn = switch (exitSide) {
            case RIGHT -> columnCount;
            case LEFT -> -1;
            case TOP, BOTTOM -> Integer.MIN_VALUE;
        };
        return row == exitCoordinate.rowIndex(rowCount) && column == exitColumn;
    }
}
