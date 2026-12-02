package spaceinc.ui.inventory;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.items.EconomyItems;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.UiWindow;
import spaceinc.ui.WindowRect;

import org.joml.Vector3f;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The buttons, borders and menus of the two cargo windows. */
class InventoryUiControllerTest {
    private static final UiWindow SHIP = UiWindow.SHIP_INVENTORY;
    private static final UiWindow HANGAR = UiWindow.STATION_HANGAR;

    private static float rightEdge(WindowRect at) {
        return at.x() + at.width();
    }

    private static float bottomEdge(WindowRect at) {
        return at.y() + at.height();
    }

    @Nested
    class ClosingMovingAndResizing {
        private final EconomyCargoScene scene = EconomyCargoScene.docked();

        @Test
        void closeButtonShutsTheShipWindowAndForgetsAnySplit() {
            scene.game.splitSourceItem = scene.inShip("EL_FE", 3, 0, 0);

            scene.mouse.click(scene.closeButton(SHIP));

            assertFalse(scene.game.inventoryOpen);
            assertNull(scene.game.splitSourceItem);
            assertEquals("CLOSED CORVETTE CARGO HOLD", scene.game.statusMsg);
        }

        @Test
        void closeButtonShutsTheHangarWindow() {
            scene.mouse.click(scene.closeButton(HANGAR));

            assertFalse(StorageWindow.isOpen(scene.game));
            assertTrue(scene.game.inventoryOpen);
            assertEquals("CLOSED " + scene.station.name + " HANGAR", scene.game.statusMsg);
        }

        @ParameterizedTest
        @EnumSource(value = UiWindow.class, names = {"SHIP_INVENTORY", "STATION_HANGAR"})
        void aWindowFollowsTheMouseWhileDraggedByItsTitle(UiWindow window) {
            WindowRect before = window.read(scene.game);

            scene.mouse.drag(before.x() + 100f, before.y() + 14f, before.x() + 130f, before.y() + 54f);
            scene.mouse.ui.handleMouseMove(0f, 0f);

            assertEquals(new WindowRect(before.x() + 30f, before.y() + 40f, 456f, 356f), window.read(scene.game));
        }

        @ParameterizedTest
        @CsvSource({"SHIP_INVENTORY, -900, -900, 0, 0", "SHIP_INVENTORY, 3000, 3000, 984, 544",
            "STATION_HANGAR, -900, -900, 0, 0", "STATION_HANGAR, 3000, 3000, 984, 544"})
        void aDraggedWindowStaysOnTheScreen(UiWindow window, float toX, float toY, float x, float y) {
            WindowRect before = window.read(scene.game);

            scene.mouse.drag(before.x() + 100f, before.y() + 14f, toX, toY);

            assertEquals(new WindowRect(x, y, 456f, 356f), window.read(scene.game));
        }

        @ParameterizedTest
        @CsvSource({"SHIP_INVENTORY, 60, 40, 516, 396", "SHIP_INVENTORY, -400, -400, 456, 272",
            "SHIP_INVENTORY, 3000, 3000, 1384, 704", "STATION_HANGAR, 60, 40, 516, 396",
            "STATION_HANGAR, -400, -400, 456, 272", "STATION_HANGAR, 3000, 3000, 864, 704"})
        void theCornerResizesAWindowBetweenItsSmallestSizeAndTheScreen(UiWindow window, float dx, float dy,
                                                                       float width, float height) {
            WindowRect before = window.read(scene.game);

            scene.mouse.drag(rightEdge(before) - 2f, bottomEdge(before) - 2f,
                rightEdge(before) - 2f + dx, bottomEdge(before) - 2f + dy);

            WindowRect after = window.read(scene.game);
            assertEquals(width, after.width(), 2.01f);
            assertEquals(height, after.height(), 2.01f);
        }

        @Test
        void growingAWindowPullsTheScrollBackSoNoEmptyRowsShow() {
            scene.ship.scrollRow = 9;
            scene.hangar.scrollRow = 9;

            scene.drag(scene.resizeCorner(SHIP), new WindowRect(490f, 760f, 0f, 0f));
            scene.drag(scene.resizeCorner(HANGAR), new WindowRect(1010f, 760f, 0f, 0f));

            assertEquals(6, scene.ship.scrollRow);
            assertEquals(6, scene.hangar.scrollRow);
        }

        @Test
        void closedWindowsAreNeitherMovedNorResized() {
            scene.game.inventoryOpen = false;
            scene.game.stationHangarOpen = false;
            scene.game.resizingInv = true;
            scene.game.draggingInv = true;
            scene.game.resizingStationInv = true;
            scene.game.draggingStationInv = true;

            scene.mouse.ui.handleMouseMove(700f, 700f);

            assertEquals(EconomyCargoScene.SHIP_AT, SHIP.read(scene.game));
            assertEquals(EconomyCargoScene.HANGAR_AT, HANGAR.read(scene.game));
        }

