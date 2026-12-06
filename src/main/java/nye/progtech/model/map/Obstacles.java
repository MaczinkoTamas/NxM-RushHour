package nye.progtech.model.map;

import java.util.List;

// A pályán lévő akadálycellákat változtathatatlan listaként tárolja.
// A Level ezt a mezőben kapja, és validálja, hogy az akadályok a táblán
// belül vannak és nem fednek járművet vagy másik akadályt.
public record Obstacles(List<Cell> cells) {
    // Másolatot készít a bemeneti listáról, hogy a későbbi külső
    // módosítások ne befolyásolják a tárolt akadályokat.
    public Obstacles {
        cells = List.copyOf(cells);
    }

    // Egyetlen akadálycellát jelöl a belső, felülről indexelt rácsban.
    public record Cell(int row, int column) {
        // A belső rácskoordinátát a játékos által használt koordinátává alakítja.
        public GridCoordinate coordinate(int rowCount, int columnCount) {
            return GridCoordinate.fromGrid(row, column, rowCount, columnCount);
        }
    }
}
