package nye.progtech.model.map;

import nye.progtech.service.GameSession;
import nye.progtech.persistence.LevelLoader;

import org.junit.jupiter.api.Test;

import nye.progtech.model.mainmenu.settings.Difficulty;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// A pályák megoldhatóságának tesztjei: nemcsak az érvényességet, hanem
// azt is ellenőrzi, hogy minden pálya ténylegesen „kijátszható" — vagy
// kereséssel (BFS az EASY-n), vagy kézzel meghatározott megoldási
// sorozattal (MEDIUM/HARD). A cél: egy rossz pályaszerkesztés ne
// engedjen be egyetlen feloldhatatlan pályát sem.

class LevelSolvabilityTest {

    // A 17-es pálya (Forgalmi labirintus) emberi céljának konkrét
    // megoldása: a KK/NN fel, a BB/GG/YY/OO le, aztán az RR a kijáratba.
    @Test
    void clearsForgalmiLabirintusForTheHumanTargetWithFullMoves() throws IOException {
        GameSession session = new GameSession(LevelLoader.loadLevel(17));

        assertTrue(session.moveSteps("KK", Direction.UP, 1).successful());
        assertTrue(session.moveSteps("NN", Direction.UP, 1).successful());
        for (String blockerId : List.of("BB", "GG", "YY", "OO")) {
            assertTrue(session.moveSteps(blockerId, Direction.DOWN, 1).successful());
        }
        assertTrue(session.moveSteps("RR", Direction.RIGHT, 7).successful());
        assertTrue(session.targetReached(TargetOwner.HUMAN));
        assertFalse(session.targetReached(TargetOwner.AI));
        assertTrue(session.isWon());
        assertEquals(TargetOwner.HUMAN, session.winner());
    }

    // Ugyanazon a pályán az AI célja is elérhető: a PP balra, aztán a BB
    // a bal oldali kijáraton át — az AI is megnyerheti a játékot.
    @Test
    void aiCanWinBySendingItsOwnTargetThroughItsExit() throws IOException {
        GameSession session = new GameSession(LevelLoader.loadLevel(17));

        assertTrue(session.moveSteps("KK", Direction.UP, 1).successful());
        assertTrue(session.moveSteps("NN", Direction.UP, 1).successful());
        assertTrue(session.moveSteps("PP", Direction.LEFT, 3).successful());

        assertTrue(session.targetReached(TargetOwner.AI));
        assertFalse(session.targetReached(TargetOwner.HUMAN));
        assertTrue(session.isWon());
        assertEquals(TargetOwner.AI, session.winner());
    }

    // A fő teszt: minden pálya megoldható. A nehézségtől függően két
    // stratégiát használ: az EASY-n teljes állapotteret bejáró BFS-t,
    // a MEDIUM/HARD-on kézzel írt megoldássorozatokat.
    @Test
    void everyConfiguredLevelHasAPathToItsExit() throws IOException {
        for (Level level : LevelLoader.loadLevels()) {
            boolean solvable = level.difficulty() == Difficulty.EASY
                    ? isSolvable(level) : isSolvableWithPlannedMoves(level);
            assertTrue(solvable, () -> "Level cannot be solved: " + level.name());
        }
    }

