package spaceinc.ship;

import spaceinc.config.ItemCatalog;
import spaceinc.config.SurvivalRules;
import spaceinc.game.GameState;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.TankGauges;
import spaceinc.world.GalaxyMap;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_X;

/** The warp drive: the toggle, the speed, the xenon it burns and what ends it. */
class WarpDriveTest {
    private static final ShipTanks.Tank XENON = ShipTanks.Tank.XENON;
    private static final SurvivalRules.Warp WARP = ItemCatalog.get().survival.warp();
    private static final Vector3f AHEAD = new Vector3f(0f, 0f, 1f);

    private GameState game;

    @BeforeEach
    void sol() {
        TestSandbox.empty();
        game = TestGames.sol();
        ScreenScenes.emptied(game.ship.inventory);
    }

    private void giveXenon(int units) {
        TestGames.give(game.ship.inventory, "EL_XE", units);
    }

    private void fly(float seconds, boolean boost) {
        for (float t = 0f; t < seconds; t += 0.05f) game.ship.update(0.05f, AHEAD, boost);
    }

    @Test
    void theWarpSettingsComeFromConfig() {
        assertAll(
            () -> assertEquals(500f, WARP.speed()),
            () -> assertEquals(400f, WARP.acceleration()),
            () -> assertEquals(3.0, WARP.xenonTankSeconds()));
    }

    @Test
    void warpStartsOffAndTheKeyTogglesIt() {
        TestUi ui = new TestUi(game);
        assertFalse(game.ship.isWarping());

        ui.key(GLFW_KEY_X);
        assertTrue(game.ship.isWarping());
        assertEquals("WARP DRIVE ENABLED", game.statusMsg);

        ui.key(GLFW_KEY_X);
        assertFalse(game.ship.isWarping());
        assertEquals("WARP DRIVE DISABLED", game.statusMsg);
    }

    @Test
    void theButtonTogglesItAndOnlyThatSquareDoes() {
        TestUi ui = new TestUi(game);
        WindowRect button = TankGauges.warpButton(game);

        ui.click(button.x() + button.width() * 0.5f, button.y() + button.height() * 0.5f);
        assertTrue(game.ship.isWarping());
        ui.click(button.x() + button.width() + 40f, button.y() + 10f);

        assertTrue(game.ship.isWarping());
    }

    @Test
    void theButtonIsBesideTheGaugesAndSquare() {
        WindowRect button = TankGauges.warpButton(game);

        assertAll(
            () -> assertEquals(button.width(), button.height()),
            () -> assertTrue(button.x() > 18f + 410f),
            () -> assertFalse(WarpDrive.click(game, 5f, 5f)));
    }

    @Test
    void withNoXenonThereIsNoWarp() {
        game.ship.tanks.setLevel(XENON, 0.0);

        WarpDrive.toggle(game);

        assertFalse(game.ship.isWarping());
        assertEquals("NO XENON FOR THE WARP DRIVE", game.statusMsg);
    }

    @Test
    void anEmptyTankIsFilledFromASpareUnit() {
        game.ship.tanks.setLevel(XENON, 0.0);
        giveXenon(1);

        WarpDrive.toggle(game);
        SurvivalController.update(game, 0.05f);

        assertAll(
            () -> assertTrue(game.ship.isWarping()),
            () -> assertTrue(game.ship.tanks.isFull(XENON)),
            () -> assertEquals(0, ShipTanks.spareUnits(XENON, game.ship.inventory)));
    }

    @Test
    void theShipGoesFarFasterUnderWarpThanWithTheAfterburner() {
        fly(10f, true);
        float afterburner = game.ship.velocity.length();
        game.ship.velocity.set(0f, 0f, 0f);
        game.ship.setWarping(true);

        fly(10f, false);

        assertAll(
            () -> assertTrue(afterburner < 60f, "afterburner " + afterburner),
            () -> assertEquals(WARP.speed(), game.ship.velocity.length(), 0.5f));
    }

    @Test
    void warpOverridesShiftSoTheAfterburnerStaysAsItWas() {
        game.ship.setWarping(true);

        assertEquals(WARP.speed(), game.ship.maxSpeed(true));
        game.ship.setWarping(false);
        assertEquals(44f, game.ship.maxSpeed(true));
    }