        @Test
        void clicksOutsideAWindowAreNotItsBusiness() {
            InventoryUiController controller = new InventoryUiController(scene.game);

            assertFalse(controller.handleShipInventoryClick(1200f, 800f, 0));
            assertFalse(controller.handleStationHangarClick(1200f, 800f, 0));
            assertFalse(scene.game.draggingInv || scene.game.draggingStationInv);
        }
    }

    @Nested
    class Scrolling {
        private final EconomyCargoScene scene = EconomyCargoScene.docked();

        private void wheel(double steps, WindowRect over) {
            scene.mouse.ui.handleScroll(steps, over.x() + 100f, over.y() + 100f);
        }

        @ParameterizedTest
        @CsvSource({"0, -1, 1", "0, -3.5, 1", "4, 1, 3", "0, 1, 0", "9, -1, 9"})
        void theWheelMovesOneRowAtATimeWithinTheGrid(int from, double steps, int to) {
            scene.ship.scrollRow = from;
            scene.hangar.scrollRow = from;

            wheel(steps, EconomyCargoScene.SHIP_AT);
            wheel(steps, EconomyCargoScene.HANGAR_AT);

            assertEquals(to, scene.ship.scrollRow);
            assertEquals(to, scene.hangar.scrollRow);
        }

        @Test
        void theWheelOutsideBothWindowsIsLeftForTheCamera() {
            InventoryUiController controller = new InventoryUiController(scene.game);

            assertFalse(controller.tryScroll(1300f, 850f, -1));
            scene.game.stationHangarOpen = false;
            assertFalse(controller.tryScroll(700f, 300f, -1));
            assertEquals(0, scene.ship.scrollRow + scene.hangar.scrollRow);
        }

        @Test
        void theHangarStillScrollsWithTheShipWindowClosed() {
            scene.game.inventoryOpen = false;

            wheel(-1, EconomyCargoScene.HANGAR_AT);
            wheel(-1, EconomyCargoScene.SHIP_AT);

            assertEquals(1, scene.hangar.scrollRow);
            assertEquals(0, scene.ship.scrollRow);
        }

        @ParameterizedTest
        @CsvSource({"0, 0", "108, 5", "215.9, 9", "216, 9"})
        void clickingTheScrollbarJumpsToThatPlace(float down, int row) {
            WindowRect at = EconomyCargoScene.SHIP_AT;

            scene.mouse.click(rightEdge(at) - 12f, at.y() + 72f + down);

            assertEquals(row, scene.ship.scrollRow);
        }

        @Test
        void theScrollbarCanBeDraggedUntilTheButtonIsReleased() {
            WindowRect at = EconomyCargoScene.HANGAR_AT;
            float x = rightEdge(at) - 12f;

            scene.mouse.press(x, at.y() + 80f);
            scene.mouse.ui.handleMouseMove(x, at.y() + 900f);
            scene.mouse.release(x, at.y() + 900f);
            scene.mouse.ui.handleMouseMove(x, at.y() - 900f);

            assertEquals(9, scene.hangar.scrollRow);
        }

        @Test
        void whereWindowsOverlapTheWheelScrollsTheOneOnTop() {
            HANGAR.apply(scene.game, new WindowRect(200f, 180f, 456f, 356f));

            scene.mouse.ui.handleScroll(-1, 300f, 300f);

            assertEquals(1, scene.hangar.scrollRow);
            assertEquals(0, scene.ship.scrollRow);
        }
    }

    @Nested
    class TransferButtons {
        private final EconomyCargoScene scene = EconomyCargoScene.docked();

        private void selectAndPress(ShipInventory hold, ShipInventory.CargoItem item, WindowRect button) {
            hold.selectedItem = item;
            scene.mouse.click(button);
        }

        @Test
        void sendsTheSelectedStackToTheStation() {
            ShipInventory.CargoItem iron = scene.inShip("EL_FE", 12, 0, 0);

            selectAndPress(scene.ship, iron, scene.sendToStationButton());

            assertTrue(scene.ship.items.isEmpty());
            assertEquals(12, TestGames.count(scene.hangar, "EL_FE"));
            assertEquals("TRANSFERRED 12X IRON", scene.game.statusMsg);
        }

        @Test
        void takesTheSelectedStackBackToTheShip() {
            ShipInventory.CargoItem gold = scene.inHangar("EL_AU", 9, 0, 0);

            selectAndPress(scene.hangar, gold, scene.takeToShipButton());

            assertTrue(scene.hangar.items.isEmpty());
            assertEquals(9, TestGames.count(scene.ship, "EL_AU"));
        }

