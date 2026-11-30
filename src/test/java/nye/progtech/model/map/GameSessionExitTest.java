package nye.progtech.model.map;

import nye.progtech.service.GameSession;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameSessionExitTest {
    // Az emberi cél kijutása azonnal emberi győzelmet jelent.
    @Test
    void humanWinsWhenItsTargetReachesItsExit() {
        GameSession session = new GameSession(LevelTestFixtures.openLevel());

        assertTrue(session.moveSteps("RR", Direction.RIGHT, 5).successful());
        assertTrue(session.targetReached(TargetOwner.HUMAN));
        assertTrue(session.isWon());
        assertEquals(TargetOwner.HUMAN, session.winner());
        assertFalse(session.moveSteps("RR", Direction.RIGHT, 1).successful());
        assertFalse(session.moveSteps("BB", Direction.LEFT, 4).successful());
    }

    // Az AI saját céljának kijuttatása AI-győzelmet eredményez.
    @Test
    void aiWinsWhenItsTargetReachesItsOwnExit() {
        GameSession session = new GameSession(LevelTestFixtures.openLevel());

        // Given: the AI target is one cell away from its own left exit.
        assertTrue(session.moveSteps("BB", Direction.LEFT, 4).successful());
        assertFalse(session.targetReached(TargetOwner.AI));
        assertFalse(session.isWon());

        // When: the AI target slides through the exit.
        assertTrue(session.moveSteps("BB", Direction.LEFT, 1).successful());

        // Then: the AI wins, and the human cannot continue.
        assertTrue(session.targetReached(TargetOwner.AI));
        assertTrue(session.isWon());
        assertEquals(TargetOwner.AI, session.winner());
        assertFalse(session.moveSteps("RR", Direction.RIGHT, 5).successful());
    }

    // A pálya elhagyása lezárja a munkamenetet, és elutasítja a további lépéseket.
    @Test
    void leavingLevelClosesSession() {
        GameSession session = new GameSession(LevelTestFixtures.openLevel());

        session.leaveLevel();

        assertFalse(session.isActive());
        assertFalse(session.moveSteps("RR", Direction.RIGHT, 1).successful());
    }

    // A bal oldali emberi kijárat mellett az AI a szemközti, jobb oldali kijáratot használja.
    @Test
    void assignsOppositeExitsWhenHumanExitIsOnTheLeft() {
        Level fixture = LevelTestFixtures.openLevel();
        List<Vehicle> vehicles = new ArrayList<>(fixture.vehicles());
        vehicles.set(0, new Vehicle("RR", 2, 2, 2, Orientation.HORIZONTAL, true));
        // A kijárat az A4 koordinátán van; a jármű innen két mező balra jut ki.
        Level leftExitLevel = new Level(fixture.id(), fixture.name(), fixture.rowCount(), fixture.columnCount(),
                ExitSide.LEFT, GridCoordinate.parse("A4"), fixture.difficulty(),
                vehicles, fixture.obstacles());
        GameSession session = new GameSession(leftExitLevel);

        // Given: the human target is aligned with its left exit.
        assertTrue(session.moveSteps("RR", Direction.LEFT, 2).successful());
        assertFalse(session.targetReached(TargetOwner.HUMAN));

        // When: the exit coordinate is selected, it slides through column A.
        assertTrue(session.move("RR", "A4").successful());

        // Then: the human wins.
        assertTrue(session.targetReached(TargetOwner.HUMAN));
        assertTrue(session.isWon());
        assertEquals(TargetOwner.HUMAN, session.winner());
    }

    @Test
    void targetCannotWinThroughTheWrongExit() {
        GameSession session = new GameSession(LevelTestFixtures.openLevel());

        // Given: the human exit is on the right, and RR is at the left board edge.
        // When: RR tries to leave through the left edge.
        assertFalse(session.moveSteps("RR", Direction.LEFT, 1).successful());

        // Then: the move is rejected and the game remains unfinished.
        assertFalse(session.targetReached(TargetOwner.HUMAN));
        assertFalse(session.isWon());
    }
}
