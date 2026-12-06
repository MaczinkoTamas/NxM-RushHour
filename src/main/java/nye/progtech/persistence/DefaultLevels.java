package nye.progtech.persistence;

import nye.progtech.model.mainmenu.settings.Difficulty;
import nye.progtech.model.map.ExitSide;
import nye.progtech.model.map.GridCoordinate;
import nye.progtech.model.map.Level;
import nye.progtech.model.map.Obstacles;
import nye.progtech.model.map.Orientation;
import nye.progtech.model.map.TargetOwner;
import nye.progtech.model.map.Vehicle;
import nye.progtech.model.map.VehicleColor;

import java.util.ArrayList;
import java.util.List;

// A LevelLoader tartalék-pályái: ha a levels.xml nem található vagy
// hibás, a játék ezekkel a programozottan generált, mindig érvényes
// pályákkal is el tud indulni. Nehézségenként egyetlen, minimális
// tesztpályát készít (nem a teljes 6+6+6 pályás készletet).

final class DefaultLevels {

    // A nem cél-járművek azonosítói a generálás sorrendjében; a szín a
    // marker betűből (VehicleColor.fromMarker) származik.
    private static final String[] VEHICLE_IDS = {
        "BB", "GG", "YY", "OO", "PP", "CC", "WW", "KK", "MM", "TT", "NN", "SS", "DD",
        "EE", "FF", "HH", "JJ"
    };

    private DefaultLevels() {
    }

    // Létrehozza a nehézségenként egyetlen alapértelmezett pályát.
    static List<Level> create() {
        List<Level> levels = new ArrayList<>();
        int id = 1;
        for (Difficulty difficulty : Difficulty.values()) {
            levels.add(createLevel(id++, difficulty));
        }
        return List.copyOf(levels);
    }

    // Egyetlen pálya generálása a megadott nehézséghez: a tábla mérete,
    // a céljárművek száma és a nehézség által előírt járműszám szerint.
    private static Level createLevel(int id, Difficulty difficulty) {
        int rowCount = switch (difficulty) {
            case EASY -> 6;
            case MEDIUM -> 8;
            case HARD -> 10;
        };
        int columnCount = rowCount;
        // A kijárat a jobb oldalon, a 4. rangon van; a koordináta
        // oszlopindexe a táblán kívüli oszlopot jelenti.
        GridCoordinate exit = new GridCoordinate(columnCount, 4);
        int targetRow = exit.rowIndex(rowCount);
        List<Vehicle> vehicles = new ArrayList<>();
        // Az emberi céljármű a kijárat sorában, a bal széltől indul.
        vehicles.add(new Vehicle("RR", VehicleColor.RED, targetRow, 0, 2,
                Orientation.HORIZONTAL, TargetOwner.HUMAN));
        // Az AI céljármű a felső sorban, a jobb széltől indul.
        int aiTargetRow = 0;
        vehicles.add(new Vehicle("BB", aiTargetRow, columnCount - 2, 2,
                Orientation.HORIZONTAL, TargetOwner.AI));

        // A két céljármű mellett a nehézség által előírt számú másik autót helyezi el.
        int nextVehicle = 1;
        for (int row = 0; row < rowCount
                && nextVehicle < difficulty.vehicleCount() - 1; row++) {
            if (row == targetRow || row == aiTargetRow) {
                continue;
            }
            for (int column = 0; column + 1 < columnCount
                    && nextVehicle < difficulty.vehicleCount() - 1; column += 2) {
                String vehicleId = VEHICLE_IDS[nextVehicle];
                TargetOwner owner = nextVehicle == 0 ? TargetOwner.AI : null;
                vehicles.add(new Vehicle(vehicleId, row, column, 2,
                        Orientation.HORIZONTAL, owner));
                nextVehicle++;
            }
        }

        List<Obstacles.Cell> obstacleCells = new ArrayList<>();
        // A nehézséggel arányosan egyre több akadály kerül a pályára.
        int obstacleLimit = switch (difficulty) {
            case EASY -> 2;
            case MEDIUM -> 5;
            case HARD -> 10;
        };
        for (int row = 0; row < rowCount && obstacleCells.size() < obstacleLimit; row++) {
            if (row == targetRow || row == aiTargetRow) {
                continue;
            }
            for (int column = 0; column < columnCount && obstacleCells.size() < obstacleLimit; column++) {
                Obstacles.Cell cell = new Obstacles.Cell(row, column);
                if (!isOccupied(vehicles, row, column)) {
                    obstacleCells.add(cell);
                }
            }
        }

        return new Level(id, "Alapértelmezett pálya — " + difficulty.displayName(),
                rowCount, columnCount, ExitSide.RIGHT, exit, difficulty,
                vehicles, new Obstacles(obstacleCells));
    }

    // Megnézi, hogy a jármű valamelyik mezője elfoglalja-e a megadott cellát.
    private static boolean isOccupied(List<Vehicle> vehicles, int row, int column) {
        return vehicles.stream().anyMatch(vehicle -> occupies(vehicle, row, column));
    }

    private static boolean occupies(Vehicle vehicle, int row, int column) {
        return vehicle.occupies(row, column);
    }
}
