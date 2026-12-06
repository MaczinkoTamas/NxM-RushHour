package nye.progtech.ui;

import nye.progtech.model.mainmenu.settings.GameSettings;
import nye.progtech.model.map.Level;

import java.util.List;

// A főmenü állapotát tároló immutable rekord: a címet, a menüpontokat
// és a játék beállításait (nehézség + játékmód). A ConsoleGame ebből
// építi a pályaválasztót és a beállítások menüjét; a beállítások
// menüjében végrehajtott változtatások a withSettings úton keresztül
// itt is frissülnek.

public record MainMenu(
        // A menü címe (alapértelmezetten "Főmenü").
        String title,
        // A menüpontok listája (Játék, Mentés betöltése, Beállítások, Ranglista, Kilépés).
        List<String> options,
        // A játék beállításai; a GameTurnManager és a GameCommandHandler
        // ebből veszi a nehézséget és a játékmódot.
        GameSettings settings
) {
    // Alapértelmezett főmenü: a szokásos cím, menüpontok és beállítások.
    public MainMenu() {
        this("Főmenü", List.of("Játék", "Mentés betöltése", "Beállítások",
                "Ranglista", "Kilépés"), new GameSettings());
    }

    // Egyedi cím és menüpontok, de az alapértelmezett beállításokkal.
    public MainMenu(String title, List<String> options) {
        this(title, options, new GameSettings());
    }

    // A kanonikus konstruktor: a lista másolatot készít, a settings
    // null esetén IllegalArgumentException-t dob.
    public MainMenu {
        options = List.copyOf(options);
        if (settings == null) {
            throw new IllegalArgumentException("Settings must not be null");
        }
    }

    // A pályaválasztót nyitja a beállított nehézséggel.
    public PlayMenu openPlayMenu(List<Level> levels) {
        return new PlayMenu(levels, settings.difficulty());
    }

    // A beállítások menüjét nyitja a jelenlegi beállításokkal.
    public SettingsMenu openSettingsMenu(List<Level> levels) {
        return new SettingsMenu(settings, levels);
    }

    // Új MainMenu-t ad vissza a frissített beállításokkal; a cím és a
    // menüpontok változatlanok maradnak. Az eredeti példány érintetlen.
    public MainMenu withSettings(SettingsMenu updatedSettingsMenu) {
        return new MainMenu(title, options, updatedSettingsMenu.settings());
    }
}
