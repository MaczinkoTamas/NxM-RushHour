package nye.progtech.service;

import nye.progtech.model.GameSave;
import nye.progtech.model.map.Direction;
import nye.progtech.model.map.ExitSide;
import nye.progtech.model.map.GridCoordinate;
import nye.progtech.model.map.Level;
import nye.progtech.model.map.MoveResult;
import nye.progtech.model.map.Obstacles;
import nye.progtech.model.map.Orientation;
import nye.progtech.model.map.TargetGoal;
import nye.progtech.model.map.TargetOwner;
import nye.progtech.model.map.Vehicle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GameSession {
    private static final Logger LOGGER = LoggerFactory.getLogger(GameSession.class);

    private final Level level;
    private final Deque<Move> history = new ArrayDeque<>();
    private List<Vehicle> vehicles;
    private int totalSteps;
    private boolean active = true;
    private TargetOwner winner;

    public GameSession(Level level) {
        this.level = Objects.requireNonNull(level, "level");
        vehicles = level.vehicles();
        winner = findWinner();
    }

    public GameSession(Level level, GameSave save) {
        this(level);
        Objects.requireNonNull(save, "save");
        if (save.levelId() != level.id()) {
            throw new IllegalArgumentException("The save belongs to a different level.");
        }
        if (save.vehiclePositions().size() != vehicles.size()) {
            throw new IllegalArgumentException("The save does not contain every vehicle.");
        }

        // A mentett pozíciókat az eredeti pálya járműveihez rendeli azonosító alapján.
        List<Vehicle> restoredVehicles = new ArrayList<>(vehicles);
        Set<String> restoredIds = new HashSet<>();
        for (GameSave.VehiclePosition position : save.vehiclePositions()) {
            if (!restoredIds.add(position.vehicleId())) {
                throw new IllegalArgumentException("The save contains a duplicate vehicle position.");
            }
            int index = findVehicleIndex(position.vehicleId());
            Vehicle original = restoredVehicles.get(index);
            restoredVehicles.set(index, new Vehicle(original.id(), original.color(),
                    position.row(), position.column(), original.length(),
                    original.orientation(), original.targetOwner()));
        }

        SavedVehicleValidator.validate(level, restoredVehicles);
        vehicles = List.copyOf(restoredVehicles);
        totalSteps = save.steps();
        winner = findWinner();
    }

    public Level level() {
        return level;
    }

    public List<Vehicle> vehicles() {
        return List.copyOf(vehicles);
    }

    public int steps() {
        return totalSteps;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isWon() {
        return winner != null;
    }

    public TargetOwner winner() {
        return winner;
    }

    public boolean targetReached(TargetOwner owner) {
        TargetGoal goal = level.targetGoal(owner);
        Vehicle vehicle = vehicles.get(findVehicleIndex(goal.vehicleId()));
        return goal.isAtExit(vehicle, level.rowCount(), level.columnCount());
    }

    public boolean canUndo() {
        return !isWon() && !history.isEmpty();
    }

    public int undoableSteps() {
        return isWon() ? 0 : history.size();
    }

    public List<LegalMove> legalMoves(String vehicleId) {
        int vehicleIndex = findVehicleIndex(vehicleId);
        Vehicle vehicle = vehicles.get(vehicleIndex);
        if (!active || isWon() || (vehicle.target() && targetGoal(vehicle)
                .isAtExit(vehicle, level.rowCount(), level.columnCount()))) {
            return List.of();
        }
        List<LegalMove> legalMoves = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            if (vehicle.orientation() != direction.orientation()) {
                continue;
            }
            int row = vehicle.row() + direction.rowDelta();
            int column = vehicle.column() + direction.columnDelta();
            if (movementProblem(vehicles, vehicleIndex, vehicle, row, column, direction) == null) {
                legalMoves.add(new LegalMove(vehicleId, direction, 1));
            }
        }
        return List.copyOf(legalMoves);
    }

    public MoveResult moveSteps(String vehicleId, Direction direction, int distance) {
        if (!active) {
            return reject("A pálya már le van zárva.");
        }
        if (isWon()) {
            return reject("A pálya már teljesítve van.");
        }
        if (distance < 1) {
            return reject("A lépésszámnak legalább 1-nek kell lennie.");
        }

        int vehicleIndex;
        try {
            vehicleIndex = findVehicleIndex(vehicleId);
        } catch (IllegalArgumentException exception) {
            return reject(exception.getMessage());
        }
        Vehicle vehicle = vehicles.get(vehicleIndex);
        if (vehicle.target() && targetGoal(vehicle)
                .isAtExit(vehicle, level.rowCount(), level.columnCount())) {
            return reject("Ez a céljármű már elérte a kijáratát.");
        }
        if (direction == null) {
            return reject("A mozgás iránya nincs megadva.");
        }
        if (vehicle.orientation() != direction.orientation()) {
            return reject("Ez az autó csak " + direction.orientation()
                    + " irányban, a saját tengelye mentén mozgatható.");
        }

        List<Vehicle> plannedVehicles = new ArrayList<>(vehicles);
        List<Move> plannedHistory = new ArrayList<>();
        for (int step = 0; step < distance; step++) {
            vehicle = plannedVehicles.get(vehicleIndex);
            int row = vehicle.row() + direction.rowDelta();
            int column = vehicle.column() + direction.columnDelta();
            String problem = movementProblem(
                    plannedVehicles, vehicleIndex, vehicle, row, column, direction);
            if (problem != null) {
                return reject(problem);
            }
            plannedHistory.add(new Move(vehicle.id(), vehicle.row(), vehicle.column()));
            Vehicle movedVehicle = movedTo(vehicle, row, column);
            plannedVehicles.set(vehicleIndex, movedVehicle);
            if (movedVehicle.target() && targetGoal(movedVehicle)
                    .isAtExit(movedVehicle, level.rowCount(), level.columnCount())
                    && step < distance - 1) {
                return reject("A kért lépés túlnyúlna a cél kijáratán.");
            }
        }

        vehicles = List.copyOf(plannedVehicles);
        for (Move move : plannedHistory) {
            history.push(move);
        }
        totalSteps += distance;
        winner = findWinner();
        if (isWon()) {
            TargetOwner currentWinner = winner;
            LOGGER.info("A játék győztese: " + currentWinner + " (" + level.name() + ")");
            return new MoveResult(true, distance,
                    currentWinner == TargetOwner.HUMAN ? "Az emberi játékos nyert."
                            : "Az AI nyert.");
        }
        LOGGER.info("Járműmozgatás: " + vehicleId + ", " + direction
                + ", lépések: " + distance);
        return new MoveResult(true, distance, distance + " lépés sikeresen megtéve.");
    }

    public MoveResult move(String vehicleId, String coordinateNotation) {
        GridCoordinate coordinate;
        try {
            coordinate = GridCoordinate.parse(coordinateNotation);
        } catch (IllegalArgumentException exception) {
            return reject(exception.getMessage());
        }
        int vehicleIndex;
        try {
            vehicleIndex = findVehicleIndex(vehicleId);
        } catch (IllegalArgumentException exception) {
            return reject(exception.getMessage());
        }
        Vehicle vehicle = vehicles.get(vehicleIndex);
        TargetGoal goal = vehicle.target()
                ? level.targetGoal(vehicle.targetOwner()) : null;
        if (goal != null && goal.exitSide() == ExitSide.LEFT
                && coordinate.equals(goal.exitCoordinate())
                && vehicle.row() == goal.exitCoordinate().rowIndex(level.rowCount())) {
            return moveSteps(vehicleId, Direction.LEFT, vehicle.column() + 1);
        }
        int targetRow;
        int targetColumn;
        try {
            targetRow = coordinate.rowIndex(level.rowCount());
            targetColumn = coordinate.columnIndex(level.columnCount());
        } catch (IllegalArgumentException exception) {
            if (goal != null && goal.exitSide() == ExitSide.RIGHT
                    && coordinate.equals(goal.exitCoordinate())) {
                int distanceToExit = Math.max(1,
                        level.columnCount() - vehicle.column() - vehicle.length() + 1);
                return moveSteps(vehicleId, Direction.RIGHT, distanceToExit);
            }
            return reject(exception.getMessage());
        }
        if (targetRow == vehicle.row() && targetColumn != vehicle.column()
                && vehicle.orientation() == Orientation.HORIZONTAL) {
            int delta = targetColumn - vehicle.column();
            return moveSteps(vehicleId, delta > 0 ? Direction.RIGHT : Direction.LEFT, Math.abs(delta));
        }
        if (targetColumn == vehicle.column() && targetRow != vehicle.row()
                && vehicle.orientation() == Orientation.VERTICAL) {
            int delta = targetRow - vehicle.row();
            return moveSteps(vehicleId, delta > 0 ? Direction.DOWN : Direction.UP, Math.abs(delta));
        }
        return reject("A megadott koordináta nem mozgatható elérés az autó tengelye mentén.");
    }

    public void undo() {
        undo(1);
    }

    public void undo(int moveCount) {
        if (isWon()) {
            throw new IllegalStateException("A completed game cannot be undone.");
        }
        if (moveCount < 1) {
            throw new IllegalArgumentException("A visszavonandó lépések száma legalább 1 legyen.");
        }
        if (moveCount > history.size()) {
            throw new IllegalStateException("Ennyi lépés nem vonható vissza; eddig "
                    + history.size() + " mezőlépés történt.");
        }

        // Az előzmény verem: a legutóbbi mezőlépést kell először visszaállítani.
        for (int i = 0; i < moveCount; i++) {
            Move move = history.pop();
            int vehicleIndex = findVehicleIndex(move.vehicleId());
            updateVehicle(vehicleIndex, move.previousRow(), move.previousColumn());
            totalSteps--;
        }
        winner = findWinner();
        LOGGER.info(moveCount + " lépés visszavonva.");
    }

    public GameSave save(String name) {
        List<GameSave.VehiclePosition> positions = vehicles.stream()
                .map(vehicle -> new GameSave.VehiclePosition(
                        vehicle.id(), vehicle.row(), vehicle.column()))
                .toList();
        LOGGER.info("Játékállás mentésre előkészítve: " + name);
        return new GameSave(name, level.id(), steps(), positions);
    }

    public void leaveLevel() {
        active = false;
        LOGGER.info("Pálya elhagyva: " + level.name());
    }

    private String movementProblem(
            List<Vehicle> currentVehicles,
            int vehicleIndex,
            Vehicle vehicle,
            int row,
            int column,
            Direction direction
    ) {
        TargetGoal goal = vehicle.target()
                ? level.targetGoal(vehicle.targetOwner()) : null;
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
                        && occupies(currentVehicles.get(otherIndex), occupiedRow, occupiedColumn)) {
                    return "A mozgás egy másik autóval ütközne a "
                            + GridCoordinate.fromGrid(occupiedRow, occupiedColumn,
                                    level.rowCount(), level.columnCount())
                            + " mezőn.";
                }
            }
        }
        return null;
    }

    private TargetGoal targetGoal(Vehicle vehicle) {
        return level.targetGoal(vehicle.targetOwner());
    }

    private TargetOwner findWinner() {
        for (TargetOwner owner : List.of(TargetOwner.HUMAN, TargetOwner.AI)) {
            TargetGoal goal = level.targetGoal(owner);
            Vehicle target = vehicles.get(findVehicleIndex(goal.vehicleId()));
            if (goal.isAtExit(target, level.rowCount(), level.columnCount())) {
                return owner;
            }
        }
        return null;
    }

    private boolean occupies(Vehicle vehicle, int row, int column) {
        return vehicle.occupies(row, column);
    }

    private void updateVehicle(int vehicleIndex, int row, int column) {
        Vehicle current = vehicles.get(vehicleIndex);
        Vehicle moved = movedTo(current, row, column);
        List<Vehicle> updatedVehicles = new ArrayList<>(vehicles);
        updatedVehicles.set(vehicleIndex, moved);
        vehicles = List.copyOf(updatedVehicles);
    }

    private Vehicle movedTo(Vehicle vehicle, int row, int column) {
        return new Vehicle(vehicle.id(), vehicle.color(), row, column,
                vehicle.length(), vehicle.orientation(), vehicle.targetOwner());
    }

    private int findVehicleIndex(String vehicleId) {
        for (int index = 0; index < vehicles.size(); index++) {
            if (vehicles.get(index).id().equals(vehicleId)) {
                return index;
            }
        }
        throw new IllegalArgumentException("Ismeretlen autóazonosító: " + vehicleId);
    }

    private MoveResult reject(String message) {
        LOGGER.warn("{}", message);
        return new MoveResult(false, 0, message);
    }

    private record Move(String vehicleId, int previousRow, int previousColumn) {
    }

    public record LegalMove(String vehicleId, Direction direction, int distance) {
    }
}
