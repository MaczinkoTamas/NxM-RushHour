package nye.progtech.model.highscore;

import nye.progtech.model.mainmenu.settings.Difficulty;
import nye.progtech.model.map.ExitSide;
import nye.progtech.model.map.GridCoordinate;
import nye.progtech.model.map.Level;
import nye.progtech.model.map.Obstacles;
import nye.progtech.model.map.Orientation;
import nye.progtech.model.map.TargetOwner;
import nye.progtech.model.map.Vehicle;
import nye.progtech.model.map.VehicleColor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;


class DifficultyProgressTest {

    // --- Tesztpályák készítése ---
    private static Level level(int id, Difficulty difficulty) {
        int size = difficulty == Difficulty.EASY ? 6 : 10;
        int humanRow = size / 2 - 1;
        List<Vehicle> vehicles = new ArrayList<>();
        // HUMAN céljármű: piros RR, vízszintes, a középső sorban.
        vehicles.add(new Vehicle("RR", VehicleColor.RED, humanRow, 0, 2,
                Orientation.HORIZONTAL, TargetOwner.HUMAN));
        // AI céljármű: BB, vízszintes, a bal felső sarokban.
        vehicles.add(new Vehicle("BB", 0, size - 2, 2, Orientation.HORIZONTAL, TargetOwner.AI));
        // Maradék járművek: a nehézség által megkövetelt szám (EASY=6, MEDIUM=14,
        // HARD=18) mínusz a 2 céljármű. A markerek a VehicleColor enumban
        // létező színekre mutatnak.
        String[] markers = {"GG", "YY", "OO", "PP", "CC", "WW", "KK", "MM", "TT", "NN",
                            "SS", "DD", "EE", "FF", "HH", "JJ"};
        int needed = difficulty.vehicleCount() - vehicles.size();
        int row = 1;
        int col = 0;
        boolean vertical = true;
        for (int i = 0; i < needed; i++) {
            // Ha a pozíció átfedne, jobbra lépünk, amíg szabad helyet nem talál.
            while (overlaps(vehicles, row, col, 2, vertical
                    ? Orientation.VERTICAL : Orientation.HORIZONTAL)) {
                col += 2;
                if (col >= size - 1) {
                    col = 0;
                    row++;
                }
            }
            vehicles.add(new Vehicle(markers[i], row, col, 2,
                    vertical ? Orientation.VERTICAL : Orientation.HORIZONTAL, false));
            col += 2;
            if (col >= size - 1) {
                col = 0;
                row++;
            }
            vertical = !vertical;
        }
        // Kijárat koordinátája: a HUMAN céljármű sorának jobb széle.
        String exitNotation = String.valueOf((char) ('A' + size)) + (size - humanRow);
        return new Level(id, "Pálya-" + id, size, size, ExitSide.RIGHT,
                GridCoordinate.parse(exitNotation),
                difficulty, vehicles, new Obstacles(List.of()));
    }

    // Ellenőrzi, hogy egy adott pozícióban elhelyezett jármű átfedne-e
    // már meglévő járművekkel. Nem hoz létre Vehicle objektumot (ami
    // validálná a színt), hanem közvetlenül számolja a cellákat.
    private static boolean overlaps(List<Vehicle> vehicles, int row, int col,
            int length, Orientation orientation) {
        for (int offset = 0; offset < length; offset++) {
            int probeRow = row + (orientation == Orientation.VERTICAL ? offset : 0);
            int probeCol = col + (orientation == Orientation.HORIZONTAL ? offset : 0);
            for (Vehicle v : vehicles) {
                if (v.occupies(probeRow, probeCol)) {
                    return true;
                }
            }
        }
        return false;
    }

    // Létrehoz 6 különböző azonosítójú (1–6) pályát az adott nehézségen.
    private static List<Level> sixLevels(Difficulty difficulty) {
        return IntStream.rangeClosed(1, 6)
                .mapToObj(id -> level(id, difficulty))
                .toList();
    }

    // --- Fő forgatókönyvek: minden nehézségre ---

    // 6 különböző pálya 1 lépéses teljesítése: az első 5 nem zárja le a
    // kategóriát, a 6. igen. Összpontszám: 6 × (1000 - 10) = 5940.
    // Lezárás után completedCount = 0.
    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void sixDistinctLevelsCompleteCategoryAndSumTheirScores(Difficulty difficulty) {
        DifficultyProgress progress = new DifficultyProgress();
        List<Level> levels = sixLevels(difficulty);

        for (int i = 0; i < 5; i++) {
            assertTrue(progress.complete(levels.get(i), 1).isEmpty());
        }
        assertEquals(5, progress.completedCount(difficulty));

        Optional<DifficultyProgress.CompletedRun> run = progress.complete(levels.get(5), 1);

        assertTrue(run.isPresent());
        assertEquals(difficulty, run.get().difficulty());
        assertEquals(5_940, run.get().score());
        assertEquals(0, progress.completedCount(difficulty));
    }

    // Ugyanazon pálya ismételt teljesítése: a jobb pontszám marad.
    // 5 lépés (950 pont) → 2 lépés (980 pont) nyer.
    // Összpontszám: 5 × 990 + 980 = 5930.
    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void repeatedLevelKeepsHigherScore(Difficulty difficulty) {
        DifficultyProgress progress = new DifficultyProgress();
        List<Level> levels = sixLevels(difficulty);

        progress.complete(levels.get(0), 5);
        progress.complete(levels.get(0), 2);
        assertEquals(1, progress.completedCount(difficulty));

        Optional<DifficultyProgress.CompletedRun> run = Optional.empty();
        for (int i = 1; i < 6; i++) {
            run = progress.complete(levels.get(i), 1);
        }
        assertTrue(run.isPresent());
        assertEquals(5_930, run.get().score());
    }

