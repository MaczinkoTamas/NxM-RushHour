package nye.progtech.service;

import nye.progtech.model.GameSave;
import nye.progtech.model.map.Direction;
import nye.progtech.model.map.ExitSide;
import nye.progtech.model.map.GridCoordinate;
import nye.progtech.model.map.Level;
import nye.progtech.model.map.MoveResult;
import nye.progtech.model.map.Orientation;
import nye.progtech.model.map.TargetGoal;
import nye.progtech.model.map.TargetOwner;
import nye.progtech.model.map.Vehicle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// A játék aktuális állapotát kezeli egyetlen Level körül: a járművek
// pozícióit, a lépésszámlálót, az undo-előzményeket, a győzelmet és a
// pálya aktív/zárt állapotát. A GameCommandHandler a felhasználói
// parancsokat, a RandomAiPlayer a botlépéseket ezen keresztül éri el.
// A mozgás atomikus: ha bármelyik lépés érvénytelen, a teljes
// lépéssorozat elutasításra kerül — részleges mozgás nincs.

public final class GameSession {
    private static final Logger LOGGER = LoggerFactory.getLogger(GameSession.class);

    // A pálya leírása (immutable): méret, kijárat, nehézség, célok.
    private final Level level;
    // A mezőlépésenkénti előzmény-verem az undo-hoz; a tetején a legutóbbi lépés van.
    private final Deque<Move> history = new ArrayDeque<>();
    // A járművek aktuális pozíciói; a Level.vehicles()-ből indul, de a
    // List.copyOf-pal másolt listával dolgozik, hogy a külső módosítások
    // ne hassanak vissza.
    private List<Vehicle> vehicles;
    // A megtett mezőlépések száma (a mentés is ezt tárolja).
    private int totalSteps;
    // Hamis, ha a játékos elhagyta a pályát (leaveLevel).
    private boolean active = true;
    // A győztes tulajdonos (HUMAN/AI); null, ha a játék még tart.
    private TargetOwner winner;

    // Új játék a pálya kezdőállásával; a győzelmet azonnal ellenőrzi.
    public GameSession(Level level) {
        this.level = Objects.requireNonNull(level, "level");
        vehicles = level.vehicles();
        winner = findWinner();
    }

    // Új játék mentésből: a pozíciókat a SaveRestorer rendeli a pálya
    // járműveihez, és a SavedVehicleValidatorral ellenőrzi őket.
    public GameSession(Level level, GameSave save) {
        this(level);
        Objects.requireNonNull(save, "save");
        vehicles = SaveRestorer.restore(level, save, vehicles);
        totalSteps = save.steps();
        winner = findWinner();
    }

    // A pálya leírását adja vissza.
    public Level level() {
        return level;
    }

    // A járművek aktuális pozícióit adja vissza (nem módosítható másolat).
    public List<Vehicle> vehicles() {
        return List.copyOf(vehicles);
    }

    // A megtett mezőlépések száma.
    public int steps() {
        return totalSteps;
    }

    // Hamis, ha a játékos elhagyta a pályát; a további lépések tiltottak.
    public boolean isActive() {
        return active;
    }

    // Igaz, ha valamelyik céljármű elérte a kijáratát.
    public boolean isWon() {
        return winner != null;
    }

    // A győztes tulajdonosa (HUMAN/AI); null, ha a játék még tart.
    public TargetOwner winner() {
        return winner;
    }

    // Megmondja, hogy az adott tulajdonos céljárműve a kijáratnál áll-e.
    public boolean targetReached(TargetOwner owner) {
        TargetGoal goal = level.targetGoal(owner);
        Vehicle vehicle = vehicles.get(findVehicleIndex(goal.vehicleId()));
        return goal.isAtExit(vehicle, level.rowCount(), level.columnCount());
    }

    // Igaz, ha van visszavonható lépés (és a játék nem győzelmes).
    public boolean canUndo() {
        return !isWon() && !history.isEmpty();
    }

    // A visszavonható mezőlépések száma; győzelem után 0.
    public int undoableSteps() {
        return isWon() ? 0 : history.size();
    }

