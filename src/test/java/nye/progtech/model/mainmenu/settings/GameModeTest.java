package nye.progtech.model.mainmenu.settings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// A GameMode enum egységtesztjei.

class GameModeTest {

    //Teszteli, hogy mindkét játékmód helyes magyar nevet ad vissza, és az includesBot()
    //helyesen azonosítja a botos módot.

    @Test
    void displaysModeNamesAndIdentifiesBotMode() {
        assertEquals("Egyszemélyes", GameMode.SINGLE_PLAYER.displayName());
        assertTrue(GameMode.SINGLE_PLAYER.includesBot());
        assertEquals("Kétszemélyes", GameMode.TWO_PLAYER.displayName());
        assertFalse(GameMode.TWO_PLAYER.includesBot());
    }
}
