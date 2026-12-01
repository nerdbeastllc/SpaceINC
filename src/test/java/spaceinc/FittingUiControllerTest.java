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

class FittingUiControllerTest {
    private static final WindowRect FITTING_AT = new WindowRect(520f, 460f, 620f, 420f);

    /** The cargo windows along the top, the fitting window clear of them below. */
    private static EconomyCargoScene fittingScene() {
        EconomyCargoScene scene = EconomyCargoScene.shipOpen();
        UiWindow.SHIP_FITTING.apply(scene.game, FITTING_AT);
        UiWindow.SHIP_INVENTORY.apply(scene.game, new WindowRect(20f, 20f, 456f, 356f));
        UiWindow.STATION_HANGAR.apply(scene.game, new WindowRect(520f, 20f, 456f, 356f));
        scene.game.fittingOpen = true;
        return scene;
    }

    /** Where a slot is drawn: one row for each kind, in the order of {@link ModSlotType}. */
    private static WindowRect slot(EconomyCargoScene scene, ModSlotType type, int index) {
        WindowRect at = UiWindow.SHIP_FITTING.read(scene.game);
        return new WindowRect(at.x() + 16f + index * 62f, at.y() + 56f + type.ordinal() * 80f, 54f, 54f);
    }

    private static WindowRect unfitButton() {
        return new WindowRect(FITTING_AT.x() + 262f, FITTING_AT.y() + 284f, 108f, 28f);
    }

    /** A part of the fitting window with no slot or button on it. */
    private static WindowRect blankPanel() {
        return new WindowRect(FITTING_AT.x() + 400f, FITTING_AT.y() + 150f, 20f, 20f);
    }

    private static ModSpec mod(String key) {
        return ItemCatalog.get().mods.get("MOD_" + key);
    }

    private static void fit(EconomyCargoScene scene, int index, String key) {
        scene.game.ship.fitting.fit(mod(key).slotType(), index, mod(key));
        scene.game.ship.syncFittingStats();
    }

    private static ModSpec fitted(EconomyCargoScene scene, ModSlotType type, int index) {
        return scene.game.ship.fitting.get(type, index);
    }

    @Nested
    class TheWindow {
        private final EconomyCargoScene scene = fittingScene();

        @Test
        void closesFromItsCloseButton() {
            scene.mouse.click(scene.closeButton(UiWindow.SHIP_FITTING));

            assertFalse(scene.game.fittingOpen);
        }

        @ParameterizedTest
        @CsvSource({"-30, -40, 490, 420", "-900, -900, 0, 0", "3000, 3000, 820, 480"})
        void followsItsTitleBarAndStaysOnTheScreen(float dx, float dy, float x, float y) {
            float fromX = FITTING_AT.x() + 100f, fromY = FITTING_AT.y() + 14f;

            scene.mouse.drag(fromX, fromY, fromX + dx, fromY + dy);
            scene.mouse.ui.handleMouseMove(5f, 5f);

            assertEquals(new WindowRect(x, y, 620f, 420f), UiWindow.SHIP_FITTING.read(scene.game));
        }

        @ParameterizedTest
        @CsvSource({"-40, -30, 580, 390", "-900, -900, 560, 360", "3000, 3000, 904, 424"})
        void isResizedFromItsCornerWithinLimits(float dx, float dy, float width, float height) {
            float cornerX = FITTING_AT.x() + FITTING_AT.width(), cornerY = FITTING_AT.y() + FITTING_AT.height();

            scene.mouse.drag(cornerX - 2f, cornerY - 2f, cornerX - 2f + dx, cornerY - 2f + dy);

            WindowRect after = UiWindow.SHIP_FITTING.read(scene.game);
            assertEquals(width, after.width(), 2.01f);
            assertEquals(height, after.height(), 2.01f);
        }

        @Test
        void takesClicksOnItsBlankPartsWithoutPassingThemOn() {
            FittingUiController controller = new FittingUiController(scene.game);

            assertTrue(controller.handleMouseClick(EconomyCargoScene.middleX(blankPanel()),
                EconomyCargoScene.middleY(blankPanel())));
            assertNull(scene.game.selectedFitCategory);
        }

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void leavesOtherClicksAlone(boolean open) {
            scene.game.fittingOpen = open;
            FittingUiController controller = new FittingUiController(scene.game);
            float x = open ? 100f : FITTING_AT.x() + 100f;

            assertFalse(controller.handleMouseClick(x, FITTING_AT.y() + 100f));
        }

        @Test
        void aClosedWindowIsNeitherMovedNorResized() {
            scene.game.fittingOpen = false;
            scene.game.draggingFitting = true;
            scene.game.resizingFitting = true;

            scene.mouse.ui.handleMouseMove(100f, 100f);

            assertEquals(FITTING_AT, UiWindow.SHIP_FITTING.read(scene.game));
        }
    }

