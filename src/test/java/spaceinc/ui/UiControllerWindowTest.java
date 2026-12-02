package spaceinc.ui;

import spaceinc.game.GameState;
import spaceinc.game.PlayerSettings;
import spaceinc.items.ModSlotType;
import spaceinc.items.ShipInventory;
import spaceinc.structures.RefineryNodeKind;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.automation.RefineryScroll;
import spaceinc.ui.fleet.FleetLayout;
import spaceinc.ui.fleet.FleetState;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.inventory.FittingOverlay;
import spaceinc.ui.inventory.StorageWindow;
import spaceinc.ui.objectlist.ObjectListLayout;
import spaceinc.ui.objectlist.ObjectListState;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;

/** The mouse passed on to the windows: cargo, fitting, fleet, build, refinery and factory. */
class UiControllerWindowTest {
    private GameState game;
    private TestUi ui;

    @BeforeEach
    void newGame() {
        TestSandbox.empty();
        game = TestGames.sol();
        ui = new TestUi(game);
    }

    /** The middle of a slot in the ship's cargo window. */
    private HudOverlay.Pos slot(int col, int row) {
        return new HudOverlay.Pos(game.invX + 48f + col * 72f, game.invY + 104f + row * 72f);
    }

    private ShipInventory.CargoItem holding(String itemId, int count) {
        game.inventoryOpen = true;
        return ScreenScenes.put(ScreenScenes.emptied(game.ship.inventory), itemId, count);
    }

    private void dragCargo(HudOverlay.Pos from, HudOverlay.Pos to) {
        ui.drag(from.x, from.y, to.x, to.y);
    }

    @Test
    void cargoCanBeDraggedToAnotherSlot() {
        ShipInventory.CargoItem item = holding("EL_H", 3);

        dragCargo(slot(0, 0), slot(2, 1));

        assertEquals(2, item.gridCol);
        assertEquals(1, item.gridRow);
        assertNull(game.draggingItem);
    }

    @Test
    void aDragWithNoSourceNotedComesFromTheShip() {
        ShipInventory.CargoItem item = holding("EL_H", 3);
        game.draggingItem = item;

        ui.release(slot(1, 0).x, slot(1, 0).y);

        assertEquals(1, item.gridCol);
    }

    private HudOverlay.Pos utilitySlot() {
        return new HudOverlay.Pos(game.fittingX + 40f,
            game.fittingY + FittingOverlay.SLOTS_Y_OFF + ModSlotType.UTILITY.ordinal() * 80f + 20f);
    }

    private void openFittingBesideCargo() {
        game.fittingOpen = true;
        game.fittingX = 700f;
        game.fittingY = 300f;
        game.invX = 40f;
        game.invY = 140f;
    }

    @Test
    void aModDraggedOntoItsSlotIsFitted() {
        holding("MOD_ATMOSPHERIC_RECYCLER", 1);
        openFittingBesideCargo();

        dragCargo(slot(0, 0), utilitySlot());

        assertEquals(1, game.ship.fitting.fittedCount(ModSlotType.UTILITY));
        assertTrue(game.ship.inventory.items.isEmpty());
        assertNull(game.draggingItem);
    }

    @Test
    void cargoThatIsNotAModStaysInTheHoldWhenDroppedOnTheFittingWindow() {
        ShipInventory.CargoItem item = holding("EL_H", 6);
        openFittingBesideCargo();
        HudOverlay.Pos from = slot(0, 0);

        ui.ui.handleLeftButton(GLFW_PRESS, GLFW_MOD_SHIFT, from.x, from.y);
        ui.release(utilitySlot().x, utilitySlot().y);

        assertEquals(6, item.count);
        assertEquals(1, game.ship.inventory.items.size());
        assertNull(game.draggingItem);
    }

    @Test
    void releasingTheMouseEndsEveryDrag() {
        game.draggingInv = true;
        game.resizingInv = true;
        game.draggingStationInv = true;
        game.resizingStationInv = true;
        game.draggingSlider = true;
        game.draggingScrollInv = game.ship.inventory;
        game.draggingFitting = true;
        game.draggingRefineryNodeId = 3;
        game.draggingFactoryNodeId = 3;
        game.draggingVolume = true;

        ui.release(5f, 5f);

        assertAll(() -> assertFalse(game.draggingInv || game.resizingInv || game.draggingStationInv),
            () -> assertFalse(game.resizingStationInv || game.draggingSlider || game.draggingFitting),
            () -> assertNull(game.draggingScrollInv), () -> assertFalse(game.draggingVolume),
            () -> assertEquals(0, game.draggingRefineryNodeId + game.draggingFactoryNodeId));
    }

