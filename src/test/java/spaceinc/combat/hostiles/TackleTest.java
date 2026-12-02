package spaceinc.combat.hostiles;

import spaceinc.game.GameState;
import spaceinc.ship.JumpController;
import spaceinc.ship.WarpDrive;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.hud.ThreatBanner;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TackleTest {
    private final GameState s = TestGames.sol();

    private Hostile interceptor(float km) {
        return FrontierTestShips.ship(s, "INTERCEPTOR", 4, FrontierTestShips.fromShip(s, km));
    }

    @Test
    void aTacklerCloseByScramblesTheDrives() {
        Hostile h = interceptor(20f);

        assertEquals(h, Tackle.scrambler(s));
        assertEquals("DRIVES SCRAMBLED BY " + h.name(), Tackle.refusal(s));
        assertEquals(Tackle.refusal(s), ThreatBanner.text(s));
    }

    @Test
    void aFarOrFleeingTacklerDoesNot() {
        interceptor(60f);
        Hostile fleeing = interceptor(10f);
        fleeing.doing = Hostile.Doing.FLEE;

        assertNull(Tackle.scrambler(s));
    }

    @Test
    void otherHullsDoNotScramble() {
        FrontierTestShips.ship(s, "RAIDER", 4, FrontierTestShips.fromShip(s, 5f));

        assertNull(Tackle.refusal(s));
    }

    @Test
    void aScrambledShipDropsOutOfWarp() {
        s.ship.setWarping(true);
        interceptor(20f);

        Tackle.update(s);

        assertFalse(s.ship.isWarping());
        assertTrue(s.statusMsg.startsWith("DRIVES SCRAMBLED"), s.statusMsg);
    }

    @Test
    void aScrambledShipCannotWarp() {
        interceptor(20f);

        WarpDrive.toggle(s);

        assertFalse(s.ship.isWarping());
        assertTrue(s.statusMsg.startsWith("DRIVES SCRAMBLED"), s.statusMsg);
    }

    @Test
    void aScrambledShipCannotJump() {
        interceptor(20f);

        String refusal = JumpController.driveRefusal(s, s.galaxyMap.findById("VEGA"));

        assertTrue(refusal.startsWith("DRIVES SCRAMBLED"), refusal);
    }
}
