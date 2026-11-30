package nye.progtech.ui;

import nye.progtech.model.mainmenu.settings.Difficulty;
import nye.progtech.model.map.Level;

import java.util.List;
import java.util.Objects;

public record PlayMenu(
        List<Level> levels,
        Difficulty selectedDifficulty
) {
    public PlayMenu {
        levels = List.copyOf(levels);
        Objects.requireNonNull(selectedDifficulty, "selectedDifficulty");

        // A kiválasztott nehézséghez legalább egy pályának kell tartoznia.
        if (levelsFor(levels, selectedDifficulty).isEmpty()) {
            throw new IllegalArgumentException(
                    "The play menu must contain levels for " + selectedDifficulty.displayName());
        }
    }

    public List<Difficulty> difficulties() {
        return List.of(Difficulty.values());
    }

    public List<String> difficultyNames() {
        return difficulties().stream().map(Difficulty::displayName).toList();
    }

    public List<Level> difficultyLevels() {
        return levelsFor(levels, selectedDifficulty);
    }

    public List<String> levelNames() {
        return difficultyLevels().stream().map(Level::name).toList();
    }

    public PlayMenu selectDifficulty(Difficulty difficulty) {
        return new PlayMenu(levels, difficulty);
    }

    private static List<Level> levelsFor(List<Level> levels, Difficulty difficulty) {
        return levels.stream()
                .filter(level -> level.difficulty() == difficulty)
                .toList();
    }
}
