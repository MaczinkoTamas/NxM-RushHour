package nye.progtech.service;

import nye.progtech.model.mainmenu.settings.Difficulty;
import nye.progtech.model.mainmenu.settings.GameMode;
import nye.progtech.model.mainmenu.settings.GameSettings;
import nye.progtech.service.GameSession;
import nye.progtech.persistence.LevelLoader;
import nye.progtech.service.RandomAiPlayer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

//A GameTurnManager osztály egységtesztjei.

 // A GameTurnManager a játékosok körének sorrendjét és az automatikus
 // ellenfél lépését kezeli: SINGLE_PLAYER módban a RandomAiPlayer lép
 // az ember után, TWO_PLAYER módban két emberi játékos váltakozik.

class GameTurnManagerTest {

    // SINGLE_PLAYER módban az emberi lépés után a bot automatikusan lép,
    // és az eredménye (AiMove) visszaadható.

    @Test
    void singlePlayerModeRunsTheAiAfterASuccessfulHumanMove() throws IOException {
        GameSession session = new GameSession(LevelLoader.loadLevel(1));
        GameTurnManager turns = new GameTurnManager(
                new GameSettings(Difficulty.EASY, GameMode.SINGLE_PLAYER),
                new RandomAiPlayer(new Random(1)));
        assertTrue(session.move("GG", "D4").successful());

        var aiMove = turns.completeHumanTurn(session, true);

        assertTrue(aiMove.isPresent());
        assertTrue(aiMove.orElseThrow().result().successful());
        assertEquals(2, session.steps());
    }

    // TWO_PLAYER módban a két emberi játékos felváltva következik; a
    // sikertelen lépés nem mozdítja a kört.

    @Test
    void twoHumanModeAlternatesOnlyAfterASuccessfulMove() throws IOException {
        GameSession session = new GameSession(LevelLoader.loadLevel(1));
        GameTurnManager turns = new GameTurnManager(
                new GameSettings(Difficulty.EASY, GameMode.TWO_PLAYER),
                new RandomAiPlayer(new Random(1)));

        assertEquals("Játékos 1", turns.currentPlayerLabel());
        assertFalse(turns.completeHumanTurn(session, false).isPresent());
        assertEquals("Játékos 1", turns.currentPlayerLabel());
        assertTrue(session.move("GG", "D4").successful());
        assertFalse(turns.completeHumanTurn(session, true).isPresent());
        assertEquals("Játékos 2", turns.currentPlayerLabel());
    }

    // A TWO_PLAYER módban a kör 1 -> 2 -> 1 irányban váltakozik.

    @Test
    void twoHumanModeAlternatesBackAndForth() throws IOException {
        GameSession session = new GameSession(LevelLoader.loadLevel(1));
        GameTurnManager turns = new GameTurnManager(
                new GameSettings(Difficulty.EASY, GameMode.TWO_PLAYER),
                new RandomAiPlayer(new Random(1)));

        session.move("GG", "D4");
        turns.completeHumanTurn(session, true);
        assertEquals("Játékos 2", turns.currentPlayerLabel());

        session.move("YY", "E3");
        turns.completeHumanTurn(session, true);
        assertEquals("Játékos 1", turns.currentPlayerLabel());
    }

    // SINGLE_PLAYER módban a currentPlayerLabel mindig „Játékos" —
    // a bot a gép, nem számozott játékos.

    @Test
    void singlePlayerModeShowsGenericPlayerLabel() throws IOException {
        GameSession session = new GameSession(LevelLoader.loadLevel(1));
        GameTurnManager turns = new GameTurnManager(
                new GameSettings(Difficulty.EASY, GameMode.SINGLE_PLAYER),
                new RandomAiPlayer(new Random(1)));

        assertEquals("Játékos", turns.currentPlayerLabel());
        session.move("GG", "D4");
        turns.completeHumanTurn(session, true);
        assertEquals("Játékos", turns.currentPlayerLabel());
    }

    // A győzelmes vagy lezárt pályán a completeHumanTurn nem indít
    // újabb lépést (sem emberi, sem AI).

    @Test
    void doesNotContinueTurnOnWonOrClosedSession() throws IOException {
        GameSession session = new GameSession(LevelLoader.loadLevel(1));
        GameTurnManager single = new GameTurnManager(
                new GameSettings(Difficulty.EASY, GameMode.SINGLE_PLAYER),
                new RandomAiPlayer(new Random(1)));
        GameTurnManager two = new GameTurnManager(
                new GameSettings(Difficulty.EASY, GameMode.TWO_PLAYER),
                new RandomAiPlayer(new Random(1)));

        session.leaveLevel();
        assertFalse(single.completeHumanTurn(session, true).isPresent());
        assertFalse(two.completeHumanTurn(session, true).isPresent());
    }

    // A konstruktor mindkét függőséget megköveteli.

    @Test
    void rejectsNullDependencies() {
        assertThrows(NullPointerException.class,
                () -> new GameTurnManager(null, new RandomAiPlayer(new Random(1))));
        assertThrows(NullPointerException.class,
                () -> new GameTurnManager(new GameSettings(), null));
    }
}
