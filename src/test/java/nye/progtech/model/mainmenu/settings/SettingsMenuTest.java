package nye.progtech.model.mainmenu.settings;

import nye.progtech.persistence.LevelLoader;
import nye.progtech.ui.MainMenu;
import nye.progtech.ui.PlayMenu;
import nye.progtech.ui.SettingsMenu;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

//A SettingsMenu osztály egységtesztjei.

 // A SettingsMenu a beállítások menü állapotát tárolja: a GameSettings
 // értékobjektumot (nehézség + játékmód) és az összes betöltött pályát.
 // A menü a kiválasztott nehézséghez tartozó pályákat listázza,
 // körbejáró nehézség- és játékmód-váltást, valamint immutable
 // másolatokat adó módosító metódusokat kínál.

class SettingsMenuTest {

    // Teszteli, hogy a menü megnyitásakor az alapértelmezett beállítások
    // érvényesek: EASY nehézség, SINGLE_PLAYER játékmód és 6 pálya.

    @Test
    void opensWithDefaultSettings() throws IOException {
        var levels = LevelLoader.loadLevels();
        SettingsMenu menu = new MainMenu().openSettingsMenu(levels);

        assertEquals(new GameSettings(Difficulty.EASY, GameMode.SINGLE_PLAYER),
                menu.settings());
        assertEquals(Difficulty.EASY, menu.selectedDifficulty());
        assertEquals(GameMode.SINGLE_PLAYER, menu.settings().gameMode());
        assertTrue(menu.settings().botEnabled());
        assertEquals(Difficulty.LEVELS_PER_DIFFICULTY, menu.levelNames().size());
    }

    // Teszteli, hogy a menü mindhárom nehézséget felsorolja, és a
    // difficultyNames() a magyar megjelenítési neveket adja vissza.

    @Test
    void listsAllDifficulties() throws IOException {
        var levels = LevelLoader.loadLevels();
        SettingsMenu menu = new MainMenu().openSettingsMenu(levels);

        assertEquals(List.of(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD),
                menu.difficulties());
        assertEquals(List.of("Könnyű", "Közepes", "Nehéz"), menu.difficultyNames());
    }

    // Teszteli, hogy a nextDifficulty() körbejárva végigmegy a három
    // nehézségen: EASY -> MEDIUM -> HARD -> EASY.

    @Test
    void cyclesThroughDifficultiesWithNext() throws IOException {
        var levels = LevelLoader.loadLevels();
        SettingsMenu menu = new MainMenu().openSettingsMenu(levels);

        SettingsMenu medium = menu.nextDifficulty();
        assertEquals(Difficulty.MEDIUM, medium.selectedDifficulty());
        assertEquals(Difficulty.LEVELS_PER_DIFFICULTY, medium.levelNames().size());

        SettingsMenu hard = medium.nextDifficulty();
        assertEquals(Difficulty.HARD, hard.selectedDifficulty());
        assertEquals("Szűk átjáró", hard.levelNames().getFirst());
        assertEquals("Végső torlódás", hard.levelNames().getLast());

        // A HARD után a választás visszaugrik az EASY-re.
        assertEquals(Difficulty.EASY, hard.nextDifficulty().selectedDifficulty());
    }

    // Teszteli, hogy a previousDifficulty() is körbejár: EASY -> HARD -> MEDIUM -> EASY.

    @Test
    void cyclesThroughDifficultiesWithPrevious() throws IOException {
        var levels = LevelLoader.loadLevels();
        SettingsMenu menu = new MainMenu().openSettingsMenu(levels);

        // Az EASY előtt a választás az utolsóra, a HARD-ra ugrik.
        SettingsMenu hard = menu.previousDifficulty();
        assertEquals(Difficulty.HARD, hard.selectedDifficulty());
        assertEquals(Difficulty.LEVELS_PER_DIFFICULTY, hard.levelNames().size());

        assertEquals(Difficulty.MEDIUM, hard.previousDifficulty().selectedDifficulty());
        assertEquals(Difficulty.EASY,
                hard.previousDifficulty().previousDifficulty().selectedDifficulty());
    }

