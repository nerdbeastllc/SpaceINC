package spaceinc.ship;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.game.TargetInfo;
import spaceinc.items.ShipInventory;
import spaceinc.save.SaveManager;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.testsupport.WorldTestSupport;
import spaceinc.ui.inventory.StorageWindow;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Breathing, burning fuel and what happens when either runs out. */
class SurvivalControllerTest {
    private static final ShipTanks.Tank OXYGEN = ShipTanks.Tank.OXYGEN;
    private static final ShipTanks.Tank HYDROGEN = ShipTanks.Tank.HYDROGEN;
    private static final ShipTanks.Tank XENON = ShipTanks.Tank.XENON;
    private static final float STEP = 0.05f;

    private GameState game;
    private ShipInventory cargo;
    private ShipTanks tanks;

    @BeforeEach
    void sol() {
        TestSandbox.empty();
        game = TestGames.sol();
        cargo = game.ship.inventory;
        tanks = game.ship.tanks;
    }

    private void run(double seconds) {
        for (long i = 0; i < Math.round(seconds / STEP) && !game.isPaused(); i++) {
            SurvivalController.update(game, STEP);
        }
    }

    private int spare(ShipTanks.Tank tank) {
        return ShipTanks.spareUnits(tank, cargo);
    }

    /** Empties a tank and takes its element out of the cargo, then lets one frame pass. */
    private void runOutOf(ShipTanks.Tank tank) {
        WorldTestSupport.removeAll(cargo, ItemCatalog.get().survival.fuelItem(tank));
        tanks.setLevel(tank, 0.0);
        SurvivalController.update(game, STEP);
    }

    private ShipInventory.CargoItem lastOxygenUnits(int count) {
        ShipInventory.CargoItem oxygen = WorldTestSupport.stack(cargo, "EL_O");
        oxygen.count = count;
        return oxygen;
    }

    private void breatheTheTankDry() {
        tanks.setLevel(OXYGEN, 0.00001);
        SurvivalController.update(game, STEP);
    }

    @Test
    void oneTankOfOxygenLastsAMinute() {
        run(30);

        assertEquals(0.5, tanks.level(OXYGEN), 0.001);
        assertEquals(20, spare(OXYGEN));
        run(30.1);
        assertEquals(19, spare(OXYGEN));
        assertTrue(tanks.level(OXYGEN) > 0.99);
    }

    @Test
    void anAtmosphericRecyclerHalvesTheOxygenUsed() {
        WorldTestSupport.fit(game.ship, 0, "MOD_ATMOSPHERIC_RECYCLER");

        run(30);

        assertEquals(0.75, tanks.level(OXYGEN), 0.001);
    }

    @Test
    void recyclersNeverSaveMoreThanThreeQuarters() {
        WorldTestSupport.fit(game.ship, 0, "MOD_ATMOSPHERIC_RECYCLER");
        WorldTestSupport.fit(game.ship, 1, "MOD_ATMOSPHERIC_RECYCLER");

        run(30);

        assertEquals(0.875, tanks.level(OXYGEN), 0.001);
    }

    @ParameterizedTest
    @CsvSource({"0.3, false", "0.6, true"})
    void hydrogenBurnsOnlyWhileTheShipMoves(float speed, boolean burns) {
        game.ship.velocity.set(speed, 0f, 0f);

        run(85);

        assertEquals(burns ? 0.9 : 1.0, tanks.level(HYDROGEN), 0.001);
    }

    @Test
    void orbitModeBurnsOnlyATenthOfTheHydrogen() {
        org.joml.Vector3f rock = new org.joml.Vector3f(game.ship.position);
        game.ship.autopilot.engage(new TargetInfo("ROCK", "TEST ROCK", java.util.List.of(), "NONE", 1f, () -> rock));
        game.ship.position.add(1f + Autopilot.ORBIT_ALTITUDE, 0f, 0f);
        game.ship.autopilot.desiredVelocity(game.ship.position, STEP, 10f, 5f);
        game.ship.velocity.set(6f, 0f, 0f);

        run(85);

        assertEquals("ORBIT", game.ship.autopilot.modeLabel());
        assertEquals(0.99, tanks.level(HYDROGEN), 0.001);
    }

