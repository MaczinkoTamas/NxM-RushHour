package nye.progtech.model.map;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

//A GridCoordinate osztály egységtesztjei.

 // A Grid-Origin record a sakktábla-szerű koordinátákat kezeli:
 // a felhasználói jelölés betű-szám alakú (pl. "F7"), ahol a betű
 // az oszlopot (A–Z), a szám a lentről felfelé számolt sort jelenti.
 // A fromGrid/rowIndex/columnIndex metódusok a belső, felülről
 // indexelt tömb-koordinátákkal alakítanak át.

class GridCoordinateTest {

    // A betű-szám koordináta oszlopot és alulról számolt sort jelöl.

    @Test
    void parsesFormatsAndConvertsBoardCoordinates() {
        GridCoordinate coordinate = GridCoordinate.parse("f7");

        assertEquals(5, coordinate.columnIndex());
        assertEquals(7, coordinate.rank());
        assertEquals("F7", coordinate.toString());
        // A 7-es sor a felülről indexelt rács 0. sora.
        assertEquals(0, coordinate.rowIndex(7));
        assertEquals(5, coordinate.columnIndex(7));
        assertEquals(new GridCoordinate(1, 6), GridCoordinate.fromGrid(0, 1, 6, 6));
    }

    // A parse kisbetűt is elfogad, a toString mindig nagybetűs formát ad,
    // így a parse(toString()) körbefordulás azonos koordinátát ad.

    @Test
    void parsesCaseInsensitivelyAndRoundTrips() {
        assertEquals(GridCoordinate.parse("A1"), GridCoordinate.parse("a1"));
        assertEquals(GridCoordinate.parse("Z9"), GridCoordinate.parse("z9"));

        for (String notation : List.of("A1", "B12", "F7", "J10", "Z26")) {
            assertEquals(GridCoordinate.parse(notation),
                    GridCoordinate.parse(GridCoordinate.parse(notation).toString()));
        }
    }

    // A határesetek: A az első, Z az utolsó oszlop; a rang bármilyen
    // pozitív egész lehet (többjegyű is).

    @Test
    void acceptsBoundaryColumnsAndMultiDigitRanks() {
        assertEquals(new GridCoordinate(0, 1), GridCoordinate.parse("A1"));
        assertEquals(new GridCoordinate(25, 1), GridCoordinate.parse("Z1"));
        assertEquals(new GridCoordinate(0, 10), GridCoordinate.parse("A10"));
        assertEquals(new GridCoordinate(25, 99), GridCoordinate.parse("Z99"));

        // A toString is a határeseteket formázza vissza.
        assertEquals("A1", new GridCoordinate(0, 1).toString());
        assertEquals("Z99", new GridCoordinate(25, 99).toString());
    }

    // A fromGrid a tábla bármely pontját koordinátává alakítja;
    // a sor alulról felfelé, az oszlop balról jobbra számozott.

    @Test
    void convertsCoordinatesOnARectangularBoard() {
        GridCoordinate bottomRight = GridCoordinate.fromGrid(5, 11, 6, 12);

        assertEquals("L1", bottomRight.toString());
        assertEquals(5, bottomRight.rowIndex(6));
        assertEquals(11, bottomRight.columnIndex(12));
    }

    // A fromGrid mind a négy sarkot és a középpontot is helyesen konvertálja,
    // és a rowIndex/columnIndex visszaalakítás inverze a fromGrid-nek.

    @Test
    void fromGridAndBackIsIdentityAcrossTheBoard() {
        int rows = 8;
        int columns = 10;

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                GridCoordinate coordinate = GridCoordinate.fromGrid(row, column, rows, columns);

                assertEquals(row, coordinate.rowIndex(rows));
                assertEquals(column, coordinate.columnIndex(columns));
            }
        }
    }

    // A rowIndex a felhasználói (lentől) számot a belső (fentről) indexre
    // váltja: az 1-es sor a legalsó, a legfelső sor a rowCount-adik rank.

    @Test
    void rowIndexCountsFromBottomWhileInternalRowsCountFromTop() {
        // 6 soros táblán: rank 6 -> belső sor 0 (legfelső), rank 1 -> belső sor 5 (legalsó).
        assertEquals(0, new GridCoordinate(0, 6).rowIndex(6));
        assertEquals(5, new GridCoordinate(0, 1).rowIndex(6));
        assertEquals(3, new GridCoordinate(0, 3).rowIndex(6));
    }

    // Hibás alak, nem pozitív sor vagy a táblán kívüli koordináta nem alakítható át.

    @Test
    void rejectsMalformedAndOutOfBoardCoordinates() {
        assertThrows(IllegalArgumentException.class, () -> GridCoordinate.parse(null));
        assertThrows(IllegalArgumentException.class, () -> GridCoordinate.parse("A0"));
        assertThrows(IllegalArgumentException.class, () -> GridCoordinate.parse("AA1"));
        assertThrows(IllegalArgumentException.class, () -> GridCoordinate.parse("A10000000000"));
        assertThrows(IllegalArgumentException.class, () -> new GridCoordinate(-1, 1));
        assertThrows(IllegalArgumentException.class, () -> new GridCoordinate(0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> GridCoordinate.fromGrid(-1, 0, 6, 12));
        assertThrows(IllegalArgumentException.class,
                () -> GridCoordinate.fromGrid(0, 12, 6, 12));
        assertThrows(IllegalArgumentException.class,
                () -> new GridCoordinate(0, 7).rowIndex(6));
        assertThrows(IllegalArgumentException.class,
                () -> new GridCoordinate(6, 1).columnIndex(6));
    }

    // További hibás jelölések: fordított sorrend, hiányzó szám,
    // nullás kezdetű szám, üres string, szóköz, és a 27. oszlop (AA mint oszlop).

    @Test
    void rejectsAdditionalMalformedNotations() {
        assertThrows(IllegalArgumentException.class, () -> GridCoordinate.parse("1A"));
        assertThrows(IllegalArgumentException.class, () -> GridCoordinate.parse("A"));
        assertThrows(IllegalArgumentException.class, () -> GridCoordinate.parse("A01"));
        assertThrows(IllegalArgumentException.class, () -> GridCoordinate.parse(""));
        assertThrows(IllegalArgumentException.class, () -> GridCoordinate.parse("   "));
        assertThrows(IllegalArgumentException.class, () -> GridCoordinate.parse("A 1"));
        assertThrows(IllegalArgumentException.class, () -> GridCoordinate.parse("[A1]"));
    }

    // A Z-nél nagyobb oszlop (a 27. oszloptól felfelé) nem hozható létre,
    // mert a jelölés egyetlen betűre korlátozódik.

    @Test
    void rejectsColumnsBeyondZ() {
        assertThrows(IllegalArgumentException.class, () -> new GridCoordinate(26, 1));
        assertThrows(IllegalArgumentException.class, () -> GridCoordinate.parse("AA1"));
    }
}
