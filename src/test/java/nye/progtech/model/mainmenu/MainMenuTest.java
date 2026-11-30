package nye.progtech.model.mainmenu;

import nye.progtech.model.mainmenu.settings.GameSettings;
import nye.progtech.ui.MainMenu;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MainMenuTest {
    @Test
    void initializesDefaultOptionsAndSettings() {
        MainMenu menu = new MainMenu();

        assertEquals(List.of("Play", "Load game", "Settings", "Ranking", "Exit"),
                menu.options());
        assertEquals(new GameSettings(), menu.settings());
    }

    @Test
    void rejectsNullSettings() {
        assertThrows(IllegalArgumentException.class,
                () -> new MainMenu("Main Menu", List.of(), null));
    }
}