    @Test
    void windowsThatWereNotMovedAreNotSaved() {
        ui.click(5f, 880f);

        assertFalse(java.nio.file.Files.exists(PlayerSettings.FILE));
    }

    @Test
    void aMovedCargoWindowIsRemembered() {
        holding("EL_H", 1);

        ui.drag(game.invX + 100f, game.invY + 10f, game.invX + 200f, game.invY + 60f);

        assertEquals(new WindowRect(140f, 190f, game.invW, game.invH),
            PlayerSettings.load(PlayerSettings.FILE).windowLayout("shipInventory").orElseThrow());
    }

    @Test
    void theWheelScrollsTheCargoWindowInsteadOfZooming() {
        holding("EL_H", 1);
        float zoom = game.camera.getZoom();

        ui.ui.handleScroll(-1, game.invX + 50f, game.invY + 100f);

        assertEquals(1, game.ship.inventory.scrollRow);
        assertEquals(zoom, game.camera.getZoom());
    }

    @Test
    void theWheelScrollsTheObjectList() {
        ObjectListLayout list = ObjectListLayout.of(game);
        float zoom = game.camera.getZoom();

        ui.ui.handleScroll(-1, list.x() + 50f, list.listTop() + 30f);

        assertEquals(1, game.objectList.scroll);
        assertEquals(zoom, game.camera.getZoom());
    }

    @Test
    void theWheelScrollsTheFleetWindowFirst() {
        for (int i = 0; i < 30; i++) ScreenScenes.drone(game, "MINING");
        holding("EL_H", 1);
        game.fleet.open = true;
        FleetLayout fleet = FleetLayout.of(game);
        game.invX = fleet.x();
        game.invY = fleet.y();

        ui.ui.handleScroll(-1, fleet.x() + 100f, fleet.listTop() + 30f);

        assertEquals(1, game.fleet.scroll);
        assertEquals(0, game.ship.inventory.scrollRow);
    }

    @Test
    void theObjectListAndFleetWindowTakeClicksAndDrags() {
        ObjectListLayout list = ObjectListLayout.of(game);
        ui.drag(list.x() + 100f, list.y() + 10f, list.x() - 100f, list.y() + 10f);
        assertEquals(list.x() - 200f, game.objectList.x);
        assertEquals(ObjectListState.Drag.NONE, game.objectList.drag);

        game.fleet.open = true;
        FleetLayout fleet = FleetLayout.of(game);
        ui.drag(fleet.x() + 100f, fleet.y() + 10f, fleet.x() + 60f, fleet.y() + 40f);

        assertEquals(fleet.x() - 40f, game.fleet.x);
        assertEquals(FleetState.Drag.NONE, game.fleet.drag);
    }

    @Test
    void theFittingWindowTakesClicks() {
        game.fittingOpen = true;

        ui.click(game.fittingX + game.fittingW - 16f, game.fittingY + 14f);

        assertFalse(game.fittingOpen);
    }

    private void openHangar() {
        ScreenScenes.dockAt(game, ScreenScenes.station(game));
        StorageWindow.showStation(game, game.activeStation);
        game.inventoryOpen = false;
    }

    @Test
    void theStationHangarTakesClicks() {
        openHangar();

        ui.click(game.stationInvX + game.stationInvW - 16f, game.stationInvY + 14f);

        assertFalse(game.stationHangarOpen);
    }

    @Test
    void theSplitDialogTakesEveryClickWhileItIsUp() {
        game.splitDialogTarget = holding("EL_H", 8);
        game.splitDialogInventory = game.ship.inventory;

        ui.click(5f, 5f);
        assertNotNull(game.splitDialogTarget);
        ui.click((game.winWidth - 340f) * 0.5f + 252f, (game.winHeight - 160f) * 0.5f + 130f);

        assertNull(game.splitDialogTarget);
        assertNull(game.selectedTarget);
    }

    @Test
    void deployFromTheDroneMenu() {
        holding("DRONE_MINING", 1);

        ui.rightClick(slot(0, 0).x, slot(0, 0).y);
        assertNotNull(game.droneMenuTarget);
        assertFalse(game.shipMenuOpen);
        ui.click(game.droneMenuX + 20f, game.droneMenuY + 10f);

        assertEquals(1, game.deployedDrones.size());
        assertTrue(game.ship.inventory.items.isEmpty());
    }

