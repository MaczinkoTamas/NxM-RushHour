package nye.progtech.model.map;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// A sakktábla-szerű pozíciókat tároló immutable értékobjektum.
// A felhasználói jelölés betű-szám alakú (pl. "F7"): a betű az oszlopot
// (A–Z), a szám a lentről felfelé számolt sort jelenti. A belső
// rács-koordináták ezzel szemben felülről indexeltek.

public record GridCoordinate(int columnIndex, int rank) {

    // A betű-szám jelölés mintája: egy nagybetű, majd egy pozitív egész.
    private static final Pattern NOTATION = Pattern.compile("([A-Z])([1-9][0-9]*)");

    // Validálja, hogy az oszlop 0–25 (A–Z) között, a rang pozitív legyen.
    public GridCoordinate {
        if (columnIndex < 0 || columnIndex >= 26) {
            throw new IllegalArgumentException("Column must be between A and Z");
        }
        if (rank < 1) {
            throw new IllegalArgumentException("Rank must be positive");
        }
    }

    // Betű-szám jelölésből (pl. "f7") készít koordinátát; kisbetű is elfogadott.
    // Hibás alakra, üres vagy null bemenetre IllegalArgumentException-t dob.
    public static GridCoordinate parse(String notation) {
        if (notation == null) {
            throw new IllegalArgumentException("Coordinate must not be null");
        }
        Matcher matcher = NOTATION.matcher(notation.toUpperCase(Locale.ROOT));
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid grid coordinate: " + notation);
        }
        int columnIndex = matcher.group(1).charAt(0) - 'A';
        int rank = Integer.parseInt(matcher.group(2));
        return new GridCoordinate(columnIndex, rank);
    }

    // Belső, felülről indexelt rács-koordinátából készít koordinátát:
    // a felhasználói rank a sorok lentről való számolásával egyezik meg.
    public static GridCoordinate fromGrid(
            int row,
            int columnIndex,
            int rowCount,
            int columnCount
    ) {
        if (row < 0 || row >= rowCount) {
            throw new IllegalArgumentException("Row is outside the board");
        }
        if (columnIndex < 0 || columnIndex >= columnCount) {
            throw new IllegalArgumentException("Column is outside the board");
        }
        return new GridCoordinate(columnIndex, rowCount - row);
    }

    // Visszaadja a koordinátához tartozó belső, felülről indexelt sorindexet
    // a megadott sor- és oszlopszámú táblán.
    public int rowIndex(int rowCount) {
        if (rank > rowCount) {
            throw new IllegalArgumentException("Rank is outside the board");
        }
        // A felhasználói koordináták alulról számoznak, a tömbsorok felülről.
        return rowCount - rank;
    }

    // Visszaadja az oszlopindexet, ha az belefér a megadott oszlopszámú táblába.
    public int columnIndex(int columnCount) {
        if (columnIndex >= columnCount) {
            throw new IllegalArgumentException("Column is outside the board");
        }
        return columnIndex;
    }

    // Visszaalakítja a koordinátát betű-szám jelöléssé (pl. "F7").
    @Override
    public String toString() {
        return String.valueOf((char) ('A' + columnIndex)) + rank;
    }
}
