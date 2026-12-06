package nye.progtech.model.mainmenu;

import nye.progtech.model.mainmenu.settings.Difficulty;
import nye.progtech.model.mainmenu.settings.GameMode;
import nye.progtech.model.mainmenu.settings.GameSettings;
import nye.progtech.persistence.LevelLoader;
import nye.progtech.ui.MainMenu;
import nye.progtech.ui.PlayMenu;
import nye.progtech.ui.SettingsMenu;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

//A MainMenu osztály egységtesztjei.

 // A MainMenu a főmenü állapotát tárolja: a címet, a menüpontok listáját
 // és a játék beállításait (GameSettings). Ebből nyithatók a
 // pályaválasztó (openPlayMenu) és a beállítások menüje (openSettingsMenu),
 // a withSettings pedig a frissített beállításokkal tér vissza.

class MainMenuTest {

    // Teszteli, hogy a parameterless konstruktor a várt alapértelmezett
    // menüpontokat és az alapértelmezett beállításokat (EASY + SINGLE_PLAYER) adja.

    @Test
    void initializesDefaultOptionsAndSettings() {
        MainMenu menu = new MainMenu();

        assertEquals("Főmenü", menu.title());
        assertEquals(List.of("Játék", "Mentés betöltése", "Beállítások", "Ranglista", "Kilépés"),
                menu.options());
        assertEquals(new GameSettings(), menu.settings());
        assertEquals(Difficulty.EASY, menu.settings().difficulty());
        assertEquals(GameMode.SINGLE_PLAYER, menu.settings().gameMode());
    }

    // Teszteli, hogy az egy- és kétszavas konstruktorok az alapértelmezett
    // beállításokat használják, a megadott címet és menüpontokat megtartva.

    @Test
    void customConstructorKeepsDefaultSettings() {
        MainMenu menu = new MainMenu("Főmenü", List.of("Játék", "Kilépés"));

        assertEquals("Főmenü", menu.title());
        assertEquals(List.of("Játék", "Kilépés"), menu.options());
        assertEquals(new GameSettings(), menu.settings());
    }

    // Teszteli, hogy a canonical konstruktor null settings esetén
    // IllegalArgumentException-t dob.

    @Test
    void rejectsNullSettings() {
        assertThrows(IllegalArgumentException.class,
                () -> new MainMenu("Main Menu", List.of(), null));
    }

    // Teszteli, hogy a null options lista esetén NullPointerException-t dob
    // (a List.copyOf null-ra NPE-t jelöl).

    @Test
    void rejectsNullOptions() {
        assertThrows(NullPointerException.class,
                () -> new MainMenu("Main Menu", null, new GameSettings()));
    }

    // Teszteli, hogy az openPlayMenu a menü aktuális beállított nehézségével
    // nyitja a pályaválasztót.

    @Test
    void opensPlayMenuWithSelectedDifficulty() throws IOException {
        var levels = LevelLoader.loadLevels();
        MainMenu menu = new MainMenu()
                .withSettings(new MainMenu().openSettingsMenu(levels)
                        .selectDifficulty(Difficulty.HARD));

        PlayMenu playMenu = menu.openPlayMenu(levels);

        assertEquals(Difficulty.HARD, playMenu.selectedDifficulty());
        assertEquals("Szűk átjáró", playMenu.levelNames().getFirst());
    }

    // Teszteli, hogy az openSettingsMenu a menü aktuális beállításaival
    // nyitja a beállítások menüjét.

    @Test
    void opensSettingsMenuWithCurrentSettings() throws IOException {
        var levels = LevelLoader.loadLevels();
        GameSettings custom = new GameSettings(Difficulty.MEDIUM, GameMode.TWO_PLAYER);
        MainMenu menu = new MainMenu("Főmenü",
                List.of("Játék", "Mentés betöltése", "Beállítások", "Ranglista", "Kilépés"), custom);

        SettingsMenu settingsMenu = menu.openSettingsMenu(levels);

        assertEquals(custom, settingsMenu.settings());
        assertEquals(Difficulty.MEDIUM, settingsMenu.selectedDifficulty());
        assertEquals(GameMode.TWO_PLAYER, settingsMenu.settings().gameMode());
    }

    // Teszteli, hogy a withSettings új MainMenu példányt ad vissza a frissített
    // beállításokkal, miközben a cím és a menüpontok változatlanok maradnak,
    // és az eredeti menü érintetlen.

    @Test
    void withSettingsReturnsNewMenuKeepingTitleAndOptions() throws IOException {
        var levels = LevelLoader.loadLevels();
        MainMenu menu = new MainMenu();
        SettingsMenu updated = menu.openSettingsMenu(levels)
                .selectDifficulty(Difficulty.HARD)
                .toggleGameMode();

        MainMenu updatedMenu = menu.withSettings(updated);

        assertEquals(menu.title(), updatedMenu.title());
        assertEquals(menu.options(), updatedMenu.options());
        assertEquals(updated.settings(), updatedMenu.settings());
        assertEquals(Difficulty.HARD, updatedMenu.settings().difficulty());
        assertEquals(GameMode.TWO_PLAYER, updatedMenu.settings().gameMode());

        // Az eredeti menü beállításai változatlanok.
        assertEquals(new GameSettings(), menu.settings());
    }
}
