package spaceinc.ship;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.world.GalaxyMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A drive jump into a tier 3 or worse system is asked for twice; safer systems still take one click. */
class JumpConfirmTest {
    private GameState game;

    @BeforeEach
    void inSolWithSpareXenon() {
        game = TestGames.sol();
        TestGames.give(game.ship.inventory, "EL_XE", 3);
    }

    private GalaxyMap.SystemNode system(String id) {
        return game.galaxyMap.findById(id);
    }

    @Test
    void aContestedSystemAsksFirstThenJumpsOnTheSecondAsk() {
        assertFalse(JumpController.useDrive(game, system("PROXIMA")));
        assertEquals("SOL", game.currentSystemId);
        assertEquals("PROXIMA", game.unconfirmedJumpId);
        assertTrue(game.statusMsg.contains("TIER 3 CONTESTED - JUMP? CLICK OR PRESS AGAIN"), game.statusMsg);

        assertTrue(JumpController.useDrive(game, system("PROXIMA")));
        assertEquals("PROXIMA", game.currentSystemId);
    }

    @Test
    void aLawlessSystemSaysSo() {
        JumpController.useDrive(game, system("WR104"));

        assertTrue(game.statusMsg.contains("TIER 5 LAWLESS"), game.statusMsg);
    }

    @Test
    void aLowRiskSystemStillJumpsAtOnce() {
        assertTrue(JumpController.useDrive(game, system("VEGA")));

        assertEquals("VEGA", game.currentSystemId);
    }

    @Test
    void askingAboutAnotherSystemDoesNotJumpToTheFirst() {
        JumpController.useDrive(game, system("PROXIMA"));

        assertFalse(JumpController.useDrive(game, system("RIGEL")));

        assertEquals("SOL", game.currentSystemId);
        assertEquals("RIGEL", game.unconfirmedJumpId);
    }

    @Test
    void theMapStripShowsTheQuestion() {
        JumpController.useDrive(game, system("PROXIMA"));

        assertEquals(game.statusMsg, JumpController.confirmPrompt(game, system("PROXIMA")));
    }
}
