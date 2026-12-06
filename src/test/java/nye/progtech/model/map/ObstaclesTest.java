package nye.progtech.model.map;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

//Az Obstacles osztály egységtesztjei.

 // Az Obstacles a pályán lévő akadálycellákat tárolja immutable
 // listában; a Cell a belső rács-koordinátát a felhasználói
 // GridCoordinate-jelöléssé alakítja. A Level a validációt végzi,
 // az Obstacles maga csak a tárolást és a konverziót végzi.

class ObstaclesTest {

    // A bemeneti lista későbbi módosítása nem változtathatja meg az akadályokat.

    @Test
    void copiesCellsFromInputList() {
        List<Obstacles.Cell> cells = new ArrayList<>(List.of(new Obstacles.Cell(2, 1)));

        Obstacles obstacles = new Obstacles(cells);
        cells.clear();

        assertEquals(List.of(new Obstacles.Cell(2, 1)), obstacles.cells());
    }

    // Az akadályok listája lekérés után sem módosítható.

    @Test
    void doesNotAllowChangingStoredCells() {
        Obstacles obstacles = new Obstacles(List.of(new Obstacles.Cell(2, 1)));

        assertThrows(UnsupportedOperationException.class,
                () -> obstacles.cells().add(new Obstacles.Cell(0, 0)));
        assertThrows(UnsupportedOperationException.class,
                () -> obstacles.cells().remove(0));
        assertThrows(UnsupportedOperationException.class,
                () -> obstacles.cells().clear());
    }

    // Az üres akadálylista is érvényes (a nyitott pálya is ilyen).

    @Test
    void acceptsEmptyObstacleList() {
        Obstacles obstacles = new Obstacles(List.of());

        assertTrue(obstacles.cells().isEmpty());
    }

    // A null bemeneti lista és a null cella is elutasításra kerül.

    @Test
    void rejectsNullCellsListAndNullElements() {
        assertThrows(NullPointerException.class, () -> new Obstacles(null));
        assertThrows(NullPointerException.class,
                () -> new Obstacles(Arrays.asList(new Obstacles.Cell(0, 0), null)));
    }

    // Több cella esetén is megőrződik a sorrend és a tartalom.

    @Test
    void preservesMultipleCellsInOrder() {
        Obstacles obstacles = new Obstacles(List.of(
                new Obstacles.Cell(0, 0),
                new Obstacles.Cell(2, 3),
                new Obstacles.Cell(5, 1)));

        assertEquals(List.of(
                new Obstacles.Cell(0, 0),
                new Obstacles.Cell(2, 3),
                new Obstacles.Cell(5, 1)), obstacles.cells());
    }

    // A (2. sor, 1. oszlop) cella a 6x6-os táblán B4 koordinátának felel meg.

    @Test
    void convertsCellToBoardCoordinate() {
        Obstacles.Cell cell = new Obstacles.Cell(2, 1);

        assertEquals("B4", cell.coordinate(6, 6).toString());
    }

    // A konverzió téglalap táblán is helyes: a rang a sorok lentről
    // számolt sorszáma, az oszlopindex a betűnek megfelelő.

    @Test
    void convertsCellToBoardCoordinateOnRectangularBoard() {
        // 4 soros, 8 oszlopos tábla: (0, 7) -> H4, (3, 0) -> A1.
        assertEquals("H4", new Obstacles.Cell(0, 7).coordinate(4, 8).toString());
        assertEquals("A1", new Obstacles.Cell(3, 0).coordinate(4, 8).toString());
        assertEquals("D2", new Obstacles.Cell(2, 3).coordinate(4, 8).toString());
    }

    // Táblán kívüli rácscellából nem készíthető játékoskoordináta.

    @Test
    void rejectsCellOutsideBoardWhenConvertingCoordinate() {
        assertThrows(IllegalArgumentException.class,
                () -> new Obstacles.Cell(-1, 0).coordinate(6, 6));
        assertThrows(IllegalArgumentException.class,
                () -> new Obstacles.Cell(0, -1).coordinate(6, 6));
        assertThrows(IllegalArgumentException.class,
                () -> new Obstacles.Cell(6, 0).coordinate(6, 6));
        assertThrows(IllegalArgumentException.class,
                () -> new Obstacles.Cell(0, 6).coordinate(6, 6));
    }
}
