package spaceinc.ui.hud;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.ScreenPixels;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.UiWindow;
import spaceinc.ui.WindowRect;
import spaceinc.ui.inventory.StorageWindow;
import spaceinc.world.GalaxyMap;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The cargo hold and hangar windows, their popups and the split dialog. */
@GraphicsTest
class HudOverlayCargoTest {
    private static ScreenHud hud;

    private GameState game;
    private TestUi ui;
    private ShipInventory hold;

    @BeforeAll
    static void createHud() {
        hud = new ScreenHud();
    }

    @AfterAll
    static void dispose() {
        if (hud != null) hud.dispose();
    }

    @BeforeEach
    void openCargo() {
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        ui = new TestUi(game);
        hold = ScreenScenes.emptied(game.ship.inventory);
        game.inventoryOpen = true;
    }

    private ShipInventory.CargoItem select(String itemId, int count) {
        hold.selectedItem = ScreenScenes.put(hold, itemId, count);
        return hold.selectedItem;
    }

    private ShipInventory openHangar() {
        ScreenScenes.dockAt(game, ScreenScenes.station(game));
        StorageWindow.showStation(game, game.activeStation);
        return StorageWindow.inventory(game);
    }

    @Test
    void theWindowShowsHowMuchIsCarried() {
        select("EL_H", 10);

        hud.show(game);

        assertTrue(hud.says("CORVETTE CARGO HOLD"));
        assertTrue(hud.says(String.format("MASS: %.0f / %.0f KG", hold.getUsedMassKg(), hold.maxMassKg)));
        assertTrue(hud.says(String.format("VOL:  %.0f / %.0f M3", hold.getUsedVolumeM3(), hold.maxVolumeM3)));
        assertTrue(hud.says("HYDROGEN  X10"));
        assertTrue(hud.says("MASS: 2.0 KG   VOL: 1.0 M3"));
    }

    /** The widths of the bars drawn in a colour just under the capacity figures. */
    private float massBarWidth() {
        return hud.show(game).fills.stream()
            .filter(f -> f.area().y() == game.invY + 53f && f.color() == HudOverlay.GOLD)
            .findFirst().orElseThrow().area().width();
    }

    @ParameterizedTest
    @CsvSource({ "0.5, 104", "1.0, 208", "3.0, 208" })
    void theCapacityBarsFillWithTheLoadAndStopAtFull(double load, float width) {
        select("EL_H", 10);
        hold.maxMassKg = hold.getUsedMassKg() / load;

        assertEquals(width, massBarWidth(), 0.01f);
    }

    @Test
    void withNothingSelectedTheFooterExplainsTheMouse() {
        ScreenScenes.put(hold, "EL_H", 1);

        assertTrue(hud.show(game).says("DRAG: MOVE   SHIFT+DRAG: HALF   CTRL+CLICK: SPLIT"));
    }

    @Test
    void itemsScrolledOutOfViewAreNotDrawn() {
        ScreenScenes.put(hold, "EL_H", 1);
        ShipInventory.CargoItem low = ScreenScenes.put(hold, "EL_O", 1);
        low.gridRow = 11;

        hud.show(game);
        assertTrue(hud.says(ScreenScenes.item(hold, "EL_H").shortCode));
        assertFalse(hud.texts().contains(low.shortCode));
        hold.scrollRow = 9;
        hud.show(game);

        assertTrue(hud.texts().contains(low.shortCode));
        assertFalse(hud.texts().contains(ScreenScenes.item(hold, "EL_H").shortCode));
    }

    @Test
    void theScrollThumbMovesWithTheScroll() {
        hud.show(game);
        float top = thumbTop();
        hold.scrollRow = 9;
        hud.show(game);

        assertTrue(thumbTop() > top + 50f);
    }

    private float thumbTop() {
        return hud.fills.stream().filter(f -> f.area().width() == 6f && f.area().x() == game.invX + game.invW - 15f)
            .findFirst().orElseThrow().area().y();
    }

    @Test
    void theDraggedItemFollowsTheMouseAndLeavesItsSlot() {
        game.draggingItem = ScreenScenes.put(hold, "EL_H", 7);
        game.dragMouseX = 900f;
        game.dragMouseY = 600f;

        hud.show(game);

        ScreenHud.Label count = hud.exactly("7");
        assertAll(() -> assertTrue(Math.abs(count.x() - 900f) < 40f), () -> assertTrue(count.y() > 590f));
        assertEquals(1, hud.texts().stream().filter(t -> t.equals("7")).count());
    }

    @ParameterizedTest
    @ValueSource(strings = { "DRONE_MINING", "DRONE_COMBAT", "DRONE_BUILDER" })
    void droneTilesCarryAnIconInTheDronesColour(String itemId) {
        ShipInventory.CargoItem drone = ScreenScenes.put(hold, itemId, 1);
        DroneType type = DroneType.fromItemId(itemId);

        BufferedImage picture = hud.picture(game);

        assertTrue(hud.fills.stream().anyMatch(f -> f.color().r == type.accentR && f.color().g == type.accentG
            && f.area().y() > game.invY + 70f && f.area().y() < game.invY + 100f));
        assertNotNull(drone);
        assertTrue(ScreenPixels.lit(picture, new WindowRect(game.invX + 16f, game.invY + 72f, 64f, 30f)) > 50);
    }

    @Test
    void aSelectedItemIsFramed() {
        ShipInventory.CargoItem item = ScreenScenes.put(hold, "EL_H", 1);
        BufferedImage plain = hud.picture(game);
        hold.selectedItem = item;

        BufferedImage framed = hud.picture(game);

        WindowRect frame = new WindowRect(game.invX + 14f, game.invY + 70f, 68f, 2f);
        assertTrue(ScreenPixels.changed(plain, framed, frame) > 100);
    }

