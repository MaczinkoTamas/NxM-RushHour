package nye.progtech.service;

import nye.progtech.model.GameSave;
import nye.progtech.model.map.Level;
import nye.progtech.model.map.Vehicle;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// A GameSave-ből való visszaállítás lépéseit végzi: a mentett pozíciókat
// a pálya járműveihez rendeli azonosító alapján, majd a
// SavedVehicleValidatorral ellenőrzi azokat. A GameSession save-konstruktorá
// hívja; a kapuk (eltérő pálya, hiányzó/duplikált jármű) itt dobják a
// IllegalArgumentException-t.
final class SaveRestorer {
    private SaveRestorer() {
    }

    // A mentés érvényességét ellenőrzi, és a helyreállított, immutábilis
    // járműlistát adja vissza a megadott alap-lista (a pálya kezdőállása)
    // alapján.
    static List<Vehicle> restore(Level level, GameSave save, List<Vehicle> baseVehicles) {
        if (save.levelId() != level.id()) {
            throw new IllegalArgumentException("The save belongs to a different level.");
        }
        if (save.vehiclePositions().size() != baseVehicles.size()) {
            throw new IllegalArgumentException("The save does not contain every vehicle.");
        }

        List<Vehicle> restoredVehicles = new ArrayList<>(baseVehicles);
        Set<String> restoredIds = new HashSet<>();
        for (GameSave.VehiclePosition position : save.vehiclePositions()) {
            if (!restoredIds.add(position.vehicleId())) {
                throw new IllegalArgumentException("The save contains a duplicate vehicle position.");
            }
            int index = findVehicleIndex(baseVehicles, position.vehicleId());
            Vehicle original = baseVehicles.get(index);
            // A mentett pozíciót az azonosító alapján az eredeti járműre képezi (a többi mező változatlan).
            restoredVehicles.set(index, new Vehicle(original.id(), original.color(),
                    position.row(), position.column(), original.length(),
                    original.orientation(), original.targetOwner()));
        }

        // A helyreállított állásnak is meg kell felelnie a pályaszabályoknak
        // (nincs átfedés, a céljárművek a helyükön vannak stb.).
        SavedVehicleValidator.validate(level, restoredVehicles);
        return List.copyOf(restoredVehicles);
    }

    // Az azonosító alapján megkeresi a jármű indexét a listában.
    private static int findVehicleIndex(List<Vehicle> vehicles, String vehicleId) {
        for (int index = 0; index < vehicles.size(); index++) {
            if (vehicles.get(index).id().equals(vehicleId)) {
                return index;
            }
        }
        throw new IllegalArgumentException("Ismeretlen autóazonosító: " + vehicleId);
    }
}