    @Test
    void endingWarpBringsTheShipDownQuicklyButNotAtOnce() {
        game.ship.setWarping(true);
        fly(5f, false);
        game.ship.setWarping(false);

        game.ship.update(0.05f, AHEAD, false);
        float after = game.ship.velocity.length();

        assertAll(
            () -> assertTrue(after < WARP.speed(), "slowing: " + after),
            () -> assertTrue(after > game.ship.maxSpeed(false), "not at once: " + after));

        fly(3f, false);
        assertEquals(game.ship.maxSpeed(false), game.ship.velocity.length(), 0.01f);
    }

    @Test
    void crossingTheSystemTakesAboutSixUnits() {
        giveXenon(20);
        game.ship.setWarping(true);
        game.ship.velocity.set(0f, 0f, WARP.speed());
        int before = ShipTanks.spareUnits(XENON, game.ship.inventory);

        float seconds = 8500f / WARP.speed();
        for (float t = 0f; t < seconds; t += 0.05f) SurvivalController.update(game, 0.05f);

        double burned = before - ShipTanks.spareUnits(XENON, game.ship.inventory)
            + (1.0 - game.ship.tanks.level(XENON));
        assertEquals(5.7, burned, 0.6);
    }

    @Test
    void warpBurnsNothingWhileTheShipIsAtRest() {
        game.ship.setWarping(true);
        game.ship.velocity.set(0f, 0f, 0f);

        for (int i = 0; i < 100; i++) SurvivalController.update(game, 0.1f);

        assertTrue(game.ship.tanks.isFull(XENON));
    }

    @Test
    void warpEndsWhenTheXenonIsUsedUp() {
        game.ship.setWarping(true);
        game.ship.velocity.set(0f, 0f, WARP.speed());

        for (int i = 0; i < 100 && game.ship.isWarping(); i++) SurvivalController.update(game, 0.1f);

        assertAll(
            () -> assertFalse(game.ship.isWarping()),
            () -> assertEquals("WARP DRIVE OFFLINE: OUT OF XENON", game.statusMsg),
            () -> assertTrue(game.ship.tanks.isEmpty(XENON)));
    }

    @Test
    void warpEndsOnAJumpAndWhenTheShipIsLost() {
        game.ship.setWarping(true);
        game.jumpToSystem(game.galaxyMap.findById("VEGA"));
        assertFalse(game.ship.isWarping());

        game.ship.setWarping(true);
        game.ship.tanks.setLevel(ShipTanks.Tank.OXYGEN, 0.0);
        SurvivalController.update(game, 0.05f);

        assertFalse(game.ship.isWarping());
    }

    @Test
    void shuttingDownAnIdleDriveSaysNothing() {
        game.setStatus("KEEP");

        WarpDrive.shutDown(game, "ANYTHING");

        assertEquals("KEEP", game.statusMsg);
    }

    @Test
    void theJumpDriveTakesASpareUnitToFillAPartEmptyTank() {
        giveXenon(2);
        game.ship.tanks.setLevel(XENON, 0.4);
        GalaxyMap.SystemNode sirius = game.galaxyMap.findById("SIRIUS");

        assertEquals(null, JumpController.driveRefusal(game, sirius));
        assertTrue(JumpController.useDrive(game, sirius));

        assertAll(
            () -> assertEquals("SIRIUS", game.currentSystemId),
            () -> assertEquals(1, ShipTanks.spareUnits(XENON, game.ship.inventory)),
            () -> assertTrue(game.ship.tanks.isEmpty(XENON)));
    }

    @Test
    void aFullTankJumpsWithoutUsingASpareUnit() {
        giveXenon(2);

        JumpController.useDrive(game, game.galaxyMap.findById("SIRIUS"));

        assertEquals(2, ShipTanks.spareUnits(XENON, game.ship.inventory));
    }

    @Test
    void aPartEmptyTankWithNoSpareUnitCannotJump() {
        game.ship.tanks.setLevel(XENON, 0.4);

        assertEquals("THE JUMP DRIVE NEEDS A FULL XENON TANK",
            JumpController.driveRefusal(game, game.galaxyMap.findById("SIRIUS")));
    }

    @Test
    void usingTheLastSpareUnitToTopUpMakesALoneJumpOneWay() {
        giveXenon(1);
        game.ship.tanks.setLevel(XENON, 0.4);
        GalaxyMap.SystemNode far = game.galaxyMap.systems.stream()
            .filter(n -> !n.isCoreFederation).findFirst().orElseThrow();

        assertFalse(JumpController.useDrive(game, far));

        assertTrue(game.statusMsg.contains("NO SPARE XENON TO GET BACK"), game.statusMsg);
    }
}