    // Az adott járműhöz az összes jogszerű 1-lépéses lépést adja vissza:
    // a jármű tengelyével párhuzamos irányok, ahol a következő cella szabad.
    // Céljármű, amely már a kijáratnál áll, nem mozoghat.
    public List<LegalMove> legalMoves(String vehicleId) {
        int vehicleIndex = findVehicleIndex(vehicleId);
        Vehicle vehicle = vehicles.get(vehicleIndex);
        if (!active || isWon() || (vehicle.target() && targetGoal(vehicle)
                .isAtExit(vehicle, level.rowCount(), level.columnCount()))) {
            return List.of();
        }
        List<LegalMove> legalMoves = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            // A jármű csak a saját tengelye mentén mozoghat.
            if (vehicle.orientation() != direction.orientation()) {
                continue;
            }
            int row = vehicle.row() + direction.rowDelta();
            int column = vehicle.column() + direction.columnDelta();
            if (MoveRules.movementProblem(level, vehicles, vehicleIndex,
                    vehicle, row, column, direction) == null) {
                legalMoves.add(new LegalMove(vehicleId, direction, 1));
            }
        }
        return List.copyOf(legalMoves);
    }

    // Végrehajtja a kért számú lépést a megadott irányba. Minden lépést
    // a movementProblem-validációval ellenőriz; az első hiba az egész
    // kérés elutasítását jelenti (részleges mozgás nincs). Siker esetén
    // a jármű új pozíciója, az előzmény-verem és a lépésszámláló frissül.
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

        // A teljes lépéssorozatot előbb egy tervezett másolatban szimuláljuk.
        List<Vehicle> plannedVehicles = new ArrayList<>(vehicles);
        List<Move> plannedHistory = new ArrayList<>();
        for (int step = 0; step < distance; step++) {
            vehicle = plannedVehicles.get(vehicleIndex);
            int row = vehicle.row() + direction.rowDelta();
            int column = vehicle.column() + direction.columnDelta();
            String problem = MoveRules.movementProblem(
                    level, plannedVehicles, vehicleIndex, vehicle, row, column, direction);
            if (problem != null) {
                return reject(problem);
            }
            plannedHistory.add(new Move(vehicle.id(), vehicle.row(), vehicle.column()));
            Vehicle movedVehicle = movedTo(vehicle, row, column);
            plannedVehicles.set(vehicleIndex, movedVehicle);
            if (movedVehicle.target() && targetGoal(movedVehicle)
                    .isAtExit(movedVehicle, level.rowCount(), level.columnCount())
                    && step < distance - 1) {
                // A céljármű nem léphet túl a kijáraton: a további lépések
                // már a pálya szélén kívülre vinnék.
                return reject("A kért lépés túlnyúlna a cél kijáratán.");
            }
        }

        // A szimuláció sikeres: az új állást és az előzményt alkalmazzuk.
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

    // A felhasználói koordináta-jelölésből (pl. "F7") számolja a mozgást
    // a jármű tengelye mentén; a céljármű a saját kijáratára is elvihető.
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
        // A koordináta a cél saját kijáratára is mutathat: ezt a speciális
        // esetet a szokásos tengely-számítás előtt kezeljük.
        MoveResult exitMove = moveTowardOwnExit(vehicleId, vehicle, goal, coordinate);
        if (exitMove != null) {
            return exitMove;
        }
        int targetRow;
        int targetColumn;
        try {
            targetRow = coordinate.rowIndex(level.rowCount());
            targetColumn = coordinate.columnIndex(level.columnCount());
        } catch (IllegalArgumentException exception) {
            return reject(exception.getMessage());
        }
        // A vízszintes jármű csak ugyanabban a sorban, függőlegesben
        // csak ugyanabban az oszlopban mozgatható.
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

    // A koordináta a cél saját kijáratára mutat-e; ha igen, a kijárat-speciális
    // lépésszámítást adja vissza (LEFT: teljes kitolatás a sorban, RIGHT: a
    // hátralévő távolság a táblaszintig). Nem kijárat-esetben null-t ad.
    private MoveResult moveTowardOwnExit(String vehicleId, Vehicle vehicle,
            TargetGoal goal, GridCoordinate coordinate) {
        if (goal == null || !coordinate.equals(goal.exitCoordinate())) {
            return null;
        }
        if (goal.exitSide() == ExitSide.LEFT
                && vehicle.row() == goal.exitCoordinate().rowIndex(level.rowCount())) {
            // A bal oldali kijárat koordinátája a táblán belül is értelmezhető;
            // a céljárműnek a teljes kitolatás kell a sorban.
            return moveSteps(vehicleId, Direction.LEFT, vehicle.column() + 1);
        }
        if (goal.exitSide() == ExitSide.RIGHT) {
            // A jobb oldali kijárat koordinátája a táblán kívülre esik;
            // a cél felé a hátralévő teljes távolságot mozgatjuk.
            int distanceToExit = Math.max(1,
                    level.columnCount() - vehicle.column() - vehicle.length() + 1);
            return moveSteps(vehicleId, Direction.RIGHT, distanceToExit);
        }
        return null;
    }

    // Egy mezőlépést von vissza.
    public void undo() {
        undo(1);
    }

    // Több mezőlépést von vissza a legutolsótól kezdve. A jármű pozíciója
    // a history-ben tárolt előző cellára áll vissza, a lépésszámláló csökken.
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

    // A pillanatképet készíti el a mentéshez: a járművek aktuális pozíciói,
    // a pálya azonosítója és a lépésszám.
    public GameSave save(String name) {
        List<GameSave.VehiclePosition> positions = vehicles.stream()
                .map(vehicle -> new GameSave.VehiclePosition(
                        vehicle.id(), vehicle.row(), vehicle.column()))
                .toList();
        LOGGER.info("Játékállás mentésre előkészítve: " + name);
        return new GameSave(name, level.id(), steps(), positions);
    }

    // A pályát lezárja; a további mozgások és a visszavonás is tiltott.
    public void leaveLevel() {
        active = false;
        LOGGER.info("Pálya elhagyva: " + level.name());
    }

    // A jármű tulajdonosához tartozó célt adja vissza.
    private TargetGoal targetGoal(Vehicle vehicle) {
        return level.targetGoal(vehicle.targetOwner());
    }

    // Megkeresi, hogy valamelyik céljármű elérte-e a kijáratát;
    // a HUMAN-t és az AI-t is ellenőrzi, az első találatot adja vissza.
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

    // A járműt a megadott pozícióba állítja (a többi mezője változatlan).
    private void updateVehicle(int vehicleIndex, int row, int column) {
        Vehicle current = vehicles.get(vehicleIndex);
        Vehicle moved = movedTo(current, row, column);
        List<Vehicle> updatedVehicles = new ArrayList<>(vehicles);
        updatedVehicles.set(vehicleIndex, moved);
        vehicles = List.copyOf(updatedVehicles);
    }

    // A jármű másolatát készíti el az új pozícióval; a többi mezője változatlan.
    private Vehicle movedTo(Vehicle vehicle, int row, int column) {
        return new Vehicle(vehicle.id(), vehicle.color(), row, column,
                vehicle.length(), vehicle.orientation(), vehicle.targetOwner());
    }

    // Az azonosító alapján megkeresi a jármű indexét a vehicles listában.
    private int findVehicleIndex(String vehicleId) {
        for (int index = 0; index < vehicles.size(); index++) {
            if (vehicles.get(index).id().equals(vehicleId)) {
                return index;
            }
        }
        throw new IllegalArgumentException("Ismeretlen autóazonosító: " + vehicleId);
    }

    // Elutasított lépés eredménye: a loggerbe írja az indoklást,
    // és a hívónak egy unsuccessful MoveResult-ot ad vissza.
    private MoveResult reject(String message) {
        LOGGER.warn("{}", message);
        return new MoveResult(false, 0, message);
    }

    // Egy mezőlépés előzménye: melyik jármű, honnan mozgott el.
    private record Move(String vehicleId, int previousRow, int previousColumn) {
    }

    // Egy jogszerű lépés: a jármű, az irány és a lépésszám.
    public record LegalMove(String vehicleId, Direction direction, int distance) {
    }
}
