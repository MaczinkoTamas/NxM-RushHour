package nye.progtech.ui;

import nye.progtech.model.mainmenu.settings.Difficulty;
import nye.progtech.model.map.Level;

import java.util.List;
import java.util.Objects;

// A pályaválasztó menü állapotát tároló immutable rekord: az összes
// betöltött pálya listáját és az éppen kiválasztott nehézséget.
// A MainMenu.openPlayMenu() hozza létre a beállított nehézséggel;
// a ConsoleGame a selectDifficulty()-vel vált, a chooseLevel()-ban
// a difficultyLevels()-et listázza.

public record PlayMenu(
        // Az összes betöltött pálya (a LevelLoader eredménye).
        List<Level> levels,
        // Az aktuálisan kiválasztott nehézségi szint.
        Difficulty selectedDifficulty
) {
    // A lista másolatot készít, a difficulty-t null-védelemmel látja el,
    // és ellenőrzi, hogy a kiválasztott nehézséghez legalább egy pálya
    // tartozik — különben IllegalArgumentException-t dob.
    public PlayMenu {
        levels = List.copyOf(levels);
        Objects.requireNonNull(selectedDifficulty, "selectedDifficulty");

        // A kiválasztott nehézséghez legalább egy pályának kell tartoznia.
        if (levelsFor(levels, selectedDifficulty).isEmpty()) {
            throw new IllegalArgumentException(
                    "The play menu must contain levels for " + selectedDifficulty.displayName());
        }
    }

    // Az összes elérhető nehézség (EASY, MEDIUM, HARD).
    public List<Difficulty> difficulties() {
        return List.of(Difficulty.values());
    }

    // A nehézségek magyar megjelenítési nevei (Könnyű, Közepes, Nehéz).
    public List<String> difficultyNames() {
        return difficulties().stream().map(Difficulty::displayName).toList();
    }

    // A kiválasztott nehézséghez tartozó pályák szűrt listája.
    public List<Level> difficultyLevels() {
        return levelsFor(levels, selectedDifficulty);
    }

    // A kiválasztott nehézség pályáinak nevei (a pályaválasztó listázásához).
    public List<String> levelNames() {
        return difficultyLevels().stream().map(Level::name).toList();
    }

    // Új PlayMenu-t ad vissza a megadott nehézséggel; az eredeti
    // példány érintetlen marad.
    public PlayMenu selectDifficulty(Difficulty difficulty) {
        return new PlayMenu(levels, difficulty);
    }

    // A pályák közül a megadott nehézséghez tartozókat szűri ki.
    private static List<Level> levelsFor(List<Level> levels, Difficulty difficulty) {
        return levels.stream()
                .filter(level -> level.difficulty() == difficulty)
                .toList();
    }
}
