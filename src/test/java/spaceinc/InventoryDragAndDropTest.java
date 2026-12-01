package spaceinc;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;

/** Picking cargo up, putting it down, splitting stacks and moving them between holds. */
class InventoryDragAndDropTest {
    private static final WindowRect EMPTY_SPACE = new WindowRect(1200f, 750f, 20f, 20f);

    @Nested
    class PickingUp {
        private final EconomyCargoScene scene = EconomyCargoScene.docked();
        private final ShipInventory.CargoItem iron = scene.inShip("EL_FE", 10, 1, 0);

        @Test
        void pressingAnItemSelectsItShowsItAndStartsADrag() {
            scene.pressWith(scene.shipCell(1, 0), 0);

            assertSame(iron, scene.ship.selectedItem);
            assertSame(iron, scene.game.draggingItem);
            assertSame(iron, scene.game.selectedTarget.cargoItem);
            assertEquals("INSPECTING: IRON", scene.game.statusMsg);
            assertNull(scene.game.splitSourceItem);
        }

        @Test
        void theDraggedItemFollowsTheMouse() {
            scene.pressWith(scene.shipCell(1, 0), 0);

            scene.mouse.ui.handleMouseMove(321f, 234f);

            assertEquals(321f, scene.game.dragMouseX);
            assertEquals(234f, scene.game.dragMouseY);
        }

        @Test
        void aScrolledWindowPicksUpTheRowThatIsShown() {
            ShipInventory.CargoItem deep = scene.inHangar("EL_AU", 1, 0, 7);
            scene.hangar.scrollRow = 6;

            scene.pressWith(scene.hangarCell(0, 1), 0);

            assertSame(deep, scene.game.draggingItem);
            assertSame(scene.hangar, scene.game.draggingFromInventory);
        }

        /** An empty slot, the gaps between cells and each side of the grid. */
        @ParameterizedTest
        @CsvSource({"32, 32", "140, 32", "104, 68", "-5, 32", "438, 32", "104, -5", "104, 218"})
        void pressingWhereThereIsNoItemDragsTheWindow(float fromGridX, float fromGridY) {
            WindowRect firstCell = scene.shipCell(0, 0);

            scene.mouse.press(firstCell.x() + fromGridX, firstCell.y() + fromGridY);

            assertNull(scene.game.draggingItem);
            assertTrue(scene.game.draggingInv);
        }

        @ParameterizedTest
        @ValueSource(ints = {GLFW_MOD_CONTROL, GLFW_MOD_SUPER})
        void controlClickingAStackOpensTheSplitDialogAtHalf(int mods) {
            scene.pressWith(scene.shipCell(1, 0), mods);

            assertSame(iron, scene.game.splitDialogTarget);
            assertSame(scene.ship, scene.game.splitDialogInventory);
            assertEquals(5, scene.game.splitDialogAmount);
            assertNull(scene.game.draggingItem);
        }

        @ParameterizedTest
        @CsvSource({"10, 5, 5", "5, 2, 3", "2, 1, 1"})
        void shiftDraggingPicksUpTheLargerHalf(int count, int left, int held) {
            iron.count = count;

            scene.pressWith(scene.shipCell(1, 0), GLFW_MOD_SHIFT);

            assertEquals(left, iron.count);
            assertEquals(held, scene.game.draggingItem.count);
            assertSame(iron, scene.game.splitSourceItem);
        }

        @ParameterizedTest
        @ValueSource(ints = {GLFW_MOD_SHIFT, GLFW_MOD_CONTROL})
        void aSingleUnitIsDraggedWholeWhateverKeyIsHeld(int mods) {
            iron.count = 1;

            scene.pressWith(scene.shipCell(1, 0), mods);

            assertSame(iron, scene.game.draggingItem);
            assertNull(scene.game.splitDialogTarget);
        }

        @Test
        void anItemThatDoesNotStackIsDraggedWhole() {
            ShipInventory.CargoItem crate = EconomyItems.put(scene.ship,
                EconomyItems.custom("CRATE", "JUNK", false), 3, 2, 0);

            scene.pressWith(scene.shipCell(2, 0), GLFW_MOD_SHIFT);

            assertSame(crate, scene.game.draggingItem);
            assertNull(scene.game.splitSourceItem);
        }
    }

    @Nested
    class DroppingInTheSameHold {
        private final EconomyCargoScene scene = EconomyCargoScene.docked();
        private final ShipInventory.CargoItem iron = scene.inShip("EL_FE", 10, 0, 0);

        @Test
        void movesTheItemToTheSlotUnderTheMouse() {
            scene.drag(scene.shipCell(0, 0), scene.shipCell(3, 2));

            assertEquals(List.of("EL_FE x10 @3,2"), EconomyItems.layout(scene.ship));
            assertNull(scene.game.draggingItem);
            assertNull(scene.game.draggingFromInventory);
        }

