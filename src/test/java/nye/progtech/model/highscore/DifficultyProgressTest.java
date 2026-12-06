package nye.progtech.model.highscore;

import nye.progtech.model.mainmenu.settings.Difficulty;
import nye.progtech.persistence.LevelLoader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DifficultyProgressTest {
    // A kategória csak a hat különböző pálya után zárul le, az eredmény után a számláló újraindul.
    @Test
    void countsSixDistinctCompletedLevelsAndCalculatesTheirCombinedScore() throws IOException {
        DifficultyProgress progress = new DifficultyProgress();
        // Betöltjük az összes EASY nehézségű pályát.
        var easyLevels = LevelLoader.loadLevels().stream()
                .filter(level -> level.difficulty() == Difficulty.EASY)
                .toList();
        // Az első 5 pályát 1 lépéssel teljesítjük – ezek nem zárják le még a kategóriát.
        for (int index = 0; index < easyLevels.size() - 1; index++) {
            assertTrue(progress.complete(easyLevels.get(index), 1).isEmpty());
        }
        // 5 különböző pálya teljesítése után a kategória még nincs lezárva.
        assertEquals(5, progress.completedCount(Difficulty.EASY));

        // A 6. különleges pálya 1 lépéssel lezárja az EASY kategóriát.
        var completedRun = progress.complete(easyLevels.getLast(), 1);

        assertTrue(completedRun.isPresent());
        assertEquals(Difficulty.EASY, completedRun.get().difficulty());
        // Összpontszám: 5 × 990 + 990 = 5 940 pont.
        assertEquals(5_940, completedRun.get().score());
        // Kategóriabezárás után a számláló nullázódik.
        assertEquals(0, progress.completedCount(Difficulty.EASY));
    }

    // Újrajátszáskor a jobb pontszám marad meg, a nehézségek haladása pedig külön fut.
    @Test
    void repeatedLevelDoesNotCountTwiceAndCategoriesProgressIndependently()
            throws IOException {
        DifficultyProgress progress = new DifficultyProgress();
        var levels = LevelLoader.loadLevels();
        // Betöltjük az EASY, MEDIUM és HARD nehézségű pályákat külön-külön.
        var easy = levels.stream().filter(level -> level.difficulty() == Difficulty.EASY)
                .toList();
        var medium = levels.stream().filter(level -> level.difficulty() == Difficulty.MEDIUM)
                .toList();
        var hard = levels.stream().filter(level -> level.difficulty() == Difficulty.HARD)
                .toList();


        progress.complete(easy.getFirst(), 5);
        progress.complete(easy.getFirst(), 2);
        // Egy MEDIUM pályát 1 lépéssel teljesítjük.
        progress.complete(medium.getFirst(), 1);
        // Egy HARD pályát 1 lépéssel teljesítjük.
        progress.complete(hard.getFirst(), 1);

        // Minden nehézségben csak 1 különböző pálya van teljesítve.
        assertEquals(1, progress.completedCount(Difficulty.EASY));
        assertEquals(1, progress.completedCount(Difficulty.MEDIUM));
        assertEquals(1, progress.completedCount(Difficulty.HARD));

        // A többi EASY pályát (index 1-tól kezdve) 1 lépéssel teljesítjük, így lezárjuk az EASY kategóriát.
        // A második teljesítés 980 pontja váltja az első 950 pontját.
        Optional<DifficultyProgress.CompletedRun> run = Optional.empty();
        for (int index = 1; index < easy.size(); index++) {
            run = progress.complete(easy.get(index), 1);
        }
        assertTrue(run.isPresent());
        // Összpontszám: 5 × 990 + 980 = 5 930 pont.
        assertEquals(5_930, run.get().score());
        // A MEDIUM kategória még nem zárul le, mert csak 2 különböző pálya van teljesítve belőle.
        assertTrue(progress.complete(medium.get(1), 1).isEmpty());
    }
}
