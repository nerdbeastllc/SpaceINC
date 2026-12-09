package spaceinc.combat.threat;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.game.Difficulty;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SystemAlertTest {
    private final GameState s = sol();

    private static GameState sol() {
        GameState s = TestGames.sol();
        s.settings.setDifficulty(Difficulty.STANDARD);
        return s;
    }

    /** After first contact, with the next event this many minutes off. */
    private void nextEventIn(double minutes) {
        s.combat.threat.firstContactDone = true;
        s.combat.threat.nextEncounterAt = s.playClock.seconds() + minutes * 60.0;
    }

    @Test
    void aNewGameIsCalm() {
        assertEquals(SystemAlert.CALM, SystemAlert.of(s));
    }

    @Test
    void theEndOfTheOpeningCalmIsLikelyWithinTenMinutes() {
        s.playClock.restore(30.5 * 60.0);

        assertEquals(SystemAlert.LIKELY, SystemAlert.of(s));
    }

    @Test
    void anEventDueWithinTenMinutesIsLikely() {
        nextEventIn(9.0);
        assertEquals(SystemAlert.LIKELY, SystemAlert.of(s));

        nextEventIn(11.0);
        assertEquals(SystemAlert.CALM, SystemAlert.of(s));
    }

    @Test
    void graceAfterATowKeepsItCalm() {
        nextEventIn(1.0);
        s.combat.threat.graceUntil.put(s.currentSystemId, s.playClock.seconds() + 30.0 * 60.0);

        assertEquals(SystemAlert.CALM, SystemAlert.of(s));
    }

    @Test
    void anAnnouncedRaidIsLikely() {
        nextEventIn(30.0);
        s.combat.threat.pending.put(s.currentSystemId, new PendingRaid(20.0, 100.0, 0.0));

        assertEquals(SystemAlert.LIKELY, SystemAlert.of(s));
    }

    @Test
    void hostilesSightedButNotFightingAreLikely() {
        nextEventIn(30.0);
        HostileBrainTest.hostile(s, 1, Hostile.Mode.SIGHTING, new Vector3f());

        assertEquals(SystemAlert.LIKELY, SystemAlert.of(s));
    }

    @Test
    void raidersHereMeanTheSystemIsUnderAttack() {
        HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, new Vector3f());

        assertEquals(SystemAlert.UNDER_ATTACK, SystemAlert.of(s));
    }

    @Test
    void thePeacefulSettingIsAlwaysCalm() {
        s.settings.setDifficulty(Difficulty.PEACEFUL);
        nextEventIn(1.0);

        assertEquals(SystemAlert.CALM, SystemAlert.of(s));
    }
}
