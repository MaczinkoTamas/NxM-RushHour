package nye.progtech.model.map;

import nye.progtech.model.mainmenu.settings.Difficulty;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

//A Level osztály egységtesztjei.

 // A Level rekord egy pályát ír le: azonosító, név, táblaméret, kijárat,
 // nehézség, járművek és akadályok. A kanonikus konstruktor szigorúan
 // validál: a járműszámnak a nehézséghez kell illenie, a céljárművek
 // (HUMAN + AI) kötelezőek, a járművek és akadályok nem fedhetik egymást,
 // és a kijáratnak a céljármű sorában, vízszintes táblaélen kell lennie.

class LevelTest {

    // A pálya külső kód által visszakapott járműlistája nem módosítható.

    @Test
    void exposesImmutableLevelData() {
        Level level = LevelTestFixtures.openLevel();

        assertEquals("Nyitott pálya", level.name());
        assertEquals(6, level.rowCount());
        assertEquals(6, level.columnCount());
        assertEquals(6, level.vehicles().size());
        assertThrows(UnsupportedOperationException.class,
                () -> level.vehicles().clear());
    }

    // A téglalap alakú pálya bármilyen mérettel létrejöhet; a nehézség
    // csak a járműszámot köti meg, a tábla méretét nem.

    @Test
    void allowsRectangleDimensionsThatAreIndependentOfDifficulty() {
        List<Vehicle> vehicles = List.of(
                new Vehicle("RR", 2, 0, 2, Orientation.HORIZONTAL, true),
                new Vehicle("BB", 3, 10, 2, Orientation.HORIZONTAL, TargetOwner.AI),
                new Vehicle("GG", 0, 4, 2, Orientation.VERTICAL, false),
                new Vehicle("YY", 0, 6, 2, Orientation.VERTICAL, false),
                new Vehicle("OO", 4, 2, 2, Orientation.HORIZONTAL, false),
                new Vehicle("PP", 5, 8, 2, Orientation.HORIZONTAL, false));

        Level level = new Level(2, "Téglalap", 6, 12, ExitSide.RIGHT,
                GridCoordinate.parse("M4"), Difficulty.EASY, vehicles,
                new Obstacles(List.of()));

        assertEquals(6, level.rowCount());
        assertEquals(12, level.columnCount());
    }

    // Az azonosítónak, névnek, méretnek és járműszámnak illeszkednie kell a nehézséghez.

    @Test
    void rejectsInvalidLevelDimensionsAndVehicleCounts() {
        Level valid = LevelTestFixtures.openLevel();

        // Az id pozitív egész kell legyen.
        assertThrows(IllegalArgumentException.class, () -> new Level(
                0, valid.name(), 6, 6, valid.exitSide(), valid.exitCoordinate(),
                valid.difficulty(), valid.vehicles(), valid.obstacles()));
        // A név nem lehet üres vagy csak szóköz.
        assertThrows(IllegalArgumentException.class, () -> new Level(
                1, " ", 6, 6, valid.exitSide(), valid.exitCoordinate(),
                valid.difficulty(), valid.vehicles(), valid.obstacles()));
        // A sor- és oszlopszám pozitív kell legyen.
        assertThrows(IllegalArgumentException.class, () -> new Level(
                1, valid.name(), 0, 6, valid.exitSide(), valid.exitCoordinate(),
                valid.difficulty(), valid.vehicles(), valid.obstacles()));
        // Az oszlopszám legfeljebb 26 lehet (A–Z koordinátarendszer).
        assertThrows(IllegalArgumentException.class, () -> new Level(
                1, valid.name(), 6, 27, valid.exitSide(), valid.exitCoordinate(),
                valid.difficulty(), valid.vehicles(), valid.obstacles()));
        // A járműszámnak pontosan a nehézséghez tartozó számot kell adnia.
        assertThrows(IllegalArgumentException.class, () -> new Level(
                1, valid.name(), 6, 6, valid.exitSide(), valid.exitCoordinate(),
                valid.difficulty(), valid.vehicles().subList(0, 5), valid.obstacles()));
    }

    // A kötelező mezők (exitSide, exitCoordinate, difficulty, obstacles,
    // vehicles) nem lehetnek null-ok.