    @Nested
    class Slots {
        private final EconomyCargoScene scene = fittingScene();

        @ParameterizedTest
        @CsvSource({"WEAPON, 2", "SHIELD, 1", "PROPULSION, 0", "UTILITY, 1"})
        void clickingAnEmptySlotSelectsItWithoutPickingAnythingUp(ModSlotType type, int index) {
            scene.mouse.press(EconomyCargoScene.middleX(slot(scene, type, index)),
                EconomyCargoScene.middleY(slot(scene, type, index)));

            assertEquals(type, scene.game.selectedFitCategory);
            assertEquals(index, scene.game.selectedFitSlot);
            assertNull(scene.game.draggingFitCategory);
        }

        @Test
        void clickingAFittedModSelectsItAndLeavesItInPlace() {
            fit(scene, 1, "RAILGUN");

            scene.mouse.click(slot(scene, ModSlotType.WEAPON, 1));

            assertEquals(1, scene.game.selectedFitSlot);
            assertSame(mod("RAILGUN"), fitted(scene, ModSlotType.WEAPON, 1));
            assertNull(scene.game.draggingFitCategory);
            assertEquals(-1, scene.game.draggingFitSlot);
        }

        @Test
        void draggingToAnotherSlotOfTheKindSwapsTheMods() {
            fit(scene, 0, "RAILGUN");
            fit(scene, 2, "PULSE_LASER");

            scene.drag(slot(scene, ModSlotType.WEAPON, 0), slot(scene, ModSlotType.WEAPON, 2));

            assertSame(mod("PULSE_LASER"), fitted(scene, ModSlotType.WEAPON, 0));
            assertSame(mod("RAILGUN"), fitted(scene, ModSlotType.WEAPON, 2));
            assertEquals(2, scene.game.selectedFitSlot);
        }

        @Test
        @Disabled("BUG: dragging a mod to an empty slot leaves a copy behind, so mods can be multiplied")
        void draggingToAnEmptySlotMovesTheMod() {
            fit(scene, 0, "RAILGUN");

            scene.drag(slot(scene, ModSlotType.WEAPON, 0), slot(scene, ModSlotType.WEAPON, 1));

            assertNull(fitted(scene, ModSlotType.WEAPON, 0));
            assertSame(mod("RAILGUN"), fitted(scene, ModSlotType.WEAPON, 1));
        }

        @Test
        void draggingToASlotOfAnotherKindIsRefused() {
            fit(scene, 0, "RAILGUN");

            scene.drag(slot(scene, ModSlotType.WEAPON, 0), slot(scene, ModSlotType.SHIELD, 0));

            assertSame(mod("RAILGUN"), fitted(scene, ModSlotType.WEAPON, 0));
            assertNull(fitted(scene, ModSlotType.SHIELD, 0));
            assertEquals("REQUIRES SHIELD SLOT", scene.game.statusMsg);
        }

        @Test
        void draggingToTheCargoHoldUnfitsTheMod() {
            fit(scene, 0, "CARGO_EXPANDER");

            scene.drag(slot(scene, ModSlotType.UTILITY, 0), scene.shipCell(2, 1));

            assertNull(fitted(scene, ModSlotType.UTILITY, 0));
            assertEquals(1, TestGames.count(scene.ship, "MOD_CARGO_EXPANDER"));
            assertEquals(500.0, scene.ship.maxMassKg);
            assertEquals("UNFITTED MODULAR CARGO POD", scene.game.statusMsg);
        }

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void droppingAModAnywhereElseKeepsItFitted(boolean cargoOpen) {
            fit(scene, 0, "RAILGUN");
            scene.game.inventoryOpen = cargoOpen;
            WindowRect elsewhere = cargoOpen ? new WindowRect(1300f, 100f, 20f, 20f) : scene.shipCell(2, 1);

            scene.drag(slot(scene, ModSlotType.WEAPON, 0), elsewhere);

            assertSame(mod("RAILGUN"), fitted(scene, ModSlotType.WEAPON, 0));
            assertTrue(scene.ship.items.isEmpty());
            assertNull(scene.game.draggingFitCategory);
        }

        @Test
        @Disabled("BUG: releasing a mod on the fitting window where it covers the cargo window unfits it")
        void droppingOnTheFittingWindowOverTheCargoHoldKeepsTheModFitted() {
            fit(scene, 0, "RAILGUN");
            UiWindow.SHIP_INVENTORY.apply(scene.game, new WindowRect(FITTING_AT.x(), FITTING_AT.y(), 456f, 356f));

            scene.drag(slot(scene, ModSlotType.WEAPON, 0), blankPanel());

            assertSame(mod("RAILGUN"), fitted(scene, ModSlotType.WEAPON, 0));
        }