        @Test
        void countsTheScrolledRows() {
            scene.pressWith(scene.shipCell(0, 0), 0);
            scene.ship.scrollRow = 4;

            scene.releaseOn(scene.shipCell(1, 1));

            assertSame(iron, scene.ship.getItemAt(1, 5));
        }

        @Test
        void joinsAStackOfTheSameItem() {
            scene.inShip("EL_FE", 3, 1, 0);

            scene.drag(scene.shipCell(0, 0), scene.shipCell(1, 0));

            assertEquals(List.of("EL_FE x13 @1,0"), EconomyItems.layout(scene.ship));
        }

        @Test
        void putsASplitInItsNewSlot() {
            scene.pressWith(scene.shipCell(0, 0), GLFW_MOD_SHIFT);

            scene.releaseOn(scene.shipCell(2, 1));

            assertEquals(List.of("EL_FE x5 @0,0", "EL_FE x5 @2,1"), EconomyItems.layout(scene.ship));
            assertNull(scene.game.splitSourceItem);
        }

        @Test
        void leftOfTheGridKeepsTheItemWhereItWas() {
            WindowRect edge = new WindowRect(42f, 260f, 4f, 4f);

            scene.drag(scene.shipCell(0, 0), edge);

            assertEquals(List.of("EL_FE x10 @0,0"), EconomyItems.layout(scene.ship));
        }

        @Test
        @Disabled("BUG: dropping an item below the visible grid moves it into a row that is not shown")
        void belowTheVisibleGridKeepsTheItemInView() {
            scene.drag(scene.shipCell(0, 0), scene.footerButton(UiWindow.SHIP_INVENTORY, 300f, 40f));

            assertTrue(iron.gridRow < 3, "moved to hidden row " + iron.gridRow);
        }

        @ParameterizedTest
        @ValueSource(ints = {0, GLFW_MOD_SHIFT})
        void outsideEveryWindowChangesNothing(int mods) {
            scene.pressWith(scene.shipCell(0, 0), mods);

            scene.releaseOn(EMPTY_SPACE);

            assertEquals(List.of("EL_FE x10 @0,0"), EconomyItems.layout(scene.ship));
            assertNull(scene.game.draggingItem);
        }
    }

    @Nested
    class DroppingInTheOtherHold {
        private final EconomyCargoScene scene = EconomyCargoScene.docked();
        private final ShipInventory.CargoItem iron = scene.inShip("EL_FE", 10, 0, 0);

        private void shiftDragToHangar(int col, int row) {
            scene.pressWith(scene.shipCell(0, 0), GLFW_MOD_SHIFT);
            scene.releaseOn(scene.hangarCell(col, row));
        }

        @Test
        void movesTheStackToThatSlot() {
            scene.drag(scene.shipCell(0, 0), scene.hangarCell(4, 1));

            assertTrue(scene.ship.items.isEmpty());
            assertEquals(List.of("EL_FE x10 @4,1"), EconomyItems.layout(scene.hangar));
            assertSame(scene.hangar.items.getFirst(), scene.hangar.selectedItem);
            assertEquals("TRANSFERRED 10X IRON", scene.game.statusMsg);
        }

        @Test
        void alsoWorksFromTheHangarToTheShip() {
            scene.inHangar("EL_AU", 4, 0, 0);

            scene.drag(scene.hangarCell(0, 0), scene.shipCell(2, 2));

            assertTrue(scene.hangar.items.isEmpty());
            assertEquals("EL_AU x4 @2,2", EconomyItems.describe(scene.ship.getItemAt(2, 2)));
        }

        @Test
        void joinsAStackOfTheSameItem() {
            scene.inHangar("EL_FE", 5, 1, 0);

            scene.drag(scene.shipCell(0, 0), scene.hangarCell(1, 0));

            assertEquals(List.of("EL_FE x15 @1,0"), EconomyItems.layout(scene.hangar));
            assertTrue(scene.ship.items.isEmpty());
        }

        @Test
        void takesTheFirstFreeSlotWhenADifferentItemIsInTheWay() {
            scene.inHangar("EL_AU", 1, 0, 0);
            scene.inHangar("EL_AG", 1, 1, 0);

            scene.drag(scene.shipCell(0, 0), scene.hangarCell(1, 0));

            assertEquals("EL_FE x10 @2,0", EconomyItems.describe(scene.hangar.items.getLast()));
            assertSame(scene.hangar.items.getLast(), scene.hangar.selectedItem);
        }