    @Test
    void rejectsNullMandatoryFields() {
        Level valid = LevelTestFixtures.openLevel();

        assertThrows(NullPointerException.class, () -> new Level(
                1, valid.name(), 6, 6, null, valid.exitCoordinate(),
                valid.difficulty(), valid.vehicles(), valid.obstacles()));
        assertThrows(NullPointerException.class, () -> new Level(
                1, valid.name(), 6, 6, valid.exitSide(), null,
                valid.difficulty(), valid.vehicles(), valid.obstacles()));
        assertThrows(NullPointerException.class, () -> new Level(
                1, valid.name(), 6, 6, valid.exitSide(), valid.exitCoordinate(),
                null, valid.vehicles(), valid.obstacles()));
        assertThrows(NullPointerException.class, () -> new Level(
                1, valid.name(), 6, 6, valid.exitSide(), valid.exitCoordinate(),
                valid.difficulty(), null, valid.obstacles()));
        assertThrows(NullPointerException.class, () -> new Level(
                1, valid.name(), 6, 6, valid.exitSide(), valid.exitCoordinate(),
                valid.difficulty(), valid.vehicles(), null));
    }

    // A piros RR az emberé, a másik vízszintes cél az AI-é; a járművek nem fedhetik egymást.

    @Test
    void rejectsMissingOrMisconfiguredTargetAndOverlappingItems() {
        Level valid = LevelTestFixtures.openLevel();
        List<Vehicle> noTarget = valid.vehicles().stream()
                .map(vehicle -> new Vehicle(vehicle.id(), vehicle.color(), vehicle.row(),
                        vehicle.column(), vehicle.length(), vehicle.orientation(), false))
                .toList();
        assertThrows(IllegalArgumentException.class, () -> levelWith(noTarget, valid.obstacles()));

        // A céljármű csak vízszintes lehet.
        List<Vehicle> verticalTarget = new ArrayList<>(valid.vehicles());
        verticalTarget.set(0, new Vehicle("RR", VehicleColor.RED, 2, 0,
                2, Orientation.VERTICAL, true));
        assertThrows(IllegalArgumentException.class,
                () -> levelWith(verticalTarget, valid.obstacles()));

        // A céljármű azonosítója és színe a játék szabályai szerint rögzített.
        List<Vehicle> wrongTargetColor = new ArrayList<>(valid.vehicles());
        wrongTargetColor.set(0, new Vehicle("RR", VehicleColor.BLUE, 2, 0,
                2, Orientation.HORIZONTAL, true));
        assertThrows(IllegalArgumentException.class,
                () -> levelWith(wrongTargetColor, valid.obstacles()));

        // Járműazonosító nem ismétlődhet, céljárműtől függetlenül.
        List<Vehicle> duplicate = new ArrayList<>(valid.vehicles());
        duplicate.set(1, new Vehicle("RR", 0, 0, 2, Orientation.VERTICAL, false));
        assertThrows(IllegalArgumentException.class,
                () -> levelWith(duplicate, valid.obstacles()));

        // A jármű teljes hossza a táblán belül kell maradjon.
        List<Vehicle> outOfBounds = new ArrayList<>(valid.vehicles());
        outOfBounds.set(1, new Vehicle("BB", 5, 0, 2, Orientation.VERTICAL, false));
        assertThrows(IllegalArgumentException.class,
                () -> levelWith(outOfBounds, valid.obstacles()));
    }

    // Minden céljármű-tulajdonoshoz pontosan egy jármű tartozhat:
    // egy HUMAN és egy AI céljármű kötelező, a harmadik nem megengedett.

    @Test
    void rejectsDuplicateOrMissingTargetOwners() {
        Level valid = LevelTestFixtures.openLevel();

        // Két AI céljármű: az OO-t átalakítjuk második AI céllá.
        List<Vehicle> twoAiTargets = new ArrayList<>(valid.vehicles());
        twoAiTargets.set(4, new Vehicle("OO", 4, 0, 2, Orientation.HORIZONTAL,
                TargetOwner.AI));
        assertThrows(IllegalArgumentException.class,
                () -> levelWith(twoAiTargets, valid.obstacles()));

        // Két HUMAN céljármű: az OO-t átalakítjuk második emberi céllá.
        // (A szín/azonosító ellenőrzés előtt a duplikált tulajdonos hibát dob.)
        List<Vehicle> twoHumanTargets = new ArrayList<>(valid.vehicles());
        twoHumanTargets.set(4, new Vehicle("OO", 4, 0, 2, Orientation.HORIZONTAL,
                TargetOwner.HUMAN));
        assertThrows(IllegalArgumentException.class,
                () -> levelWith(twoHumanTargets, valid.obstacles()));
    }