    // A pályaszerkesztés minőségi szabályai: a céljármű nem indulhat a
    // kijáratnál, és a kijárati sávban elég blokkoló járműnek kell lennie,
    // különben a pálya triviálissá válna.
    @Test
    void everyConfiguredLevelHasExpectedExitBlockers() throws IOException {
        for (Level level : LevelLoader.loadLevels()) {
            Vehicle target = level.targetFor(TargetOwner.HUMAN);
            int exitRow = level.targetGoal(TargetOwner.HUMAN)
                    .exitCoordinate().rowIndex(level.rowCount());
            // A céljármű már a kijáratnál áll-e (azonnali győzelem)?
            boolean targetAlreadyAtExit = level.exitSide() == ExitSide.RIGHT
                    ? target.column() + target.length() - 1 >= level.columnCount()
                    : target.column() < 0;
            assertFalse(targetAlreadyAtExit,
                    () -> "Target starts at the exit in " + level.name());
            // A kijárati sávban (a cél sorától a tábla széléig) számoljuk a
            // nem cél-járműveket, amelyek a sávot elfoglalják.
            Set<String> blockers = new HashSet<>();
            int firstColumn = level.exitSide() == ExitSide.RIGHT
                    ? target.column() + target.length() : target.column() - 1;
            int endColumn = level.exitSide() == ExitSide.RIGHT ? level.columnCount() : -1;
            int columnStep = level.exitSide() == ExitSide.RIGHT ? 1 : -1;
            for (int column = firstColumn; column != endColumn; column += columnStep) {
                for (Vehicle vehicle : level.vehicles()) {
                    if (!vehicle.target() && occupies(vehicle,
                            new Position(vehicle.row(), vehicle.column()), exitRow, column)) {
                        blockers.add(vehicle.id());
                    }
                }
            }
            // A bevezető pályák (az első két, a 7/8-as, a 13/14-es) kevesebb
            // blokkolót igényelnek; a többi legalább 4-et.
            boolean introductoryLevel = level.id() <= 2
                    || level.id() == 7 || level.id() == 8
                    || level.id() == 13 || level.id() == 14;
            int minimumBlockers = introductoryLevel ? 2 : 4;
            assertTrue(blockers.size() >= minimumBlockers,
                    () -> "Expected at least " + minimumBlockers
                            + " blocking vehicles: " + level.name());
        }
    }

    // A pályaadatokban egyetlen jármű sem fedhet akadályt vagy másik járművet.
    @Test
    void configuredVehiclesAndObstaclesDoNotOverlap() throws IOException {
        for (Level level : LevelLoader.loadLevels()) {
            Set<Obstacles.Cell> occupied = new HashSet<>();
            for (Vehicle vehicle : level.vehicles()) {
                for (Obstacles.Cell cell : vehicle.occupiedCells()) {
                    int row = cell.row();
                    int column = cell.column();
                    assertTrue(row >= 0 && column >= 0
                                    && row < level.rowCount() && column < level.columnCount(),
                            () -> "Vehicle outside the board in " + level.name());
                    assertFalse(level.obstacles().cells().contains(cell),
                            () -> "Vehicle overlaps an obstacle in " + level.name());
                    assertTrue(occupied.add(cell),
                            () -> "Vehicles overlap in " + level.name());
                }
            }
        }
    }