        @Test
        void movesOnlyTheSplitPart() {
            shiftDragToHangar(2, 0);

            assertEquals(List.of("EL_FE x5 @0,0"), EconomyItems.layout(scene.ship));
            assertEquals(List.of("EL_FE x5 @2,0"), EconomyItems.layout(scene.hangar));
        }

        @ParameterizedTest
        @CsvSource({"-10, -60, 0, 0", "440, 140, 5, 1"})
        void aDropOnTheBorderGoesToTheNearestColumnAndRow(float fromGridX, float fromGridY, int col, int row) {
            WindowRect firstCell = scene.hangarCell(0, 0);
            WindowRect spot = new WindowRect(firstCell.x() + fromGridX, firstCell.y() + fromGridY, 0f, 0f);

            scene.drag(scene.shipCell(0, 0), spot);

            assertSame(scene.hangar.items.getFirst(), scene.hangar.getItemAt(col, row));
        }

        @ParameterizedTest
        @ValueSource(ints = {0, GLFW_MOD_SHIFT})
        void isRefusedFromTooFarAway(int mods) {
            scene.moveShipFromStation(200f);
            scene.pressWith(scene.shipCell(0, 0), mods);

            scene.releaseOn(scene.hangarCell(0, 0));

            assertEquals(10, iron.count);
            assertTrue(scene.hangar.items.isEmpty());
            assertTrue(scene.game.statusMsg.startsWith("TOO FAR FROM STATION"), scene.game.statusMsg);
        }

        @ParameterizedTest
        @ValueSource(ints = {0, GLFW_MOD_SHIFT})
        void isRefusedWhenTheDestinationCannotCarryIt(int mods) {
            scene.inHangar("ORE_HEMATITE", 400, 0, 0);
            scene.pressWith(scene.hangarCell(0, 0), mods);

            scene.releaseOn(scene.shipCell(2, 0));

            assertEquals(400, TestGames.count(scene.hangar, "ORE_HEMATITE"));
            assertEquals(0, TestGames.count(scene.ship, "ORE_HEMATITE"));
            assertEquals("DESTINATION CARGO CAPACITY EXCEEDED", scene.game.statusMsg);
        }

        @ParameterizedTest
        @ValueSource(ints = {0, GLFW_MOD_SHIFT})
        void isRefusedWhenEveryDestinationSlotIsTaken(int mods) {
            EconomyItems.fillSlots(scene.hangar);

            scene.pressWith(scene.shipCell(0, 0), mods);
            scene.releaseOn(scene.hangarCell(0, 0));

            assertEquals(10, TestGames.count(scene.ship, "EL_FE"));
            assertEquals(0, TestGames.count(scene.hangar, "EL_FE"));
            assertEquals("NO EMPTY SLOTS IN DESTINATION", scene.game.statusMsg);
        }

        @Test
        void aWindowClosedDuringTheDragTakesNothing() {
            scene.inHangar("EL_AU", 4, 0, 0);
            scene.pressWith(scene.hangarCell(0, 0), 0);
            scene.mouse.key(GLFW_KEY_I);

            scene.releaseOn(scene.shipCell(2, 0));

            assertEquals(List.of("EL_AU x4 @0,0"), EconomyItems.layout(scene.hangar));
            assertEquals(0, TestGames.count(scene.ship, "EL_AU"));
        }

        @Test
        @Disabled("BUG: where the windows overlap a drop goes to the hidden ship window, not the hangar on top")
        void whereWindowsOverlapADropGoesToTheOneOnTop() {
            UiWindow.STATION_HANGAR.apply(scene.game, new WindowRect(200f, 180f, 456f, 356f));
            scene.inHangar("EL_AU", 4, 5, 2);

            scene.drag(scene.hangarCell(5, 2), scene.hangarCell(0, 1));

            assertEquals(0, TestGames.count(scene.ship, "EL_AU"));
            assertEquals("EL_AU x4 @0,1", EconomyItems.describe(scene.hangar.items.getFirst()));
        }

        @Test
        @Disabled("BUG: a split held from a hangar is destroyed if a jump closes the hangar before it is dropped")
        void aSplitHeldWhileTheHangarClosesIsNotLost() {
            scene.inHangar("EL_AU", 8, 0, 0);
            scene.pressWith(scene.hangarCell(0, 0), GLFW_MOD_SHIFT);
            scene.mouse.key(GLFW_KEY_M);
            scene.mouse.key(GLFW_KEY_2);

            scene.releaseOn(scene.shipCell(2, 0));

            assertFalse(StorageWindow.isOpen(scene.game));
            assertEquals(8, TestGames.count(scene.hangar, "EL_AU") + TestGames.count(scene.ship, "EL_AU"));
        }

