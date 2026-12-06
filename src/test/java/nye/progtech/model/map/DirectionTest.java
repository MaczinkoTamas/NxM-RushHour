package nye.progtech.model.map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

//A Direction enum egységtesztjei.

 // A Direction az iránytároló enum: minden irányhoz tartozik egy
 // sor- és oszlopeltolás (rowDelta, columnDelta) és a hozzá szükséges
 // járműtengely (orientation). A fromNotation statikus metódus
 // betűs vagy szöveges irányjelölést alakít iránnyá.

class DirectionTest {

    // Az irányeltolások és a megengedett tengely együtt határozzák meg a jármű mozgását.

    @Test
    void exposesDeltasAndRequiredOrientation() {
        assertEquals(-1, Direction.UP.rowDelta());
        assertEquals(0, Direction.UP.columnDelta());
        assertEquals(Orientation.VERTICAL, Direction.UP.orientation());

        assertEquals(1, Direction.DOWN.rowDelta());
        assertEquals(0, Direction.DOWN.columnDelta());
        assertEquals(Orientation.VERTICAL, Direction.DOWN.orientation());

        assertEquals(0, Direction.LEFT.rowDelta());
        assertEquals(-1, Direction.LEFT.columnDelta());
        assertEquals(Orientation.HORIZONTAL, Direction.LEFT.orientation());

        assertEquals(0, Direction.RIGHT.rowDelta());
        assertEquals(1, Direction.RIGHT.columnDelta());
        assertEquals(Orientation.HORIZONTAL, Direction.RIGHT.orientation());
    }

    // A nem nulla eltolás mindig a jármű tengelyével párhuzamos irányban van:
    // a VERTICAL irányok csak sort, a HORIZONTAL irányok csak oszlopot változtatnak.

    @Test
    void deltaAxisMatchesOrientation() {
        for (Direction direction : Direction.values()) {
            boolean movesVertically = direction.rowDelta() != 0;
            boolean movesHorizontally = direction.columnDelta() != 0;

            if (direction.orientation() == Orientation.VERTICAL) {
                assertEquals(true, movesVertically);
                assertEquals(false, movesHorizontally);
                assertEquals(0, direction.columnDelta());
            } else {
                assertEquals(true, movesHorizontally);
                assertEquals(false, movesVertically);
                assertEquals(0, direction.rowDelta());
            }
        }
    }

    // A parancsban betű, angol vagy magyar iránynév is használható.

    @Test
    void parsesMapDirectionLettersAndNames() {
        assertEquals(Direction.UP, Direction.fromNotation("u"));
        assertEquals(Direction.DOWN, Direction.fromNotation("D"));
        assertEquals(Direction.LEFT, Direction.fromNotation("left"));
        assertEquals(Direction.RIGHT, Direction.fromNotation("jobbra"));
    }

    // A fromNotation mind a négy elfogadott jelölést kezeli minden irányra:
    // az egybetűs rövidítést, az angol és a magyar nevet.

    @Test
    void parsesAllAcceptedNotations() {
        assertEquals(Direction.UP, Direction.fromNotation("U"));
        assertEquals(Direction.UP, Direction.fromNotation("UP"));
        assertEquals(Direction.UP, Direction.fromNotation("FEL"));

        assertEquals(Direction.DOWN, Direction.fromNotation("D"));
        assertEquals(Direction.DOWN, Direction.fromNotation("DOWN"));
        assertEquals(Direction.DOWN, Direction.fromNotation("LE"));

        assertEquals(Direction.LEFT, Direction.fromNotation("L"));
        assertEquals(Direction.LEFT, Direction.fromNotation("LEFT"));
        assertEquals(Direction.LEFT, Direction.fromNotation("BALRA"));

        assertEquals(Direction.RIGHT, Direction.fromNotation("R"));
        assertEquals(Direction.RIGHT, Direction.fromNotation("RIGHT"));
        assertEquals(Direction.RIGHT, Direction.fromNotation("JOBBRA"));
    }

    // A jelölés körütti szóközöket levágja, a kis- és nagybetűket
    // egyformán kezeli (trim + toUpperCase).

    @Test
    void ignoresCaseAndSurroundingWhitespace() {
        assertEquals(Direction.UP, Direction.fromNotation("  fel  "));
        assertEquals(Direction.DOWN, Direction.fromNotation(" down "));
        assertEquals(Direction.LEFT, Direction.fromNotation("\tbalra\n"));
        assertEquals(Direction.RIGHT, Direction.fromNotation("Jobbra"));
    }

    // Ismeretlen jelölésre és üres stringre null-t ad vissza, null bemenetre is.

    @Test
    void returnsNullForUnknownOrEmptyNotation() {
        assertNull(Direction.fromNotation(null));
        assertNull(Direction.fromNotation(""));
        assertNull(Direction.fromNotation("   "));
        assertNull(Direction.fromNotation("XY"));
        assertNull(Direction.fromNotation("elore"));
    }
}
