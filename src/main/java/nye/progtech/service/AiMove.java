package nye.progtech.service;

import nye.progtech.model.map.MoveResult;

import java.util.Objects;

// Az AI (RandomAiPlayer) egy lépésének eredménye: a kiválasztott
// jogszerű lépés és a GameSession által visszaadott MoveResult.
// A GameTurnManager adja vissza a completeHumanTurn-ban, a LevelRunner
// ebből íratja ki a lépés részleteit.
public record AiMove(GameSession.LegalMove move, MoveResult result) {
    public AiMove {
        Objects.requireNonNull(move, "move");
        Objects.requireNonNull(result, "result");
    }
}
