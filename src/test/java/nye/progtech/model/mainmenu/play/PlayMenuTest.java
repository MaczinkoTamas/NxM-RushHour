package nye.progtech.model.mainmenu.play;

import nye.progtech.model.mainmenu.settings.Difficulty;
import nye.progtech.persistence.LevelLoader;
import nye.progtech.ui.MainMenu;
import nye.progtech.ui.PlayMenu;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayMenuTest {
    @Test
    void showsLevelsForSelectedDifficulty() throws IOException {
        var levels = LevelLoader.loadLevels();
        PlayMenu menu = new MainMenu().openPlayMenu(levels);

        assertEquals(3, menu.difficultyNames().size());
        assertEquals(Difficulty.EASY, menu.selectedDifficulty());
        assertEquals(6, menu.levelNames().size());
        assertEquals("Nyitott garázs", menu.levelNames().getFirst());
    }

    @Test
    void selectsAnotherDifficultyAndShowsOnlyItsLevels() throws IOException {
        var levels = LevelLoader.loadLevels();
        PlayMenu menu = new MainMenu().openPlayMenu(levels)
                .selectDifficulty(Difficulty.MEDIUM);

        assertEquals(Difficulty.MEDIUM, menu.selectedDifficulty());
        assertEquals(Difficulty.LEVELS_PER_DIFFICULTY, menu.levelNames().size());
        assertEquals("Rakparti torlódás", menu.levelNames().getFirst());
    }
}