    // A MEDIUM/HARD pályák megoldása: a level.id()-hez kötött, kézzel
    // írt lépéssorozatok, plusz a „közös" minta a maradék nehéz pályákra.
    // A lépések a GameSession.moveSteps-szel futnak, így a teljes
    // játéklogika (ütközés, határ, cél) is ellenőrzés alatt van.
    private boolean isSolvableWithPlannedMoves(Level level) {
        GameSession session = new GameSession(level);
        // A közepes pályák első csoportjaihoz kézzel meghatározott megoldássorozat tartozik.
        if (level.id() <= 2) {
            return session.moveSteps("BB", Direction.DOWN, 1).successful()
                    && session.moveSteps("GG", Direction.DOWN, 1).successful()
                    && moveTargetToExit(session);
        }
        if (level.id() == 7) {
            return session.moveSteps("BB", Direction.DOWN, 1).successful()
                    && session.moveSteps("GG", Direction.DOWN, 1).successful()
                    && moveTargetToExit(session);
        }
        if (level.id() == 8) {
            return session.moveSteps("PP", Direction.RIGHT, 2).successful()
                    && session.moveSteps("BB", Direction.DOWN, 1).successful()
                    && session.moveSteps("GG", Direction.DOWN, 1).successful()
                    && moveTargetToExit(session);
        }
        if (level.id() == 12) {
            return session.moveSteps("BB", Direction.DOWN, 1).successful()
                    && session.moveSteps("GG", Direction.DOWN, 1).successful()
                    && session.moveSteps("YY", Direction.DOWN, 1).successful()
                    && session.moveSteps("OO", Direction.DOWN, 1).successful()
                    && moveTargetToExit(session);
        }
        if (level.id() == 13) {
            return session.moveSteps("BB", Direction.DOWN, 2).successful()
                    && session.moveSteps("GG", Direction.DOWN, 2).successful()
                    && moveTargetToExit(session);
        }
        if (level.id() == 14) {
            return session.moveSteps("PP", Direction.RIGHT, 2).successful()
                    && session.moveSteps("BB", Direction.DOWN, 2).successful()
                    && session.moveSteps("GG", Direction.DOWN, 2).successful()
                    && moveTargetToExit(session);
        }
        if (level.id() == 17) {
            return session.moveSteps("KK", Direction.UP, 1).successful()
                    && session.moveSteps("NN", Direction.UP, 1).successful()
                    && session.moveSteps("BB", Direction.DOWN, 1).successful()
                    && session.moveSteps("GG", Direction.DOWN, 1).successful()
                    && session.moveSteps("YY", Direction.DOWN, 1).successful()
                    && session.moveSteps("OO", Direction.DOWN, 1).successful()
                    && moveTargetToExit(session);
        }
        // A „közös" minta a maradék nehéz pályákra: a PP-t a kijárat
        // irányába mozgatja (a távolság a kijárat oldaltól függ), aztán
        // a BB/GG/YY/OO-t le, végül a céljárművet a kijáratba.
        boolean leftExit = level.exitSide() == ExitSide.LEFT;
        Direction helperDirection = leftExit ? Direction.RIGHT : Direction.LEFT;
        int helperDistance = leftExit ? 4 : 2;
        if (!session.moveSteps("PP", helperDirection, helperDistance).successful()) {
            return false;
        }
        for (String blockerId : List.of("BB", "GG", "YY", "OO")) {
            if (!session.moveSteps(blockerId, Direction.DOWN, 1).successful()) {
                return false;
            }
        }
        return moveTargetToExit(session);
    }

    // A céljárművet a kijárat irányába, a szükséges távolságra mozgatja;
    // a cél elérése a befejezés.
    private boolean moveTargetToExit(GameSession session) {
        Level level = session.level();
        Vehicle target = level.targetFor(TargetOwner.HUMAN);
        boolean leftExit = level.exitSide() == ExitSide.LEFT;
        Direction exitDirection = leftExit ? Direction.LEFT : Direction.RIGHT;
        int exitDistance = leftExit ? target.column() + 1
                : level.columnCount() - target.column() - target.length() + 1;
        return session.moveSteps(target.id(), exitDirection, exitDistance).successful()
                && session.targetReached(TargetOwner.HUMAN);
    }

    // Az EASY pályák megoldhatósága teljes állapotteret bejáró
    // szélességi kereséssel (BFS): a járművek pozícióit állapotként
    // tárolja, a visited halmazzal az ismétlődéseket szűri ki.
    private boolean isSolvable(Level level) {
        List<Vehicle> vehicles = level.vehicles();
        int targetIndex = 0;
        for (int index = 0; index < vehicles.size(); index++) {
            if (vehicles.get(index).targetOwner() == TargetOwner.HUMAN) {
                targetIndex = index;
                break;
            }
        }
        List<Position> initialState = vehicles.stream()
                .map(vehicle -> new Position(vehicle.row(), vehicle.column()))
                .toList();
        // Szélességi keresés járja be az elérhető járműpozíciókat, ismételt állapotok nélkül.
        ArrayDeque<List<Position>> queue = new ArrayDeque<>();
        Set<List<Position>> visited = new HashSet<>();
        queue.add(initialState);
        visited.add(initialState);

        while (!queue.isEmpty()) {
            List<Position> state = queue.removeFirst();
            Vehicle target = vehicles.get(targetIndex);
            Position targetPosition = state.get(targetIndex);
            // A cél elérve, ha a céljármű a kijárat sorában és a
            // megfelelő oldalon a táblán kívülre ért.
            if (targetPosition.row() == level.exitCoordinate().rowIndex(level.rowCount())
                    && (level.exitSide() == ExitSide.RIGHT
                            && targetPosition.column() + target.length() - 1
                                    >= level.columnCount()
                        || level.exitSide() == ExitSide.LEFT && targetPosition.column() < 0)) {
                return true;
            }
            // Minden járműt megpróbálunk egy lépéssel mozgatni; az új
            // állapotok a sorba kerülnek, ha még nem látott.
            for (int index = 0; index < vehicles.size(); index++) {
                addNextStates(level, vehicles, state, index, queue, visited);
            }
        }
        return false;
    }

