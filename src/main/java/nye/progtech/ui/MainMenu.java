package nye.progtech.ui;

import nye.progtech.model.mainmenu.settings.GameSettings;
import nye.progtech.model.map.Level;

import java.util.List;

public record MainMenu(
        String title,
        List<String> options,
        GameSettings settings
) {
    public MainMenu() {
        this("Main Menu", List.of("Play", "Load game", "Settings", "Ranking", "Exit"),
                new GameSettings());
    }

    public MainMenu(String title, List<String> options) {
        this(title, options, new GameSettings());
    }

    public MainMenu {
        options = List.copyOf(options);
        if (settings == null) {
            throw new IllegalArgumentException("Settings must not be null");
        }
    }

    public PlayMenu openPlayMenu(List<Level> levels) {
        return new PlayMenu(levels, settings.difficulty());
    }

    public SettingsMenu openSettingsMenu(List<Level> levels) {
        return new SettingsMenu(settings, levels);
    }

    public MainMenu withSettings(SettingsMenu updatedSettingsMenu) {
        return new MainMenu(title, options, updatedSettingsMenu.settings());
    }
}
