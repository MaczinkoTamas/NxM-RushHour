package nye.progtech.model.mainmenu.settings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

//GameSettings osztály egységtesztjei.

class GameSettingsTest {

    //Teszteli, hogy a parameterless konstruktor EASY + SINGLE_PLAYER beállítást ad, és a with
    //metódusok új példányt adnak vissza, az eredetit változatlanul hagyva.

    @Test
    void defaultsToEasySinglePlayerAndAllowsImmutableChanges() {
        GameSettings defaults = new GameSettings();

        assertEquals(new GameSettings(Difficulty.EASY, GameMode.SINGLE_PLAYER),
                defaults);
        assertTrue(defaults.botEnabled());

        // withDifficulty: új példány, játékmód változatlan.
        GameSettings hard = defaults.withDifficulty(Difficulty.HARD);
        assertEquals(new GameSettings(Difficulty.HARD, GameMode.SINGLE_PLAYER),
                hard);

        // TWO_PLAYER módban nincs bot.
        GameSettings twoPlayer = new GameSettings(Difficulty.MEDIUM, GameMode.TWO_PLAYER);
        assertFalse(twoPlayer.botEnabled());
        // withGameMode: új példány, nehézség változatlan.
        GameSettings changedMode = defaults.withGameMode(GameMode.TWO_PLAYER);
        assertEquals(new GameSettings(Difficulty.EASY, GameMode.TWO_PLAYER),
                changedMode);
    }

    //Teszteli, hogy a canonical konstruktor mindkét mező esetén NullPointerException-t dob null paraméterre.

    @Test
    void rejectsNullSettings() {
        assertThrows(NullPointerException.class,
                () -> new GameSettings(null, GameMode.SINGLE_PLAYER));
        assertThrows(NullPointerException.class,
                () -> new GameSettings(Difficulty.EASY, null));
    }
}
