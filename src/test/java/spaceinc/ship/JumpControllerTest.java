package spaceinc.ship;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestUi;
import spaceinc.world.GalaxyMap;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_J;

class JumpControllerTest {
    private static final ShipTanks.Tank XENON = ShipTanks.Tank.XENON;

    private GameState game;

    @BeforeEach
    void sol() {
        game = TestGames.sol();
        TestGames.takeAll(game.ship.inventory, "EL_XE");
    }

    private GalaxyMap.SystemNode system(String id) {
        return game.galaxyMap.findById(id);
    }

    /** Selects the first gate of the system and puts the ship this far from its surface. */
    private StarSystem.JumpGate selectGate(float gap) {
        StarSystem.JumpGate gate = game.starSystem.jumpGates.get(0);
        game.selectedTarget = game.starSystem.pickCelestial(
            new Vector3f(gate.position).add(0f, 60f, 0f), new Vector3f(0f, -1f, 0f));
        game.ship.position.set(gate.position).add(0f, gate.radius + gap, 0f);
        return gate;
    }

    @Test
    void theGapToAGateIsMeasuredFromItsSurface() {
        selectGate(75f);

        assertEquals(75f, JumpController.gateGap(game), 0.01f);
    }

    @ParameterizedTest
    @CsvSource({"0, true", "29.9, true", "30.1, false", "500, false"})
    void aGateIsInReachWithinTheConfiguredRange(float gap, boolean inReach) {
        selectGate(gap);

        assertEquals(inReach, JumpController.isAtSelectedGate(game));
    }

    @Test
    void aGateTooFarAwayIsNotUsed() {
        selectGate(200f);

        JumpController.useSelectedGate(game);

        assertEquals("SOL", game.currentSystemId);
        assertTrue(game.statusMsg.startsWith("TOO FAR FROM THE GATE: 200 KM"), game.statusMsg);
    }

    @Test
    void aGateInReachTakesTheShipAndCostsNoXenon() {
        StarSystem.JumpGate gate = selectGate(10f);

        JumpController.useSelectedGate(game);

        assertEquals(gate.targetSystemId, game.currentSystemId);
        assertTrue(game.ship.tanks.isFull(XENON));
        assertNull(game.selectedTarget);
    }

    @Test
    void theJKeyUsesTheSelectedGate() {
        StarSystem.JumpGate gate = selectGate(10f);

        new TestUi(game).key(GLFW_KEY_J);

        assertEquals(gate.targetSystemId, game.currentSystemId);
    }

    @Test
    void theDriveCannotJumpToWhereTheShipAlreadyIs() {
        assertEquals("ALREADY IN THE VEGA SYSTEM",
            JumpController.driveRefusal(TestGames.in("VEGA"), system("VEGA")));
    }

    @Test
    void theRefusalNamesTheHomeSystemOnce() {
        assertEquals("ALREADY IN THE SOL SYSTEM", JumpController.driveRefusal(game, system("SOL")));
    }

    @Test
    void theDriveNeedsAFullTank() {
        game.ship.tanks.setLevel(XENON, 0.99);

        assertEquals("THE JUMP DRIVE NEEDS A FULL XENON TANK",
            JumpController.driveRefusal(game, system("SIRIUS")));
        assertFalse(JumpController.useDrive(game, system("SIRIUS")));
        assertEquals("SOL", game.currentSystemId);
        assertEquals("THE JUMP DRIVE NEEDS A FULL XENON TANK", game.statusMsg);
        assertEquals(0.99, game.ship.tanks.level(XENON));
    }

    @Test
    void aFullTankAllowsAJumpElsewhere() {
        assertNull(JumpController.driveRefusal(game, system("SIRIUS")));
    }

    @Test
    void theDriveEmptiesTheTank() {
        assertTrue(JumpController.useDrive(game, system("SIRIUS")));

        assertEquals("SIRIUS", game.currentSystemId);
        assertTrue(game.ship.tanks.isEmpty(XENON));
        assertEquals("JUMPED TO SIRIUS SYSTEM", game.statusMsg);
    }

    @Test
    void aOneWayJumpMustBeAskedForTwice() {
        assertFalse(JumpController.useDrive(game, system("VEGA")));
        assertEquals("VEGA", game.unconfirmedJumpId);
        assertEquals("VEGA - NO SPARE XENON TO GET BACK - JUMP? CLICK OR PRESS AGAIN", game.statusMsg);
        assertTrue(game.ship.tanks.isFull(XENON));

        assertTrue(JumpController.useDrive(game, system("VEGA")));

        assertEquals("VEGA", game.currentSystemId);
        assertNull(game.unconfirmedJumpId);
    }

    @Test
    void askingForAnotherOneWayJumpStartsTheQuestionAgain() {
        JumpController.useDrive(game, system("VEGA"));

        assertFalse(JumpController.useDrive(game, system("RIGEL")));

        assertEquals("RIGEL", game.unconfirmedJumpId);
        assertEquals("SOL", game.currentSystemId);
    }

    @Test
    void spareXenonMakesAFrontierJumpSafeEnoughNotToAsk() {
        TestGames.give(game.ship.inventory, "EL_XE", 1);

        assertTrue(JumpController.useDrive(game, system("VEGA")));

        assertEquals("VEGA", game.currentSystemId);
    }

    @Test
    void theCoreNeedsNoConfirmationBecauseItHasGates() {
        assertTrue(JumpController.useDrive(game, system("PROCYON")));

        assertNull(game.unconfirmedJumpId);
        assertNotNull(game.starSystem.jumpGates.get(0));
    }
}
