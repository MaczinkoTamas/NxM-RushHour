package nye.progtech.model;

import java.util.List;
import java.util.Objects;

// Egy névvel ellátott játékállás pillanatképe: melyik pálya, hány lépésnél
// tart a játék, és hol állnak a járművek. A GameSaveStore ezt az
// objektumot írja/olvassa XML-be; a GameSession.save(name) készíti el.

public record GameSave(
        // A mentés neve; a keresés kis- és nagybető-független, a nevek egyediek.
        String name,
        // A pálya azonosítója a levels.xml-ből (legalább 1).
        int levelId,
        // A megtett lépések száma (nem negatív).
        int steps,
        // A járművek pillanatnyi rácspozíciói a mentés idején.
        List<VehiclePosition> vehiclePositions
) {
    // Validálja a mezőket, és a pozíciólistáról védelmi másolatot készít.
    public GameSave {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Save name must not be blank");
        }
        if (levelId < 1) {
            throw new IllegalArgumentException("Level ID must be positive");
        }
        if (steps < 0) {
            throw new IllegalArgumentException("Step count must not be negative");
        }
        // A mentés saját, nem módosítható példányt tárol a pozíciók listájából.
        vehiclePositions = List.copyOf(vehiclePositions);
    }

    // Egy jármű pillanatnyi pozíciója a mentésben.
    public record VehiclePosition(
            // A jármű azonosítója (pl. "RR"); nem lehet üres.
            String vehicleId,
            // A jármű kezdőcellájának sora a belső, felülről indexelt rácsban.
            int row,
            // A jármű kezdőcellájának oszlopa; mindkettő nem negatív.
            int column
    ) {
        // Validálja, hogy az azonosító nem üres és a koordináták nem negatívak.
        public VehiclePosition {
            Objects.requireNonNull(vehicleId, "vehicleId");
            if (vehicleId.isBlank()) {
                throw new IllegalArgumentException("Vehicle ID must not be blank");
            }
            if (row < 0 || column < 0) {
                throw new IllegalArgumentException("Vehicle coordinates must not be negative");
            }
        }
    }
}