    // Teszteli, hogy a nehézségváltás a játékmódot, a játékmódváltás pedig
    // a kiválasztott nehézséget változatlanul hagyja.

    @Test
    void preservesSettingsWhenSwitchingOptions() throws IOException {
        var levels = LevelLoader.loadLevels();
        SettingsMenu menu = new MainMenu().openSettingsMenu(levels)
                .selectDifficulty(Difficulty.MEDIUM)
                .toggleGameMode();

        assertEquals(GameMode.TWO_PLAYER, menu.settings().gameMode());
        assertFalse(menu.settings().botEnabled());
        assertEquals(Difficulty.MEDIUM, menu.selectedDifficulty());
        assertEquals("Rakparti torlódás", menu.levelNames().getFirst());

        // Visszaváltás SINGLE_PLAYER-re: nehézség továbbra is MEDIUM marad.
        SettingsMenu backToSingle = menu.toggleGameMode();
        assertEquals(GameMode.SINGLE_PLAYER, backToSingle.settings().gameMode());
        assertTrue(backToSingle.settings().botEnabled());
        assertEquals(Difficulty.MEDIUM, backToSingle.selectedDifficulty());
    }

    // Teszteli, hogy a difficultyLevels() és a levelNames() a kiválasztott
    // nehézséghez tartozó pályákat adja vissza, a megfelelő sorrendben.

    @Test
    void showsLevelsForSelectedDifficulty() throws IOException {
        var levels = LevelLoader.loadLevels();
        SettingsMenu menu = new MainMenu().openSettingsMenu(levels);

        assertEquals(List.of("Nyitott garázs", "Kettős torlasz", "Átjáró",
                        "Sarokzár", "Kanyargó út", "Utolsó manőver"),
                menu.levelNames());

        SettingsMenu hard = menu.selectDifficulty(Difficulty.HARD);
        assertEquals("Szűk átjáró", hard.levelNames().getFirst());
        assertEquals("Végső torlódás", hard.levelNames().getLast());
        assertTrue(hard.difficultyLevels().stream()
                .allMatch(level -> level.difficulty() == Difficulty.HARD));
    }

    // Teszteli, hogy a módosító metódusok (selectDifficulty, nextDifficulty,
    // previousDifficulty, toggleGameMode) nem módosítják az eredeti menüt.

    @Test
    void modifiersDoNotMutateOriginalMenu() throws IOException {
        var levels = LevelLoader.loadLevels();
        SettingsMenu menu = new MainMenu().openSettingsMenu(levels);

        menu.selectDifficulty(Difficulty.HARD);
        menu.nextDifficulty();
        menu.previousDifficulty();
        menu.toggleGameMode();

        assertEquals(Difficulty.EASY, menu.selectedDifficulty());
        assertEquals(GameMode.SINGLE_PLAYER, menu.settings().gameMode());
        assertEquals("Nyitott garázs", menu.levelNames().getFirst());
    }

    // A főmenübe mentett nehézségnek a pályaválasztó megnyitásakor is érvényesülnie kell.
    @Test
    void appliedDifficultyIsUsedWhenOpeningPlayMenu() throws IOException {
        var levels = LevelLoader.loadLevels();
        MainMenu mainMenu = new MainMenu();
        SettingsMenu updatedSettings = mainMenu.openSettingsMenu(levels)
                .selectDifficulty(Difficulty.HARD);
        MainMenu updatedMainMenu = mainMenu.withSettings(updatedSettings);

        PlayMenu playMenu = updatedMainMenu.openPlayMenu(levels);

        assertEquals(Difficulty.HARD, playMenu.selectedDifficulty());
        assertEquals(updatedSettings.levelNames(), playMenu.levelNames());
    }
}
