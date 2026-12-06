package nye.progtech.model.mainmenu.settings;

import java.util.Objects;

// A játék beállításait tároló immutable értékobjektum.

public record GameSettings(Difficulty difficulty, GameMode gameMode) {

    //Validálja, hogy egyik mező sem null.
    public GameSettings {
        Objects.requireNonNull(difficulty, "difficulty");
        Objects.requireNonNull(gameMode, "gameMode");
    }

    //Létrehoz egy beállítást a megadott nehézséggel, SINGLE_PLAYER játékmóddal.

    public GameSettings(Difficulty difficulty) {
        this(difficulty, GameMode.SINGLE_PLAYER);
    }

    //Létrehoz egy beállítást az alapértelmezett értékekkel: EASY nehézség és SINGLE_PLAYER játékmód.
    public GameSettings() {
        this(Difficulty.EASY, GameMode.SINGLE_PLAYER);
    }

    //Megadja, hogy az aktuális játékmód tartalmaz-e AI botot.

    public boolean botEnabled() {
        return gameMode.includesBot();
    }

    //Új beállítást ad vissza a megadott nehézséggel, a játégmódot változatlanul hagyva.

    public GameSettings withDifficulty(Difficulty updatedDifficulty) {
        return new GameSettings(updatedDifficulty, gameMode);
    }

    // Új beállítást ad vissza a megadott játémmóddal, a nehézséget változatlanul hagyva.

    public GameSettings withGameMode(GameMode updatedGameMode) {
        return new GameSettings(difficulty, updatedGameMode);
    }
}