    // Két jármű nem fedheti egymást: a foglalt cellák halmaza egyedi kell legyen.

    @Test
    void rejectsOverlappingVehicles() {
        Level valid = LevelTestFixtures.openLevel();

        // A BB-t az RR celláira mozgatjuk (2. sor, 0–1. oszlop).
        List<Vehicle> overlapping = new ArrayList<>(valid.vehicles());
        overlapping.set(1, new Vehicle("BB", 2, 0, 2, Orientation.HORIZONTAL,
                TargetOwner.AI));
        assertThrows(IllegalArgumentException.class,
                () -> levelWith(overlapping, valid.obstacles()));
    }

    // A kijárat a céljármű sorában, a megfelelő szélen legyen; akadály nem fedhet más elemet.

    @Test
    void rejectsMisalignedExitAndObstacleOverlap() {
        Level valid = LevelTestFixtures.openLevel();
        assertThrows(IllegalArgumentException.class, () -> new Level(
                1, valid.name(), 6, 6, ExitSide.LEFT, valid.exitCoordinate(), Difficulty.EASY,
                valid.vehicles(), valid.obstacles()));
        assertThrows(IllegalArgumentException.class, () -> new Level(
                1, valid.name(), 6, 6, ExitSide.RIGHT, GridCoordinate.parse("G3"),
                Difficulty.EASY, valid.vehicles(), valid.obstacles()));
        assertThrows(IllegalArgumentException.class, () -> levelWith(
                valid.vehicles(), new Obstacles(List.of(new Obstacles.Cell(2, 0)))));
        assertThrows(IllegalArgumentException.class, () -> levelWith(
                valid.vehicles(), new Obstacles(List.of(new Obstacles.Cell(6, 0)))));
    }

    // A vízszintesen nem támogatott ExitSide (TOP/BOTTOM) esetén a pálya
    // mindig érvénytelen, mert a célkijárat csak az oldalsó élen értelmezhető.

    @Test
    void rejectsVerticalExitSides() {
        Level valid = LevelTestFixtures.openLevel();

        assertThrows(IllegalArgumentException.class, () -> new Level(
                1, valid.name(), 6, 6, ExitSide.TOP, valid.exitCoordinate(),
                Difficulty.EASY, valid.vehicles(), valid.obstacles()));
        assertThrows(IllegalArgumentException.class, () -> new Level(
                1, valid.name(), 6, 6, ExitSide.BOTTOM, valid.exitCoordinate(),
                Difficulty.EASY, valid.vehicles(), valid.obstacles()));
    }

    // A targetGoals() mindkét játékoshoz (HUMAN, AI) visszaad egy célt:
    // az emberé a beállított kijáraton, az AI-é a szemközti oldalsó élen,
    // a saját céljárműve sorában.

    @Test
    void exposesHumanAndAiTargetGoals() {
        Level level = LevelTestFixtures.openLevel();

        List<TargetGoal> goals = level.targetGoals();
        assertEquals(2, goals.size());

        TargetGoal human = level.targetGoal(TargetOwner.HUMAN);
        assertEquals(TargetOwner.HUMAN, human.owner());
        assertEquals("RR", human.vehicleId());
        assertEquals(ExitSide.RIGHT, human.exitSide());
        assertEquals(GridCoordinate.parse("G4"), human.exitCoordinate());

        TargetGoal ai = level.targetGoal(TargetOwner.AI);
        assertEquals(TargetOwner.AI, ai.owner());
        assertEquals("BB", ai.vehicleId());
        // A RIGHT kijárat AI-párja a LEFT oldalon, a BB sorában (3. sor -> A3).
        assertEquals(ExitSide.LEFT, ai.exitSide());
        assertEquals(GridCoordinate.parse("A3"), ai.exitCoordinate());

        assertEquals(level.targetFor(TargetOwner.HUMAN).id(), human.vehicleId());
        assertEquals(level.targetFor(TargetOwner.AI).id(), ai.vehicleId());
    }

    private Level levelWith(List<Vehicle> vehicles, Obstacles obstacles) {
        return new Level(1, "Tesztpálya", 6, 6, ExitSide.RIGHT,
                GridCoordinate.parse("G4"), Difficulty.EASY, vehicles, obstacles);
    }
}