        @Test
        void refusesWhenTheShipCannotHoldTheStack() {
            ShipInventory.CargoItem ore = scene.inHangar("ORE_HEMATITE", 400, 0, 0);

            selectAndPress(scene.hangar, ore, scene.takeToShipButton());

            assertEquals(400, ore.count);
            assertTrue(scene.ship.items.isEmpty());
            assertEquals("DESTINATION CARGO CAPACITY EXCEEDED", scene.game.statusMsg);
        }

        @Test
        void movesNothingFromTooFarAway() {
            ShipInventory.CargoItem iron = scene.inShip("EL_FE", 12, 0, 0);
            ShipInventory.CargoItem gold = scene.inHangar("EL_AU", 9, 0, 0);
            scene.moveShipFromStation(200f);

            selectAndPress(scene.ship, iron, scene.sendToStationButton());
            selectAndPress(scene.hangar, gold, scene.takeToShipButton());

            assertEquals(List.of("EL_FE x12 @0,0"), EconomyItems.layout(scene.ship));
            assertEquals(List.of("EL_AU x9 @0,0"), EconomyItems.layout(scene.hangar));
            assertTrue(scene.game.statusMsg.startsWith("TOO FAR FROM STATION"), scene.game.statusMsg);
        }

        @Test
        void withNothingSelectedTheButtonAreaOnlyDragsTheWindow() {
            scene.inShip("EL_FE", 12, 0, 0);

            scene.mouse.press(EconomyCargoScene.middleX(scene.sendToStationButton()),
                EconomyCargoScene.middleY(scene.sendToStationButton()));
            assertTrue(scene.game.draggingInv);
            scene.mouse.release(0f, 0f);
            scene.mouse.press(EconomyCargoScene.middleX(scene.takeToShipButton()),
                EconomyCargoScene.middleY(scene.takeToShipButton()));

            assertTrue(scene.game.draggingStationInv);
        }

        @Test
        void aSelectionStaysPutWhenTheClickIsElsewhereInItsWindow() {
            scene.ship.selectedItem = scene.inShip("EL_FE", 12, 0, 0);
            scene.hangar.selectedItem = scene.inHangar("EL_AU", 9, 0, 0);

            scene.mouse.click(EconomyCargoScene.SHIP_AT.x() + 60f, EconomyCargoScene.SHIP_AT.y() + 330f);
            scene.mouse.click(EconomyCargoScene.HANGAR_AT.x() + 60f, EconomyCargoScene.HANGAR_AT.y() + 330f);

            assertEquals(List.of("EL_FE x12 @0,0"), EconomyItems.layout(scene.ship));
            assertEquals(List.of("EL_AU x9 @0,0"), EconomyItems.layout(scene.hangar));
        }

        @Test
        void theWholeDrawnTakeToShipButtonWorks() {
            scene.hangar.selectedItem = scene.inHangar("EL_AU", 9, 0, 0);
            WindowRect drawn = scene.takeToShipButton();

            scene.mouse.click(drawn.x() + 4f, drawn.y() + 15f);

            assertEquals(9, TestGames.count(scene.ship, "EL_AU"));
        }

        @Test
        void eachWindowHasASortButtonThatSortsOnlyItsOwnCargo() {
            scene.inShip("EL_FE", 1, 4, 2);
            scene.inHangar("EL_AU", 1, 3, 2);

            scene.mouse.click(InventorySortButton.onShipWindow(scene.game));
            assertEquals(List.of("EL_AU x1 @3,2"), EconomyItems.layout(scene.hangar));
            scene.mouse.click(InventorySortButton.onHangarWindow(scene.game));

            assertEquals(List.of("EL_FE x1 @0,0"), EconomyItems.layout(scene.ship));
            assertEquals(List.of("EL_AU x1 @0,0"), EconomyItems.layout(scene.hangar));
            assertFalse(scene.game.draggingInv || scene.game.draggingStationInv);
        }
    }

    @Nested
    class Drones {
        private final EconomyCargoScene scene = EconomyCargoScene.shipOpen();
        private final ShipInventory.CargoItem drones = scene.inShip("DRONE_MINING", 2, 0, 0);

        private void rightClickCell(int col, int row) {
            WindowRect cell = scene.shipCell(col, row);
            scene.mouse.rightClick(EconomyCargoScene.middleX(cell), EconomyCargoScene.middleY(cell));
        }

        @Test
        void theDeployButtonLaunchesTheWholeSelectedStack() {
            scene.ship.selectedItem = drones;

            scene.mouse.click(scene.footerButton(SHIP, 146f, 126f));

            assertEquals(2, scene.game.deployedDrones.size());
            assertTrue(scene.ship.items.isEmpty());
        }