        @Test
        void theUnfitButtonSendsTheSelectedModToCargo() {
            fit(scene, 1, "SHIELD_GEN_1");
            scene.mouse.click(slot(scene, ModSlotType.SHIELD, 1));

            scene.mouse.click(unfitButton());

            assertNull(fitted(scene, ModSlotType.SHIELD, 1));
            assertEquals(1, TestGames.count(scene.ship, "MOD_SHIELD_GEN_1"));
        }

        @Test
        void aClickBesideTheUnfitButtonKeepsTheModFitted() {
            fit(scene, 1, "SHIELD_GEN_1");
            scene.mouse.click(slot(scene, ModSlotType.SHIELD, 1));

            scene.mouse.click(blankPanel());

            assertSame(mod("SHIELD_GEN_1"), fitted(scene, ModSlotType.SHIELD, 1));
        }

        @ParameterizedTest
        @CsvSource({"false, -1", "true, -1", "true, 0"})
        void theUnfitButtonDoesNothingWithoutAFittedSelection(boolean category, int index) {
            fit(scene, 1, "SHIELD_GEN_1");
            scene.game.selectedFitCategory = category ? ModSlotType.SHIELD : null;
            scene.game.selectedFitSlot = index;

            scene.mouse.click(unfitButton());

            assertSame(mod("SHIELD_GEN_1"), fitted(scene, ModSlotType.SHIELD, 1));
            assertTrue(scene.ship.items.isEmpty());
        }

        @Test
        void aFullCargoHoldKeepsTheModFitted() {
            fit(scene, 1, "SHIELD_GEN_1");
            EconomyItems.fillSlots(scene.ship);
            scene.mouse.click(slot(scene, ModSlotType.SHIELD, 1));

            scene.mouse.click(unfitButton());

            assertSame(mod("SHIELD_GEN_1"), fitted(scene, ModSlotType.SHIELD, 1));
            assertEquals("SHIP CARGO FULL", scene.game.statusMsg);
        }

        @Test
        void aModThatHasGoneByTheTimeItIsDroppedIsIgnored() {
            scene.game.draggingFitCategory = ModSlotType.WEAPON;
            scene.game.draggingFitSlot = 0;

            scene.mouse.release(EconomyCargoScene.middleX(scene.shipCell(0, 0)),
                EconomyCargoScene.middleY(scene.shipCell(0, 0)));

            assertTrue(scene.ship.items.isEmpty());
            assertNull(scene.game.draggingFitCategory);
        }

        @Test
        @Disabled("BUG: unfitting a cargo pod leaves the hold carrying far more than its capacity")
        void removingACargoPodNeverOverfillsTheHold() {
            fit(scene, 0, "CARGO_EXPANDER");
            TestGames.give(scene.ship, "ORE_HEMATITE", 1000);
            scene.mouse.click(slot(scene, ModSlotType.UTILITY, 0));

            scene.mouse.click(unfitButton());

            assertTrue(scene.ship.getUsedMassKg() <= scene.ship.maxMassKg,
                scene.ship.getUsedMassKg() + " kg in a hold for " + scene.ship.maxMassKg);
        }
    }

    @Nested
    class FittingFromCargo {
        private final EconomyCargoScene scene = fittingScene();

        private ShipInventory.CargoItem cargo(String key, int count) {
            return scene.inShip("MOD_" + key, count, 0, 0);
        }

        private void dragFromCargo(WindowRect to) {
            scene.drag(scene.shipCell(0, 0), to);
        }

        @Test
        void droppingAModOnASlotFitsIt() {
            cargo("CARGO_EXPANDER", 1);

            dragFromCargo(slot(scene, ModSlotType.UTILITY, 1));

            assertSame(mod("CARGO_EXPANDER"), fitted(scene, ModSlotType.UTILITY, 1));
            assertTrue(scene.ship.items.isEmpty());
            assertEquals(4500.0, scene.ship.maxMassKg);
            assertEquals("FITTED MODULAR CARGO POD", scene.game.statusMsg);
        }

        @Test
        void droppingElsewhereOnTheWindowUsesTheFirstFreeSlot() {
            fit(scene, 0, "RAILGUN");
            cargo("PULSE_LASER", 2);

            dragFromCargo(blankPanel());

            assertSame(mod("PULSE_LASER"), fitted(scene, ModSlotType.WEAPON, 1));
            assertEquals(1, TestGames.count(scene.ship, "MOD_PULSE_LASER"));
            assertEquals(1, scene.game.selectedFitSlot);
            assertNull(scene.game.draggingItem);
        }

