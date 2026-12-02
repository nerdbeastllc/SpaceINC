package spaceinc.ui.hud;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ThreatLineTest {
    @Test
    void aNewGameInSolIsCalm() {
        GameState s = TestGames.sol();

        assertEquals("TIER 1 SECURE // SECTOR CALM (40 MIN)", ThreatLine.text(s));
    }

    @Test
    void theCalmCountsDown() {
        GameState s = TestGames.sol();
        s.playClock.restore(30.5 * 60.0);

        assertEquals("TIER 1 SECURE // SECTOR CALM (10 MIN)", ThreatLine.text(s));
    }

    @Test
    void afterTheCalmScavengersAreAbout() {
        GameState s = TestGames.sol();
        s.playClock.restore(45.0 * 60.0);
        assertEquals("TIER 1 SECURE // SCAVENGERS SIGHTED", ThreatLine.text(s));

        s.combat.threat.firstContactDone = true;
        assertEquals("TIER 1 SECURE // SCAVENGERS ACTIVE", ThreatLine.text(s));
    }

    @Test
    void hostilesHereAreCounted() {
        GameState s = TestGames.in("RIGEL");
        HostileBrainTest.hostile(s, 4, Hostile.Mode.RAID, new Vector3f());
        HostileBrainTest.hostile(s, 4, Hostile.Mode.RAID, new Vector3f(10f, 0f, 0f));

        assertEquals("TIER 4 DANGEROUS // 2 HOSTILES IN SYSTEM", ThreatLine.text(s));
    }
}
