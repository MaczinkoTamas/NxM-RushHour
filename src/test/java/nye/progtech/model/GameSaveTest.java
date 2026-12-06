package nye.progtech.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

//A GameSave osztály egységtesztjei.

 // A GameSave egy névvel ellátott játékállás pillanatképe: pályaazonosító,
 // lépésszám és a járművek pozíciói. A GameSaveStore menti/olvassa,
 // a GameSession.save(name) készíti el. A validáció a konstruktorban történik.

class GameSaveTest {

    // A mentés a bemeneti pozíciólista későbbi módosítása után is megőrzi az adatait.

    @Test
    void copiesVehiclePositionsFromInputList() {
        List<GameSave.VehiclePosition> positions = new ArrayList<>(
                List.of(new GameSave.VehiclePosition("RR", 0, 0)));
        GameSave save = new GameSave("My save", 1, 2, positions);
        positions.clear();

        assertEquals(1, save.vehiclePositions().size());
    }

    // A mentésen keresztül visszakapott pozíciólista nem módosítható.

    @Test
    void doesNotAllowChangingSavedVehiclePositions() {
        GameSave save = new GameSave("My save", 1, 2,
                List.of(new GameSave.VehiclePosition("RR", 0, 0)));

        assertThrows(UnsupportedOperationException.class,
                () -> save.vehiclePositions().clear());
    }

    // Érvényes mezőkkel a mentés sikeresen létrejön, az adatok visszaolvashatók,
    // és az üres járműlista is megengedett.

    @Test
    void createsValidSaveWithAccessibleFields() {
        GameSave save = new GameSave("Első állás", 3, 12, List.of());

        assertEquals("Első állás", save.name());
        assertEquals(3, save.levelId());
        assertEquals(12, save.steps());
        assertEquals(List.of(), save.vehiclePositions());

        GameSave withPositions = new GameSave("Második", 1, 0, List.of(
                new GameSave.VehiclePosition("RR", 2, 0),
                new GameSave.VehiclePosition("BB", 3, 4)));
        assertEquals(2, withPositions.vehiclePositions().size());
        assertEquals(new GameSave.VehiclePosition("RR", 2, 0),
                withPositions.vehiclePositions().getFirst());
    }

    // A mentés neve kötelező (null és üres is), pályaazonosítója pozitív, lépésszáma nem negatív.

    @Test
    void rejectsInvalidSaveNameLevelIdAndStepCount() {
        assertThrows(IllegalArgumentException.class,
                () -> new GameSave(null, 1, 0, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new GameSave(" ", 1, 0, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new GameSave("x", 0, 0, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new GameSave("x", -5, 0, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new GameSave("x", 1, -1, List.of()));
    }

    // A járműazonosító nem lehet null vagy üres.

    @Test
    void rejectsNullOrBlankVehicleId() {
        assertThrows(NullPointerException.class,
                () -> new GameSave.VehiclePosition(null, 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new GameSave.VehiclePosition(" ", 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new GameSave.VehiclePosition("", 0, 0));
    }

    // A jármű rácspozíciója egyik tengely mentén sem lehet negatív.

    @Test
    void rejectsNegativeVehiclePosition() {
        assertThrows(IllegalArgumentException.class,
                () -> new GameSave.VehiclePosition("RR", -1, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new GameSave.VehiclePosition("RR", 0, -1));
        assertThrows(IllegalArgumentException.class,
                () -> new GameSave.VehiclePosition("RR", -1, -1));
    }

    // A pozíció a belső rács bármely nem negatív celláját tárolhatja.

    @Test
    void acceptsVehiclePositionOnBoardCells() {
        GameSave.VehiclePosition corner = new GameSave.VehiclePosition("RR", 0, 0);
        GameSave.VehiclePosition far = new GameSave.VehiclePosition("BB", 11, 9);

        assertEquals(0, corner.row());
        assertEquals(0, corner.column());
        assertEquals(11, far.row());
        assertEquals(9, far.column());
    }
}