    @Test
    void theRecallAllButtonAppearsWithDronesOutAndWorks() {
        assertFalse(hud.show(game).says("RECALL ALL"));
        Drone miner = ScreenScenes.drone(game, "MINING");

        hud.click(ui, "RECALL ALL");

        assertEquals(Drone.State.RECALLING, miner.state);
    }

    @Test
    void theSortButtonsAreWhereTheyAreDrawn() {
        ShipInventory.CargoItem item = ScreenScenes.put(hold, "EL_H", 1);
        item.gridCol = 4;

        hud.click(ui, "SORT");

        assertEquals(0, item.gridCol);
    }

    @Test
    void theDeployButtonIsWhereItIsDrawn() {
        select("DRONE_MINING", 1);

        hud.click(ui, "DEPLOY");

        assertEquals(1, game.deployedDrones.size());
    }

    @Test
    void besideAHangarDroneCargoCanBeDeployedOrSent() {
        ShipInventory hangar = openHangar();
        select("DRONE_MINING", 2);

        hud.click(ui, "DEPLOY");
        assertEquals(2, game.deployedDrones.size());
        select("DRONE_BUILDER", 1);
        hud.click(ui, "-> TO STATION");

        assertEquals(1, TestGames.count(hangar, "DRONE_BUILDER"));
    }

    @Test
    void theHangarWindowIsTitledAndSendsCargoBack() {
        ShipInventory hangar = openHangar();
        hangar.selectedItem = ScreenScenes.put(hangar, "DRONE_MINING", 1);

        hud.show(game);

        assertTrue(hud.says(game.activeStation.name + " HANGAR"));
        assertFalse(hud.texts().contains("DEPLOY"), "a hangar drone cannot be deployed from there");
        hud.click(ui, "<- TO SHIP");
        assertEquals(1, TestGames.count(hold, "DRONE_MINING"));
    }

    @Test
    void theWholeToShipButtonResponds() {
        ShipInventory hangar = openHangar();
        game.inventoryOpen = false;
        hangar.selectedItem = ScreenScenes.put(hangar, "EL_H", 3);
        ScreenHud.Label label = hud.show(game).exactly("<- TO SHIP");

        ui.click(label.x() + 1f, label.middleY());

        assertEquals(3, TestGames.count(hold, "EL_H"));
    }

    @Test
    void aStructuresStorageNamesItsButton() {
        PlayerStructure depot = ScreenScenes.structure(game, StructureType.STORAGE_DEPOT, true);
        StorageWindow.showStructure(game, depot);
        select("EL_H", 3);

        hud.click(ui, "-> TO STORAGE");

        assertTrue(hud.says("ORBITAL STORAGE DEPOT"));
        assertEquals(3, TestGames.count(depot.inventory, "EL_H"));
    }

    @Test
    void everyStationsHangarTitleStopsShortOfTheSortButton() {
        float room = UiWindow.STATION_HANGAR.minWidth - 94f - 12f;
        for (GalaxyMap.SystemNode node : game.galaxyMap.systems) {
            game.jumpToSystem(node);
            for (StarSystem.MarketStation station : game.starSystem.marketStations) {
                StorageWindow.showStation(game, station);
                assertTrue(hud.show(game).label(station.name + " HANGAR").area().width() <= room, station.name);
            }
        }
    }

    @Test
    void theShipMenuOffersTheInventory() {
        game.inventoryOpen = false;
        game.shipMenuOpen = true;
        game.shipMenuX = 700f;
        game.shipMenuY = 600f;

        hud.click(ui, "INVENTORY");

        assertTrue(game.inventoryOpen);
    }

    @ParameterizedTest
    @CsvSource({ "1, DEPLOY", "4, DEPLOY X4" })
    void theDroneMenuSaysHowManyWillBeDeployed(int count, String label) {
        game.droneMenuTarget = ScreenScenes.put(hold, "DRONE_MINING", count);
        game.droneMenuX = 700f;
        game.droneMenuY = 600f;

        hud.click(ui, label);

        assertEquals(count, game.deployedDrones.size());
    }

    private ShipInventory.CargoItem split(int count, int amount) {
        game.splitDialogTarget = ScreenScenes.put(hold, "EL_H", count);
        game.splitDialogInventory = hold;
        game.splitDialogAmount = amount;
        return game.splitDialogTarget;
    }

    private float sliderKnob() {
        return hud.show(game).fills.stream().filter(f -> f.area().width() == 12f && f.area().height() == 18f)
            .findFirst().orElseThrow().area().x() + 6f;
    }

    @ParameterizedTest
    @CsvSource({ "11, 1, 570", "11, 10, 870", "2, 1, 720" })
    void theSplitDialogShowsBothSharesAndTheSliderPosition(int count, int amount, float knob) {
        split(count, amount);

        assertEquals(knob, sliderKnob(), 0.01f);
        assertTrue(hud.says("SPLIT STACK: HYDROGEN"));
        assertTrue(hud.says("TAKE: " + amount + "    LEAVE: " + (count - amount)));
    }

    @Test
    void theSplitButtonSplitsTheStack() {
        ShipInventory.CargoItem stack = split(10, 4);

        hud.click(ui, "SPLIT");

        assertEquals(6, stack.count);
        assertEquals(2, hold.items.size());
        assertNull(game.splitDialogTarget);
    }

    @Test
    void theCancelButtonLeavesTheStackWhole() {
        ShipInventory.CargoItem stack = split(10, 4);

        hud.click(ui, "CANCEL");

        assertEquals(10, stack.count);
        assertNull(game.splitDialogTarget);
    }
}