    // 5 különböző pálya nem zárja le a kategóriát — hiányzik a 6.
    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void fewerThanSixLevelsDoesNotCompleteCategory(Difficulty difficulty) {
        DifficultyProgress progress = new DifficultyProgress();
        List<Level> levels = sixLevels(difficulty);

        for (int i = 0; i < 5; i++) {
            assertTrue(progress.complete(levels.get(i), 1).isEmpty());
        }
        assertEquals(5, progress.completedCount(difficulty));
    }

    // Felső határ: 0 lépés = maximális pontszám. 6 × 1000 = 6000.
    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void zeroStepsYieldsMaxScore(Difficulty difficulty) {
        DifficultyProgress progress = new DifficultyProgress();
        List<Level> levels = sixLevels(difficulty);

        Optional<DifficultyProgress.CompletedRun> run = Optional.empty();
        for (int i = 0; i < 6; i++) {
            run = progress.complete(levels.get(i), 0);
        }
        assertTrue(run.isPresent());
        assertEquals(6_000, run.get().score());
    }

    // Pontszámítás alsó határa: 100 lépés = pontosan 0 pont. 6 × 0 = 0.
    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void exactlyOneHundredStepsYieldsZeroPoints(Difficulty difficulty) {
        DifficultyProgress progress = new DifficultyProgress();
        List<Level> levels = sixLevels(difficulty);

        Optional<DifficultyProgress.CompletedRun> run = Optional.empty();
        for (int i = 0; i < 6; i++) {
            run = progress.complete(levels.get(i), 100);
        }
        assertTrue(run.isPresent());
        assertEquals(0, run.get().score());
    }

    // 100-nál több lépés: Math.max clamping miatt 0 pont. 6 × 0 = 0. */
    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void moreThanOneHundredStepsClampedToZero(Difficulty difficulty) {
        DifficultyProgress progress = new DifficultyProgress();
        List<Level> levels = sixLevels(difficulty);

        Optional<DifficultyProgress.CompletedRun> run = Optional.empty();
        for (int i = 0; i < 6; i++) {
            run = progress.complete(levels.get(i), 250);
        }
        assertTrue(run.isPresent());
        assertEquals(0, run.get().score());
    }

    // --- Kategoriák független haladása (vegyes nehézségek) ---

    // A három kategória egymástól függetlenül halad: az egyik lezárása
    // nem érinti a többi állapotát. EASY lezárása után MEDIUM és HARD
    // completedCount érintetlen marad.
    @Test
    void categoriesProgressIndependentlyAcrossDifficulties() {
        DifficultyProgress progress = new DifficultyProgress();
        List<Level> easy = sixLevels(Difficulty.EASY);
        List<Level> medium = sixLevels(Difficulty.MEDIUM);
        List<Level> hard = sixLevels(Difficulty.HARD);

        // Mindegyik nehézségből 1 pálya teljesítve.
        progress.complete(easy.get(0), 1);
        progress.complete(medium.get(0), 1);
        progress.complete(hard.get(0), 1);
        assertEquals(1, progress.completedCount(Difficulty.EASY));
        assertEquals(1, progress.completedCount(Difficulty.MEDIUM));
        assertEquals(1, progress.completedCount(Difficulty.HARD));

        // EASY-t befelezzük — a többi nem záródik le.
        Optional<DifficultyProgress.CompletedRun> easyRun = Optional.empty();
        for (int i = 1; i < 6; i++) {
            easyRun = progress.complete(easy.get(i), 1);
        }
        assertTrue(easyRun.isPresent());
        assertEquals(0, progress.completedCount(Difficulty.EASY));
        assertEquals(1, progress.completedCount(Difficulty.MEDIUM));
        assertEquals(1, progress.completedCount(Difficulty.HARD));

        // MEDIUM-t is befelezzük — HARD még mindig 1.
        Optional<DifficultyProgress.CompletedRun> mediumRun = Optional.empty();
        for (int i = 1; i < 6; i++) {
            mediumRun = progress.complete(medium.get(i), 1);
        }
        assertTrue(mediumRun.isPresent());
        assertEquals(0, progress.completedCount(Difficulty.MEDIUM));
        assertEquals(1, progress.completedCount(Difficulty.HARD));
    }

    // --- Validáció ---

    // null level → NullPointerException (Objects.requireNonNull).
    @Test
    void nullLevelThrowsNullPointerException() {
        DifficultyProgress progress = new DifficultyProgress();
        assertThrows(NullPointerException.class, () -> progress.complete(null, 1));
    }

    // Negatív steps → IllegalArgumentException (explicit ellenőrzés).
    @Test
    void negativeStepsThrowsIllegalArgumentException() {
        DifficultyProgress progress = new DifficultyProgress();
        Level level = level(1, Difficulty.EASY);
        assertThrows(IllegalArgumentException.class, () -> progress.complete(level, -1));
    }

    // --- completedCount ---

    // Nem kezdett nehézség completedCount = 0 (getOrDefault üres map).
    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void unstartedDifficultyHasZeroCompletedCount(Difficulty difficulty) {
        DifficultyProgress progress = new DifficultyProgress();
        assertEquals(0, progress.completedCount(difficulty));
    }
}