        @Test
        void theModItReplacesGoesToCargo() {
            fit(scene, 0, "RAILGUN");
            cargo("PULSE_LASER", 1);

            dragFromCargo(slot(scene, ModSlotType.WEAPON, 0));

            assertSame(mod("PULSE_LASER"), fitted(scene, ModSlotType.WEAPON, 0));
            assertEquals(List.of("MOD_RAILGUN x1 @0,0"), EconomyItems.layout(scene.ship));
        }

        @Test
        void onlyShipModificationsCanBeFitted() {
            scene.inShip("EL_FE", 3, 0, 0);

            dragFromCargo(slot(scene, ModSlotType.WEAPON, 0));

            assertEquals(List.of("EL_FE x3 @0,0"), EconomyItems.layout(scene.ship));
            assertEquals("ONLY SHIP MODIFICATIONS CAN BE FITTED", scene.game.statusMsg);
        }

        @Test
        void aSlotOfAnotherKindRefusesTheMod() {
            cargo("RAILGUN", 1);

            dragFromCargo(slot(scene, ModSlotType.UTILITY, 0));

            assertNull(fitted(scene, ModSlotType.UTILITY, 0));
            assertEquals(1, TestGames.count(scene.ship, "MOD_RAILGUN"));
            assertEquals("REQUIRES UTILITY SLOT", scene.game.statusMsg);
        }

        @Test
        void withNoFreeSlotTheModStaysInCargo() {
            fit(scene, 0, "AFTERBURNER");
            fit(scene, 1, "CRUISE_DRIVE");
            cargo("RCS_GYROS", 1);

            dragFromCargo(blankPanel());

            assertEquals(1, TestGames.count(scene.ship, "MOD_RCS_GYROS"));
            assertEquals("NO EMPTY PROPULSION SLOTS", scene.game.statusMsg);
        }

        @ParameterizedTest
        @CsvSource({"4, 3, 1", "2, 1, 1"})
        void shiftDraggingFitsOneAndPutsTheRestBack(int count, int left, int slotsUsed) {
            cargo("PULSE_LASER", count);
            scene.pressWith(scene.shipCell(0, 0), org.lwjgl.glfw.GLFW.GLFW_MOD_SHIFT);

            scene.releaseOn(slot(scene, ModSlotType.WEAPON, 0));

            assertEquals(List.of("MOD_PULSE_LASER x" + left + " @0,0"), EconomyItems.layout(scene.ship));
            assertEquals(slotsUsed, scene.game.ship.fitting.fittedCount(ModSlotType.WEAPON));
        }

        @Test
        void aSwapWithNowhereToPutTheOldModIsUndone() {
            fit(scene, 0, "RAILGUN");
            cargo("PULSE_LASER", 3);
            EconomyItems.fillSlots(scene.ship);
            scene.ship.maxMassKg = 5_000.0;

            dragFromCargo(slot(scene, ModSlotType.WEAPON, 0));

            assertSame(mod("RAILGUN"), fitted(scene, ModSlotType.WEAPON, 0));
            assertEquals(3, TestGames.count(scene.ship, "MOD_PULSE_LASER"));
            assertEquals("CARGO FULL: CANNOT SWAP MOD", scene.game.statusMsg);
        }

        @Test
        void aModCanBeFittedStraightFromANearbyHangar() {
            StorageWindow.showStation(scene.game, scene.station);
            scene.moveShipFromStation(10f);
            scene.inHangar("MOD_RAILGUN", 1, 0, 0);

            scene.drag(scene.hangarCell(0, 0), slot(scene, ModSlotType.WEAPON, 0));

            assertSame(mod("RAILGUN"), fitted(scene, ModSlotType.WEAPON, 0));
            assertTrue(scene.hangar.items.isEmpty());
        }

        @Test
        @Disabled("BUG: a mod can be fitted from a hangar that is far out of transfer range")
        void aModCannotBeFittedFromADistantHangar() {
            StorageWindow.showStation(scene.game, scene.station);
            scene.moveShipFromStation(500f);
            scene.inHangar("MOD_RAILGUN", 1, 0, 0);

            scene.drag(scene.hangarCell(0, 0), slot(scene, ModSlotType.WEAPON, 0));

            assertNull(fitted(scene, ModSlotType.WEAPON, 0));
            assertEquals(1, TestGames.count(scene.hangar, "MOD_RAILGUN"));
        }

        @Test
        void aClosedFittingWindowTakesNoCargo() {
            ShipInventory.CargoItem gun = cargo("RAILGUN", 1);
            scene.game.fittingOpen = false;
            FittingUiController controller = new FittingUiController(scene.game);

            assertFalse(controller.tryDropCargoItem(scene.ship, gun, EconomyCargoScene.middleX(blankPanel()),
                EconomyCargoScene.middleY(blankPanel())));
            assertEquals(1, gun.count);
        }
    }
}