    @Test
    void theAfterburnerTriplesTheHydrogenUsed() {
        game.ship.update(1f, new org.joml.Vector3f(1f, 0f, 0f), true);

        run(8.5);

        assertEquals(0.97, tanks.level(HYDROGEN), 0.0005);
    }

    @Test
    void anEmptyTankIsRefilledFromTheCargo() {
        TestGames.takeAll(cargo, "EL_XE");
        TestGames.give(cargo, "EL_XE", 2);
        tanks.setLevel(XENON, 0.0);

        SurvivalController.update(game, STEP);

        assertTrue(tanks.isFull(XENON));
        assertEquals(1, spare(XENON));
    }

    @Test
    void aShipWithoutOxygenIsLost() {
        game.galaxyMapOpen = true;
        game.menuSubMode = "SAVE";
        game.saveScroll = 3;

        runOutOf(OXYGEN);

        assertEquals(Peril.DEAD, game.peril);
        assertTrue(game.isPaused());
        assertEquals(0, game.saveScroll);
        assertNull(game.menuSubMode);
        assertEquals(false, game.galaxyMapOpen);
    }

    @Test
    void theGameOverScreenListsTheSavedGames() throws Exception {
        SaveManager.saveGame("BEFORE", game);

        runOutOf(OXYGEN);

        assertEquals(java.util.List.of("BEFORE"), game.availableSaves);
    }

    @Test
    void theLastUnitOfOxygenKeepsTheShipAliveOneMoreMinute() {
        lastOxygenUnits(1);

        run(119);
        assertEquals(Peril.NONE, game.peril);
        run(2);

        assertEquals(Peril.DEAD, game.peril);
    }

    @Test
    void aShipWithoutHydrogenIsStranded() {
        runOutOf(HYDROGEN);

        assertEquals(Peril.STRANDED, game.peril);
    }

    @Test
    void runningOutOfBothIsFatal() {
        WorldTestSupport.removeAll(cargo, "EL_H");
        tanks.setLevel(HYDROGEN, 0.0);

        runOutOf(OXYGEN);

        assertEquals(Peril.DEAD, game.peril);
    }

    @Test
    void aDraggedStackThatTheTankUsesUpIsLetGo() {
        ShipInventory.CargoItem last = lastOxygenUnits(1);
        game.draggingItem = last;
        game.splitSourceItem = last;
        game.draggingFromInventory = cargo;
        game.splitDialogTarget = last;
        game.splitDialogInventory = cargo;

        breatheTheTankDry();

        assertNull(game.draggingItem);
        assertNull(game.splitSourceItem);
        assertNull(game.draggingFromInventory);
        assertNull(game.splitDialogTarget);
        assertNull(game.splitDialogInventory);
    }

    @Test
    void aStackWithUnitsLeftStaysHeld() {
        ShipInventory.CargoItem oxygen = lastOxygenUnits(5);
        game.draggingItem = oxygen;
        game.splitDialogTarget = oxygen;

        breatheTheTankDry();

        assertSame(oxygen, game.draggingItem);
        assertSame(oxygen, game.splitDialogTarget);
    }

    @Test
    void oxygenSplitOffTheLastStackSurvivesBeingDroppedNowhere() {
        lastOxygenUnits(2);
        game.inventoryOpen = true;
        TestUi ui = new TestUi(game);
        // Shift-drag takes one of the two units, leaving one in the first slot of the hold.
        ui.ui.handleLeftButton(org.lwjgl.glfw.GLFW.GLFW_PRESS, org.lwjgl.glfw.GLFW.GLFW_MOD_SHIFT,
            game.invX + 16f + 72f + 10f, game.invY + 72f + 10f);
        assertNotNull(game.splitSourceItem);

        breatheTheTankDry();
        ui.release(5f, 5f);

        assertEquals(1, spare(OXYGEN), "the unit being dragged is still in the hold");
    }

