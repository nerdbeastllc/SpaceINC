package spaceinc.ui.hud;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.combat.threat.SystemAlert;
import spaceinc.game.Difficulty;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ThreatLineTest {
    private static GameState sol() {
        GameState s = TestGames.sol();
        s.settings.setDifficulty(Difficulty.STANDARD);
        return s;
    }

    @Test
    void aNewGameInSolIsCalm() {
        assertEquals("CALM", ThreatLine.text(sol()));
    }

    @Test
    void nearTheEndOfTheCalmHostileActivityIsLikely() {
        GameState s = sol();
        s.playClock.restore(30.5 * 60.0);

        assertEquals("HOSTILE ACTIVITY LIKELY", ThreatLine.text(s));
    }

    @Test
    void raidersHereShowTheSystemUnderAttack() {
        GameState s = TestGames.in("RIGEL");
        HostileBrainTest.hostile(s, 4, Hostile.Mode.RAID, new Vector3f());

        assertEquals("SYSTEM UNDER ATTACK", ThreatLine.text(s));
    }

    @Test
    void theHeatIsNeverShown() {
        GameState s = sol();
        s.combat.heat.add(s.currentSystemId, 60.0);

        assertFalse(ThreatLine.text(s).contains("HEAT"));
    }

    @Test
    void eachStatusHasItsColor() {
        assertEquals(HudOverlay.GREEN, ThreatLine.color(SystemAlert.CALM));
        HudOverlay.Rgba yellow = ThreatLine.color(SystemAlert.LIKELY);
        HudOverlay.Rgba red = ThreatLine.color(SystemAlert.UNDER_ATTACK);
        assertEquals(1.0f, yellow.r);
        assertEquals(1.0f, red.r);
        assertFalse(red.g > 0.5f);
        assertFalse(yellow.b > 0.5f || yellow.g < 0.8f);
    }
}