    // Egyetlen jármű lehetséges 1-lépéses mozgatásait generálja az
    // adott állapotból; a jogszerűséget a canOccupy ellenőrzi.
    private void addNextStates(
            Level level,
            List<Vehicle> vehicles,
            List<Position> state,
            int movingIndex,
            ArrayDeque<List<Position>> queue,
            Set<List<Position>> visited
    ) {
        Vehicle moving = vehicles.get(movingIndex);
        Position position = state.get(movingIndex);
        for (Direction direction : Direction.values()) {
            // A jármű csak a saját tengelye mentén mozoghat.
            if (direction.orientation() != moving.orientation()) {
                continue;
            }
            Position next = new Position(position.row() + direction.rowDelta(),
                    position.column() + direction.columnDelta());
            if (!canOccupy(level, vehicles, state, movingIndex, moving, next, direction)) {
                continue;
            }
            List<Position> nextState = new ArrayList<>(state);
            nextState.set(movingIndex, next);
            List<Position> immutableState = List.copyOf(nextState);
            // Egy új állapotban egy jármű egy mezővel mozdul el; ez elég a teljes út bejárásához.
            if (visited.add(immutableState)) {
                queue.addLast(immutableState);
            }
        }
    }

    // A GameSession.movementProblem logikáját utánozza az állapottéren:
    // a jármű új cellái nem mehetnek a táblán kívülre (kivéve a saját
    // kijárat-celláját), nem ütközhetnek akadállyal vagy másik járművel.
    private boolean canOccupy(
            Level level,
            List<Vehicle> vehicles,
            List<Position> state,
            int movingIndex,
            Vehicle moving,
            Position next,
            Direction direction
    ) {
        for (Obstacles.Cell cell : moving.occupiedCellsAt(next.row(), next.column())) {
            int row = cell.row();
            int column = cell.column();
            // A céljármű a saját kijárat-celláján áthaladhat — ez az
            // egyetlen megengedett táblán-kívüli pozíció.
            TargetGoal goal = moving.target()
                    ? level.targetGoal(moving.targetOwner()) : null;
            boolean exitingRight = direction == Direction.RIGHT
                    && goal != null && goal.exitSide() == ExitSide.RIGHT;
            boolean exitingLeft = direction == Direction.LEFT
                    && goal != null && goal.exitSide() == ExitSide.LEFT;
            boolean exitCell = (exitingRight || exitingLeft)
                    && goal.isExitCell(row, column, level.rowCount(), level.columnCount());
            if (row < 0 || column < 0 || row >= level.rowCount() || column >= level.columnCount()) {
                if (!exitCell) {
                    return false;
                }
                continue;
            }
            if (level.obstacles().cells().contains(new Obstacles.Cell(row, column))) {
                return false;
            }
            // A következő pozíció minden mezőjét ellenőrizni kell a többi jármű ellen is.
            for (int otherIndex = 0; otherIndex < vehicles.size(); otherIndex++) {
                if (otherIndex != movingIndex
                        && occupies(vehicles.get(otherIndex), state.get(otherIndex), row, column)) {
                    return false;
                }
            }
        }
        return true;
    }

    // Megmondja, hogy a jármű az adott pozícióból lefedi-e a megadott cellát.
    private boolean occupies(Vehicle vehicle, Position position, int row, int column) {
        return vehicle.occupiedCellsAt(position.row(), position.column())
                .contains(new Obstacles.Cell(row, column));
    }

    // Egy állapot csak a járművek kezdőmezőit tárolja; hossz és tájolás a pályaadatból ismert.
    private record Position(int row, int column) {
    }
}