    @ParameterizedTest
    @CsvSource({"5000, 2500", "5001, 2501", "1, 1", "0, 0"})
    void aRescueCostsHalfTheCredits(int credits, int fee) {
        game.credits = credits;

        assertEquals(fee, SurvivalController.rescueFee(game));
    }

    @Test
    void aRescueChargesTheFeeAndRefuels() {
        game.credits = 5001;
        runOutOf(HYDROGEN);

        SurvivalController.rescue(game);

        assertEquals(2500, game.credits);
        assertTrue(tanks.isFull(HYDROGEN));
        assertEquals(Peril.NONE, game.peril);
        assertEquals("RESCUED TO " + game.activeStation.name + " FOR 2501 CR", game.statusMsg);
        run(5);
        assertEquals(Peril.NONE, game.peril);
    }

    @Test
    void salvageTakesOresElementsAndPartsButNeverAirOrFuel() {
        for (String id : new String[] {"EL_FE", "EL_XE", "SUB_HULL_PLATE", "MOD_RAILGUN", "BP_HULL_PLATE"}) {
            TestGames.give(cargo, id, 1);
        }
        cargo.selectedItem = WorldTestSupport.stack(cargo, "EL_FE");
        runOutOf(HYDROGEN);
        TestGames.give(cargo, "EL_H", 4);

        SurvivalController.rescue(game);

        assertEquals(java.util.List.of("EL_O", "DRONE_MINING", "MOD_RAILGUN", "BP_HULL_PLATE", "EL_H"),
            cargo.items.stream().map(item -> item.id).toList());
        assertNull(cargo.selectedItem);
    }

    @Test
    void theShipIsTowedToTheNearestStationAndLeftAtRest() {
        StarSystem.MarketStation yard = game.starSystem.marketStations.get(1);
        game.ship.position.set(yard.position).add(30f, 5f, 30f);
        game.ship.velocity.set(20f, 0f, 0f);
        game.ship.autopilot.engage(game.starSystem.describe(yard));
        game.cameraFocus.lookAt(game.starSystem.describe(yard));
        runOutOf(HYDROGEN);

        SurvivalController.rescue(game);

        assertSame(yard, game.activeStation);
        assertTrue(game.ship.position.distance(yard.position) <= StorageWindow.TRANSFER_RANGE);
        assertEquals(0f, game.ship.velocity.length());
        assertEquals("MANUAL", game.ship.autopilot.modeLabel());
        assertTrue(game.cameraFocus.isOnShip());
    }

    @Test
    void aShipStrandedWhereThereIsNoStationIsTowedHome() {
        game.jumpToSystem(game.galaxyMap.findById("RIGEL"));
        runOutOf(HYDROGEN);

        SurvivalController.rescue(game);

        assertEquals("SOL", game.currentSystemId);
        assertNotNull(game.activeStation);
        assertTrue(game.ship.position.distance(game.activeStation.position) <= StorageWindow.TRANSFER_RANGE);
        assertEquals(Peril.NONE, game.peril);
    }

    @Test
    void confirmingAnOldSplitDialogCannotBringBackForfeitedCargo() {
        TestGames.give(cargo, "EL_FE", 30);
        game.splitDialogTarget = WorldTestSupport.stack(cargo, "EL_FE");
        game.splitDialogInventory = cargo;
        game.splitDialogAmount = 15;
        runOutOf(HYDROGEN);

        SurvivalController.rescue(game);
        // The dialog's CONFIRM button, in the middle of the screen.
        new TestUi(game).click((game.winWidth - 340f) * 0.5f + 88f, (game.winHeight - 160f) * 0.5f + 130f);

        assertEquals(0, TestGames.count(cargo, "EL_FE"));
    }
}
