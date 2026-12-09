package spaceinc.combat.threat;

import spaceinc.game.Difficulty;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LikelyWindowTest {
    private static GameState afterFirstContact(String systemId, double minutesToNextEvent) {
        GameState s = TestGames.in(systemId);
        s.settings.setDifficulty(Difficulty.STANDARD);
        s.combat.threat.firstContactDone = true;
        s.combat.threat.nextEncounterAt = s.playClock.seconds() + minutesToNextEvent * 60.0;
        return s;
    }

    @Test
    void theWindowIsHalfTheSystemsShortestWait() {
        assertEquals(600.0, SystemAlert.likelySeconds(afterFirstContact("SOL", 30.0)), 1e-6);
        assertEquals(90.0, SystemAlert.likelySeconds(afterFirstContact("CENTAURI", 30.0)), 1e-6);
    }

    @Test
    void theRestOfTheCoreIsCalmUntilTheNextEventIsCloseAtHand() {
        assertEquals(SystemAlert.CALM, SystemAlert.of(afterFirstContact("CENTAURI", 3.0)));
        assertEquals(SystemAlert.LIKELY, SystemAlert.of(afterFirstContact("CENTAURI", 1.0)));
    }

    @Test
    void solKeepsItsTenMinuteWindow() {
        assertEquals(SystemAlert.LIKELY, SystemAlert.of(afterFirstContact("SOL", 9.0)));
        assertEquals(SystemAlert.CALM, SystemAlert.of(afterFirstContact("SOL", 11.0)));
    }
}