    private void openBuildMenuAndChoose(StructureType type) {
        ui.key(GLFW_KEY_B);
        float left = (game.winWidth - BuildOverlay.MODAL_W) * 0.5f;
        float top = (game.winHeight - BuildOverlay.MODAL_H) * 0.5f;
        ui.click(left + 100f, top + 44f + type.ordinal() * 78f + 35f);
    }

    @Test
    void aChosenStructureFollowsTheMouseAndAClickPlacesIt() {
        game.ship.position.set(ScreenScenes.EMPTY_SPACE);
        ScreenScenes.aim(game, new org.joml.Vector3f(400f, 0f, 400f));
        openBuildMenuAndChoose(StructureType.STORAGE_DEPOT);
        assertEquals(StructureType.STORAGE_DEPOT, game.placingStructureType);

        ui.ui.handleMouseMove(720f, 450f);
        assertTrue(game.placementValid);
        assertEquals(400f, game.placementPos.x, 0.5f);
        ui.click(720f, 450f);

        assertEquals(1, game.playerStructures.size());
        assertNull(game.placingStructureType);
    }

    @Test
    void escapeCancelsAStructureBeingPlacedAsTheMessageSays() {
        openBuildMenuAndChoose(StructureType.STORAGE_DEPOT);
        assertTrue(game.statusMsg.contains("ESC CANCEL"), game.statusMsg);

        ui.key(GLFW_KEY_ESCAPE);

        assertNull(game.placingStructureType);
        assertFalse(game.pauseMenuOpen);
    }

    @Test
    void bCancelsAStructureBeingPlaced() {
        openBuildMenuAndChoose(StructureType.STORAGE_DEPOT);

        ui.key(GLFW_KEY_B);

        assertNull(game.placingStructureType);
    }

    private StarSystem.MarketStation openRefinery() {
        StarSystem.MarketStation station = ScreenScenes.dockAt(game, ScreenScenes.station(game));
        game.refineryOpen = true;
        game.getRefineryFor(station).addNode(RefineryNodeKind.OUTPUT, 2400f, 1800f);
        return station;
    }

    @ParameterizedTest
    @CsvSource({ "-1, false, 0, 48", "-1, true, 48, 0", "1, false, 0, 0" })
    void theWheelScrollsTheRefineryAndShiftTurnsItSideways(double notches, boolean shift, float x, float y) {
        openRefinery();
        if (shift) ui.held.add(GLFW_KEY_LEFT_SHIFT);
        float zoom = game.camera.getZoom();

        ui.ui.handleScroll(notches, 720f, 450f);

        assertEquals(x, game.refineryView.scrollX);
        assertEquals(y, game.refineryView.scrollY);
        assertEquals(zoom, game.camera.getZoom());
    }

    @Test
    void theRightShiftKeyAlsoTurnsTheWheelSideways() {
        openRefinery();
        ui.held.add(GLFW_KEY_RIGHT_SHIFT);

        ui.ui.handleScroll(-2, 720f, 450f);

        assertEquals(96f, game.refineryView.scrollX);
    }

    @Test
    void aSidewaysSwipeScrollsTheRefineryAcross() {
        openRefinery();

        ui.ui.handleSidewaysScroll(-1, 720f, 450f);

        assertEquals(48f, game.refineryView.scrollX);
        assertEquals(0f, game.refineryView.scrollY);
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void aPausedRefineryDoesNotScroll(boolean sideways) {
        openRefinery();
        game.pauseMenuOpen = true;

        if (sideways) ui.ui.handleSidewaysScroll(-1, 720f, 450f);
        else ui.ui.handleScroll(-1, 720f, 450f);

        assertEquals(0f, game.refineryView.scrollX + game.refineryView.scrollY);
    }

    @Test
    void theRefineryWindowTakesClicks() {
        openRefinery();
        WindowRect window = RefineryScroll.window(game);

        ui.click(window.x() + window.width() - 18f, window.y() + 17f);

        assertFalse(game.refineryOpen);
    }

    @Test
    void theFactoryWindowTakesClicks() {
        game.openFactoryForStation(ScreenScenes.factoryStation(game));

        ui.click(game.winWidth * 0.9f - 18f, game.winHeight * 0.1f + 17f);

        assertFalse(game.factoryOpen);
    }
}