        @Test
        @Disabled("BUG: a split held while the tanks use up the rest of its stack is destroyed when put back")
        void aSplitHeldWhileItsStackIsUsedUpIsNotLost() {
            scene.ship.items.clear();
            scene.inShip("EL_O", 2, 0, 0);
            scene.pressWith(scene.shipCell(0, 0), GLFW_MOD_SHIFT);
            scene.game.ship.tanks.setLevel(ShipTanks.Tank.OXYGEN, 0.0);
            SurvivalController.update(scene.game, 0.01f);

            scene.releaseOn(EMPTY_SPACE);

            assertEquals(1, TestGames.count(scene.ship, "EL_O"));
        }
    }

    @Nested
    class TheSplitDialog {
        private static final float LEFT = (TestGames.WIDTH - 340f) * 0.5f;
        private static final float TOP = (TestGames.HEIGHT - 160f) * 0.5f;
        private static final float TRACK_Y = TOP + 72f;
        private static final float BUTTON_Y = TOP + 130f;

        private final EconomyCargoScene scene = EconomyCargoScene.docked();
        private final ShipInventory.CargoItem iron = scene.inShip("EL_FE", 11, 0, 0);

        private void open() {
            scene.pressWith(scene.shipCell(0, 0), GLFW_MOD_CONTROL);
            scene.mouse.release(0f, 0f);
        }

        @ParameterizedTest
        @CsvSource({"-5, 1", "0, 1", "150, 6", "300, 10", "306, 10"})
        void clickingTheSliderChoosesTheAmount(float along, int amount) {
            open();

            scene.mouse.press(LEFT + 20f + along, TRACK_Y);

            assertEquals(amount, scene.game.splitDialogAmount);
        }

        @Test
        void theSliderFollowsTheMouseUntilTheButtonIsReleased() {
            open();
            scene.mouse.press(LEFT + 20f, TRACK_Y);

            scene.mouse.ui.handleMouseMove(LEFT + 900f, TRACK_Y + 200f);
            scene.mouse.release(LEFT + 900f, TRACK_Y);
            scene.mouse.ui.handleMouseMove(LEFT, TRACK_Y);

            assertEquals(10, scene.game.splitDialogAmount);
        }

        @Test
        void splitPutsTheChosenAmountInTheFirstFreeSlot() {
            open();
            scene.mouse.click(LEFT + 20f + 300f, TRACK_Y);

            scene.mouse.click(LEFT + 80f, BUTTON_Y);

            assertEquals(List.of("EL_FE x1 @0,0", "EL_FE x10 @1,0"), EconomyItems.layout(scene.ship));
            assertNull(scene.game.splitDialogTarget);
            assertNull(scene.game.splitDialogInventory);
        }

        @Test
        void splitsAStackInTheHangarWithinTheHangar() {
            scene.inHangar("EL_AU", 4, 0, 0);
            scene.pressWith(scene.hangarCell(0, 0), GLFW_MOD_CONTROL);

            scene.mouse.click(LEFT + 80f, BUTTON_Y);

            assertEquals(List.of("EL_AU x2 @0,0", "EL_AU x2 @1,0"), EconomyItems.layout(scene.hangar));
        }

        @Test
        void splitsTheShipCargoWhenNoHoldWasNamed() {
            open();
            scene.game.splitDialogInventory = null;

            scene.mouse.click(LEFT + 80f, BUTTON_Y);

            assertEquals(2, scene.ship.items.size());
        }

        @Test
        void cancelLeavesTheStackWhole() {
            open();

            scene.mouse.click(LEFT + 250f, BUTTON_Y);

            assertNull(scene.game.splitDialogTarget);
            assertEquals(List.of("EL_FE x11 @0,0"), EconomyItems.layout(scene.ship));
        }

        @Test
        void isModalSoClicksElsewhereDoNothing() {
            open();

            scene.mouse.click(scene.closeButton(UiWindow.SHIP_INVENTORY));

            assertTrue(scene.game.inventoryOpen);
            assertSame(iron, scene.game.splitDialogTarget);
        }

        @Test
        void withNoFreeSlotTheStackStaysWhole() {
            EconomyItems.fillSlots(scene.ship);
            open();

            scene.mouse.click(LEFT + 80f, BUTTON_Y);

            assertEquals(11, iron.count);
            assertNull(scene.game.splitDialogTarget);
        }

        @Test
        void aStackThatHasShrunkToOneIsLeftAlone() {
            open();
            iron.count = 1;

            scene.mouse.click(LEFT + 20f + 300f, TRACK_Y);
            scene.mouse.click(LEFT + 80f, BUTTON_Y);

            assertEquals(List.of("EL_FE x1 @0,0"), EconomyItems.layout(scene.ship));
        }
    }
}
