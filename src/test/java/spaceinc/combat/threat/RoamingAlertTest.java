package spaceinc.combat.threat;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.game.Difficulty;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A roaming patrol about the system makes hostile activity likely; one that closes in is an attack. */
class RoamingAlertTest {
    private final GameState s = standard();

    private static GameState standard() {
        GameState s = TestGames.sol();
        s.settings.setDifficulty(Difficulty.STANDARD);
        s.combat.threat.firstContactDone = true;
        s.combat.threat.nextEncounterAt = s.playClock.seconds() + 30.0 * 60.0;
        return s;
    }

    private Hostile roaming(Hostile.Doing doing) {
        Hostile h = HostileBrainTest.hostile(s, 3, Hostile.Mode.ROAM, new Vector3f(200f, 0f, 0f));
        h.doing = doing;
        return h;
    }

    @Test
    void aPatrolRoamingAboutIsLikely() {
        roaming(Hostile.Doing.PATROL);

        assertEquals(SystemAlert.LIKELY, SystemAlert.of(s));
    }

    @Test
    void aPatrolClosingInIsAnAttack() {
        roaming(Hostile.Doing.CHASE);

        assertEquals(SystemAlert.UNDER_ATTACK, SystemAlert.of(s));
    }

    @Test
    void aPatrolAttackingIsAnAttack() {
        roaming(Hostile.Doing.ATTACK);

        assertEquals(SystemAlert.UNDER_ATTACK, SystemAlert.of(s));
    }
}
