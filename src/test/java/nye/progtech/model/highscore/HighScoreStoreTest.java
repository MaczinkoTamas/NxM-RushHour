package nye.progtech.model.highscore;

import nye.progtech.persistence.highscore.HighScoreStore;
import nye.progtech.model.mainmenu.settings.Difficulty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;


class HighScoreStoreTest {

    // JUnit által biztosított ideiglenes könyvtár, amely minden teszt
    // előtt létrejön és utánuk törlődik. A high score XML fájl ide kerül.

    @TempDir
    Path temporaryDirectory;

    // Teszteli, hogy a store nehézségenként külön tárolja a legjobb
    // eredményt, és csak a jobbat fogadja el.

    @Test
    void storesTheBestScoreSeparatelyForEachDifficulty() throws IOException {
        HighScoreStore store = new HighScoreStore(temporaryDirectory.resolve("highscores.xml"));

        // Anna 4500 — első EASY rekord, elmentve.
        assertTrue(store.recordIfBest(new HighScore(Difficulty.EASY, "Anna", 4_500)));
        // Béla 4000 — rosszabb, mint Anna 4500, elutasítva.
        assertFalse(store.recordIfBest(new HighScore(Difficulty.EASY, "Béla", 4_000)));
        // Csilla 5000 — jobb, mint Anna 4500, felülírja.
        assertTrue(store.recordIfBest(new HighScore(Difficulty.EASY, "Csilla", 5_000)));
        // Dénes 2500 — HARD nehézség, külön tárolva.
        assertTrue(store.recordIfBest(new HighScore(Difficulty.HARD, "Dénes", 2_500)));

        // EASY legjobb: Csilla 5000 (felülírta Anna 4500-át).
        assertEquals(new HighScore(Difficulty.EASY, "Csilla", 5_000),
                store.ranking(Difficulty.EASY).getFirst());
        // HARD legjobb: Dénes 2500.
        assertEquals(new HighScore(Difficulty.HARD, "Dénes", 2_500),
                store.ranking(Difficulty.HARD).getFirst());
        // Összesen 2 rekord (EASY + HARD, nehézségenként egy).
        assertEquals(2, store.loadAll().size());
    }

    // Teszteli, hogy egy hibás XML fájl esetén a loadAll metódus
    // IOException-t dob.

    @Test
    void reportsMalformedHighScoreFile() throws IOException {
        Path file = temporaryDirectory.resolve("highscores.xml");
        // Szándékosan hibás XML: nem <highscores> a gyökérelem.
        Files.writeString(file, "<wrong/>");
        HighScoreStore store = new HighScoreStore(file);

        assertThrows(IOException.class, store::loadAll);
    }
}