        @Test
        void withTheHangarOpenDeploySitsBesideTheTransferButton() {
            StorageWindow.showStation(scene.game, scene.station);
            scene.moveShipFromStation(10f);
            scene.ship.selectedItem = drones;

            scene.mouse.click(scene.footerButton(SHIP, 252f, 98f));

            assertEquals(2, scene.game.deployedDrones.size());
            assertEquals(0, TestGames.count(scene.hangar, "DRONE_MINING"));
        }

        @Test
        void otherCargoHasNoDeployButton() {
            scene.ship.selectedItem = scene.inShip("EL_FE", 2, 1, 0);
            WindowRect deploy = scene.footerButton(SHIP, 146f, 126f);

            scene.mouse.press(EconomyCargoScene.middleX(deploy), EconomyCargoScene.middleY(deploy));

            assertTrue(scene.game.deployedDrones.isEmpty());
            assertTrue(scene.game.draggingInv);
        }

        @Test
        void rightClickingDronesOffersToDeployThem() {
            rightClickCell(0, 0);

            assertSame(drones, scene.game.droneMenuTarget);
            assertSame(drones, scene.ship.selectedItem);
            scene.mouse.click(scene.game.droneMenuX + 20f, scene.game.droneMenuY + 18f);
            assertEquals(2, scene.game.deployedDrones.size());
            assertNull(scene.game.droneMenuTarget);
        }

        @Test
        void clickingAwayFromTheDroneMenuJustClosesIt() {
            rightClickCell(0, 0);

            scene.mouse.click(1300f, 850f);

            assertNull(scene.game.droneMenuTarget);
            assertTrue(scene.game.deployedDrones.isEmpty());
        }

        @Test
        void theDroneMenuStaysOnTheScreen() {
            SHIP.apply(scene.game, new WindowRect(984f, 544f, 456f, 356f));
            WindowRect cell = scene.shipCell(5, 2);
            EconomyItems.put(scene.ship, "DRONE_COMBAT", 1, 5, 2);
            scene.game.winWidth = 1400;
            scene.game.winHeight = 740;

            scene.mouse.rightClick(EconomyCargoScene.middleX(cell), EconomyCargoScene.middleY(cell));

            assertEquals(1400f - 164f, scene.game.droneMenuX);
            assertEquals(740f - 44f, scene.game.droneMenuY);
        }

        /** An empty slot, other cargo, off each side of the grid and the gaps between cells. */
        @ParameterizedTest
        @CsvSource({"104, 40", "40, 112", "-5, 40", "435, 40", "40, -5", "40, 218", "68, 40", "40, 68"})
        void rightClickingAnythingButADroneOffersNothing(float fromGridX, float fromGridY) {
            scene.inShip("EL_FE", 1, 0, 1);
            scene.game.droneMenuTarget = drones;
            WindowRect firstCell = scene.shipCell(0, 0);
            InventoryUiController controller = new InventoryUiController(scene.game);

            boolean taken = controller.handleInventoryRightClick(firstCell.x() + fromGridX,
                firstCell.y() + fromGridY);

            assertFalse(taken);
            assertNull(scene.game.droneMenuTarget);
        }

        @Test
        void aClosedWindowIgnoresRightClicks() {
            scene.game.inventoryOpen = false;

            rightClickCell(0, 0);

            assertNull(scene.game.droneMenuTarget);
        }

        @Test
        void recallAllBringsBackDeployedDrones() {
            scene.ship.selectedItem = drones;
            scene.mouse.click(scene.footerButton(SHIP, 146f, 126f));

            scene.mouse.click(rightEdge(EconomyCargoScene.SHIP_AT) - 80f, EconomyCargoScene.SHIP_AT.y() + 14f);

            assertTrue(scene.game.deployedDrones.stream().allMatch(d -> d.state == Drone.State.RECALLING));
        }

        @Test
        void recallAllIsOnlyThereWhileDronesAreOut() {
            scene.mouse.press(rightEdge(EconomyCargoScene.SHIP_AT) - 80f, EconomyCargoScene.SHIP_AT.y() + 14f);

            assertTrue(scene.game.draggingInv);
        }

        @Test
        void theTitleBarStillDragsTheWindowWhileDronesAreOut() {
            scene.game.deployedDrones.add(new Drone(1, DroneType.find("MINING"), "SOL", new Vector3f()));

            scene.mouse.press(EconomyCargoScene.SHIP_AT.x() + 60f, EconomyCargoScene.SHIP_AT.y() + 14f);

            assertTrue(scene.game.draggingInv);
            assertEquals(Drone.State.FOLLOW_SHIP, scene.game.deployedDrones.getFirst().state);
        }
    }
}
