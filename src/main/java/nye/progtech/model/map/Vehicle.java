package nye.progtech.model.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// Egy pályán mozgó jármű leírása: azonosító, szín, kezdőpozíció,
// hossz, mozgási tengely és — céljárművek esetén — a tulajdonos.
// A Level a vehicles listájában tárolja őket.

public record Vehicle(
        // Egyedi azonosító a pályán belül (pl. "RR", "BB"); a szín markeréből is levezethető.
        String id,
        // A jármű színe; a marker() a megjelenítéshez használt jelölőbetűt adja.
        VehicleColor color,
        // A kezdő sor a belső, felülről indexelt rácsban.
        int row,
        // A kezdő oszlop; a vízszintes céljármű -1-gyel is indulhat (bal kijárat felé).
        int column,
        // A jármű hossza cellákban, minimum 2.
        int length,
        // A mozgás tengelye: VERTICAL vagy HORIZONTAL.
        Orientation orientation,
        // A céljármű tulajdonosa (HUMAN/AI); null, ha sima jármű.
        TargetOwner targetOwner
) {
    // Validálja a mezőket; a céljármű kivételesen -1-es oszloppal is indulhat.
    public Vehicle {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Vehicle ID must not be blank");
        }
        Objects.requireNonNull(color, "color");
        boolean atLeftExit = column == -1 && orientation == Orientation.HORIZONTAL
                && targetOwner != null;
        if (row < 0 || column < 0 && !atLeftExit) {
            throw new IllegalArgumentException("Vehicle coordinates must not be negative");
        }
        if (length < 2) {
            throw new IllegalArgumentException("Vehicle length must be at least 2");
        }
        Objects.requireNonNull(orientation, "orientation");
    }

    // Létrehoz egy járművet az azonosító markeréből származtatott színnel;
    // a target jelöli, hogy emberi céljármű-e.
    public Vehicle(String id, int row, int column, int length,
                   Orientation orientation, boolean target) {
        this(id, VehicleColor.fromMarker(id), row, column, length, orientation,
                target ? TargetOwner.HUMAN : null);
    }

    // Ugyanaz, de a cél tulajdonosát közvetlenül megadva (HUMAN vagy AI).
    public Vehicle(String id, int row, int column, int length,
                   Orientation orientation, TargetOwner targetOwner) {
        this(id, VehicleColor.fromMarker(id), row, column, length, orientation, targetOwner);
    }

    // A teljes kanonikus forma szín és tulajdonos közvetlen megadásával.
    public Vehicle(String id, VehicleColor color, int row, int column, int length,
                   Orientation orientation, boolean target) {
        this(id, color, row, column, length, orientation,
                target ? TargetOwner.HUMAN : null);
    }

    // Megadja, hogy a jármű céljármű-e (emberi vagy AI).
    public boolean target() {
        return targetOwner != null;
    }

    // A rövid jelölőből adja meg a jármű színét.
    public String marker() {
        return color.marker();
    }

    // A jármű által a kezdőpozícióban elfoglalt összes cella.
    public List<Obstacles.Cell> occupiedCells() {
        return occupiedCellsAt(row, column);
    }

    // A jármű által elfoglalt cellák tetszőleges kezdőpozícióból —
    // a mozgás-szimuláció (GameSession.moveSteps) ezt használja.
    public List<Obstacles.Cell> occupiedCellsAt(int startRow, int startColumn) {
        List<Obstacles.Cell> cells = new ArrayList<>(length);
        for (int offset = 0; offset < length; offset++) {
            int occupiedRow = startRow + (orientation == Orientation.VERTICAL ? offset : 0);
            int occupiedColumn = startColumn
                    + (orientation == Orientation.HORIZONTAL ? offset : 0);
            cells.add(new Obstacles.Cell(occupiedRow, occupiedColumn));
        }
        return List.copyOf(cells);
    }

    // Megmondja, hogy a jármű a megadott rácspontot lefedi-e.
    public boolean occupies(int row, int column) {
        return occupiedCells().contains(new Obstacles.Cell(row, column));
    }

    // A pálya méretével együtt a belső pozíciót felhasználói koordinátává alakítja.
    public GridCoordinate coordinate(int rowCount, int columnCount) {
        return GridCoordinate.fromGrid(row, column, rowCount, columnCount);
    }
}
