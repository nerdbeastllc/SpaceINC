package spaceinc.items;

import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipInventoryTest {
    private static final double EXACT = 1e-9;

    private ShipInventory hold;

    @BeforeEach
    void emptyHold() {
        hold = EconomyItems.emptyHold();
    }

    private ShipInventory.CargoItem put(String id, int count, int col, int row) {
        return EconomyItems.put(hold, id, count, col, row);
    }

    @Test
    void newShipCarriesTheStarterKit() {
        ShipInventory ship = new ShipInventory();

        assertEquals(List.of("EL_H x20 @0,0", "EL_O x20 @1,0", "ORE_HEMATITE x10 @2,0", "DRONE_MINING x1 @3,0",
            "EL_XE x5 @4,0"),
            EconomyItems.layout(ship));
        assertEquals(500.0, ship.maxMassKg);
        assertEquals(250.0, ship.maxVolumeM3);
    }

    @Test
    void aStackReportsItsTotalMassAndVolume() {
        ShipInventory.CargoItem ore = put("ORE_HEMATITE", 5, 0, 0);

        assertEquals(19.0, ore.getTotalMassKg(), EXACT);
        assertEquals(4.0, ore.getTotalVolumeM3(), EXACT);
    }

    @Test
    void usedSpaceIsTheSumOfEveryStack() {
        put("ORE_HEMATITE", 5, 0, 0);
        put("EL_FE", 10, 1, 0);

        assertEquals(21.0, hold.getUsedMassKg(), EXACT);
        assertEquals(5.0, hold.getUsedVolumeM3(), EXACT);
    }

    @Test
    void capacityBonusReplacesTheEarlierOneInsteadOfAddingToIt() {
        hold.setCapacityBonus(4000, 1500);
        hold.setCapacityBonus(100, 50);

        assertEquals(600.0, hold.maxMassKg);
        assertEquals(300.0, hold.maxVolumeM3);
        assertEquals(500.0, hold.baseMaxMassKg);
    }

    @ParameterizedTest
    @CsvSource({"500, 250, true", "500.1, 1, false", "1, 250.1, false"})
    void cargoFitsUpToBothLimits(double massKg, double volumeM3, boolean fits) {
        assertEquals(fits, hold.canFit(massKg, volumeM3));
    }

    @Test
    void aFullLoadOfOneElementFitsToTheLastUnit() {
        assertTrue(hold.addOrStack(EconomyItems.spec("EL_FE"), 2500));

        assertFalse(hold.addOrStack(EconomyItems.spec("EL_FE"), 1));
        assertEquals(2500, TestGames.count(hold, "EL_FE"));
    }

    @Test
    void roundingDoesNotCostRoomWhenLoadingOneUnitAtATime() {
        int added = 0;
        while (added < 3000 && hold.addOrStack(EconomyItems.spec("EL_O"), 1)) added++;

        assertEquals(2500, added);
    }

    @ParameterizedTest
    @CsvSource({"0", "-3"})
    void nothingIsAddedForACountBelowOne(int count) {
        assertFalse(hold.addOrStack(EconomyItems.spec("EL_FE"), count));
        assertTrue(hold.items.isEmpty());
    }

    @Test
    void moreOfAnItemJoinsItsStack() {
        TestGames.give(hold, "EL_FE", 3);
        TestGames.give(hold, "EL_FE", 4);

        assertEquals(List.of("EL_FE x7 @0,0"), EconomyItems.layout(hold));
    }

    @Test
    void aNewItemTakesTheFirstEmptySlotReadingAcrossThenDown() {
        for (int col = 0; col < ShipInventory.COLS; col++) EconomyItems.put(hold,
            EconomyItems.custom("TOP" + col, "JUNK", false), 1, col, 0);

        TestGames.give(hold, "EL_FE", 1);

        assertEquals("EL_FE x1 @0,1", EconomyItems.describe(hold.items.getLast()));
    }

    @Test
    void itemsThatDoNotStackEachTakeASlot() {
        ShipInventory.ItemSpec relic = EconomyItems.custom("RELIC", "JUNK", false);

        hold.addOrStack(relic, 1);
        hold.addOrStack(relic, 1);

        assertEquals(List.of("RELIC x1 @0,0", "RELIC x1 @1,0"), EconomyItems.layout(hold));
    }

    @Test
    void aFullGridRefusesNewItemsButStillStacksOldOnes() {
        put("EL_FE", 1, 0, 0);
        EconomyItems.fillSlots(hold);
        hold.setCapacityBonus(1000, 1000);

        assertNull(hold.findFirstEmptySlot());
        assertFalse(hold.addOrStack(EconomyItems.spec("EL_O"), 1));
        assertTrue(hold.addOrStack(EconomyItems.spec("EL_FE"), 1));
        assertEquals(2, hold.getItemAt(0, 0).count);
    }

    @Test
    void firstEmptySlotSkipsOccupiedOnes() {
        put("EL_FE", 1, 0, 0);

        assertArrayEquals(new int[]{1, 0}, hold.findFirstEmptySlot());
    }

    @Test
    void itemsAreFoundByTheirSlot() {
        ShipInventory.CargoItem iron = put("EL_FE", 1, 2, 3);

        assertSame(iron, hold.getItemAt(2, 3));
        assertNull(hold.getItemAt(3, 2));
        assertNull(hold.getItemAt(2, 4));
    }

    @Test
    void removingSomeUnitsKeepsTheStackSelected() {
        ShipInventory.CargoItem iron = put("EL_FE", 5, 0, 0);
        hold.selectedItem = iron;

        hold.removeUnits(iron, 2);

        assertEquals(3, iron.count);
        assertSame(iron, hold.selectedItem);
    }

    @Test
    void removingEveryUnitDropsTheStackAndItsSelection() {
        ShipInventory.CargoItem iron = put("EL_FE", 5, 0, 0);
        hold.selectedItem = iron;

        hold.removeUnits(iron, 9);

        assertTrue(hold.items.isEmpty());
        assertNull(hold.selectedItem);
    }

    @Test
    void removingAnotherStackLeavesTheSelectionAlone() {
        ShipInventory.CargoItem iron = put("EL_FE", 5, 0, 0);
        ShipInventory.CargoItem gold = put("EL_AU", 5, 1, 0);
        hold.selectedItem = gold;

        hold.removeUnits(iron, 5);

        assertEquals(List.of(gold), hold.items);
        assertSame(gold, hold.selectedItem);
    }

    @Test
    void removingNothingChangesNothing() {
        ShipInventory.CargoItem iron = put("EL_FE", 5, 0, 0);

        hold.removeUnits(null, 3);
        hold.removeUnits(iron, 0);
        hold.removeUnits(iron, -4);

        assertEquals(5, iron.count);
    }

    @ParameterizedTest
    @CsvSource({"-1, 1", "0, 1", "3, 3", "10, 9", "99, 9"})
    void splittingTakesAtLeastOneAndLeavesAtLeastOne(int asked, int taken) {
        ShipInventory.CargoItem iron = put("EL_FE", 10, 2, 1);

        ShipInventory.CargoItem split = hold.detachSplit(iron, asked);

        assertEquals(taken, split.count);
        assertEquals(10 - taken, iron.count);
        assertEquals(List.of(iron), hold.items);
    }

    @Test
    void onlyStacksOfTwoOrMoreCanBeSplit() {
        ShipInventory.CargoItem single = put("EL_FE", 1, 0, 0);
        ShipInventory.CargoItem fixed = EconomyItems.put(hold, EconomyItems.custom("CRATE", "JUNK", false), 4, 1, 0);

        assertNull(hold.detachSplit(single, 1));
        assertNull(hold.detachSplit(fixed, 2));
        assertNull(hold.detachSplit(null, 2));
        assertEquals(4, fixed.count);
    }

    @Test
    void aSplitDroppedOnAnEmptySlotBecomesAStackOfItsOwn() {
        ShipInventory.CargoItem iron = put("EL_FE", 10, 0, 0);

        hold.dropSplitItem(hold.detachSplit(iron, 4), iron, 3, 2);

        assertEquals(List.of("EL_FE x6 @0,0", "EL_FE x4 @3,2"), EconomyItems.layout(hold));
        assertSame(hold.getItemAt(3, 2), hold.selectedItem);
    }

    @Test
    void aSplitDroppedOnTheSameItemJoinsThatStack() {
        ShipInventory.CargoItem iron = put("EL_FE", 10, 0, 0);
        ShipInventory.CargoItem other = put("EL_FE", 1, 1, 0);

        hold.dropSplitItem(hold.detachSplit(iron, 4), iron, 1, 0);

        assertEquals(List.of("EL_FE x6 @0,0", "EL_FE x5 @1,0"), EconomyItems.layout(hold));
        assertSame(other, hold.selectedItem);
    }

    @Test
    void aSplitDroppedOnADifferentItemGoesBack() {
        ShipInventory.CargoItem iron = put("EL_FE", 10, 0, 0);
        put("EL_AU", 2, 1, 0);

        hold.dropSplitItem(hold.detachSplit(iron, 4), iron, 1, 0);

        assertEquals(List.of("EL_FE x10 @0,0", "EL_AU x2 @1,0"), EconomyItems.layout(hold));
    }

    @ParameterizedTest
    @CsvSource({"-1, 0", "0, -1", "6, 0", "0, 12"})
    void aSplitDroppedOutsideTheGridGoesBack(int col, int row) {
        ShipInventory.CargoItem iron = put("EL_FE", 10, 0, 0);

        hold.dropSplitItem(hold.detachSplit(iron, 4), iron, col, row);

        assertEquals(List.of("EL_FE x10 @0,0"), EconomyItems.layout(hold));
    }

    @ParameterizedTest
    @CsvSource({"-1, 1", "1, -1", "6, 1", "1, 12", "2, 1"})
    void movingOutsideTheGridOrToItsOwnSlotLeavesAnItemWhereItWas(int col, int row) {
        ShipInventory.CargoItem iron = put("EL_FE", 3, 2, 1);

        hold.moveItemTo(iron, col, row);

        assertEquals(List.of("EL_FE x3 @2,1"), EconomyItems.layout(hold));
    }

    @Test
    void movingStraightDownAColumnWorks() {
        ShipInventory.CargoItem iron = put("EL_FE", 3, 2, 1);

        hold.moveItemTo(iron, 2, 4);

        assertSame(iron, hold.getItemAt(2, 4));
    }

    @Test
    void movingToTheLastSlotWorks() {
        ShipInventory.CargoItem iron = put("EL_FE", 3, 0, 0);

        hold.moveItemTo(iron, ShipInventory.COLS - 1, ShipInventory.ROWS - 1);

        assertSame(iron, hold.getItemAt(5, 11));
    }

    @Test
    void movingOntoTheSameItemJoinsTheStacks() {
        ShipInventory.CargoItem moved = put("EL_FE", 3, 0, 0);
        ShipInventory.CargoItem target = put("EL_FE", 4, 1, 0);
        hold.selectedItem = moved;

        hold.moveItemTo(moved, 1, 0);

        assertEquals(List.of("EL_FE x7 @1,0"), EconomyItems.layout(hold));
        assertSame(target, hold.selectedItem);
    }

    @Test
    void joiningStacksDoesNotStealAnotherSelection() {
        ShipInventory.CargoItem moved = put("EL_FE", 3, 0, 0);
        put("EL_FE", 4, 1, 0);
        ShipInventory.CargoItem gold = put("EL_AU", 1, 2, 0);
        hold.selectedItem = gold;

        hold.moveItemTo(moved, 1, 0);

        assertSame(gold, hold.selectedItem);
    }

    @Test
    void movingOntoADifferentItemSwapsThem() {
        ShipInventory.CargoItem iron = put("EL_FE", 3, 0, 0);
        put("EL_AU", 4, 2, 5);

        hold.moveItemTo(iron, 2, 5);

        assertEquals(List.of("EL_FE x3 @2,5", "EL_AU x4 @0,0"), EconomyItems.layout(hold));
    }

    @Test
    void twoItemsThatDoNotStackSwapRatherThanJoin() {
        ShipInventory.ItemSpec relic = EconomyItems.custom("RELIC", "JUNK", false);
        ShipInventory.CargoItem first = EconomyItems.put(hold, relic, 1, 0, 0);
        EconomyItems.put(hold, relic, 1, 1, 0);

        hold.moveItemTo(first, 1, 0);

        assertEquals(List.of("RELIC x1 @1,0", "RELIC x1 @0,0"), EconomyItems.layout(hold));
    }
}
