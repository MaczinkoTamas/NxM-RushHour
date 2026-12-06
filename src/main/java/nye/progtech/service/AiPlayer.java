package nye.progtech.service;

import java.util.Optional;

// Az automatikus ellenfél (AI) szerződése: egyetlen metódus, amely
// a GameSession aktuális állásából egy lépést hajt végre.
// A GameTurnManager ezen az interfészen keresztül hívja a botot,
// így a konkrét implementáció (pl. RandomAiPlayer) cserélhető.
public interface AiPlayer {
    // Egy botlépést hajt végre; üres Optional, ha a pálya lezárt
    // vagy a botnak nincs jogszerű lépése (passz).
    Optional<AiMove> playTurn(GameSession session);
}
