package nye.progtech.model.highscore;

import nye.progtech.model.mainmenu.settings.Difficulty;

import java.util.Objects;

//Egy játékos által elért high score rekordot tároló immutable értékobjektum.

public record HighScore(Difficulty difficulty, String playerName, int score) {

    //A rekord validálja a mezőket.

    public HighScore {
        Objects.requireNonNull(difficulty, "difficulty");
        if (playerName == null || playerName.isBlank()) {
            throw new IllegalArgumentException("A játékos neve nem lehet üres.");
        }
        if (score < 0) {
            throw new IllegalArgumentException("A pontszám nem lehet negatív.");
        }
    }
}
