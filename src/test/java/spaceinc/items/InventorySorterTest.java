package spaceinc.items;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InventorySorterTest {
    /** The messy hold of {@link #jumble} once tidied: by kind, then name, from the top left. */
    private static final List<String> TIDY = List.of(
        "DRONE_MINING x1 @0,0", "EL_H x6 @1,0", "EL_FE x2 @2,0", "EL_O x10 @3,0", "ORE_BAUXITE x2 @4,0",
        "ORE_HEMATITE x7 @5,0", "SUB_HULL_PLATE x3 @0,1", "MOD_PULSE_LASER x1 @1,1",
        "MOD_SHIELD_GEN_1 x1 @2,1", "MOD_AFTERBURNER x1 @3,1", "MOD_ORE_SCANNER x1 @4,1",
        "BP_HULL_PLATE x1 @5,1", "MYSTERY x1 @0,2");

    private ShipInventory hold;

    @BeforeEach
    void jumble() {
        hold = EconomyItems.bigHold();
        EconomyItems.put(hold, EconomyItems.custom("MYSTERY", "UNHEARD_OF", true), 1, 0, 0);
        put("MOD_ORE_SCANNER", 1, 5, 10);
        put("MOD_AFTERBURNER", 1, 4, 10);
        put("MOD_SHIELD_GEN_1", 1, 3, 10);
        put("MOD_PULSE_LASER", 1, 5, 11);
        put("EL_O", 5, 3, 4);
        put("ORE_HEMATITE", 7, 0, 7);
        put("EL_FE", 2, 2, 0);
        put("BP_HULL_PLATE", 1, 1, 1);
        put("EL_O", 4, 4, 9);
        put("DRONE_MINING", 1, 5, 2);
        put("SUB_HULL_PLATE", 3, 0, 3);
        put("EL_H", 6, 1, 5);
        put("ORE_BAUXITE", 2, 3, 6);
        put("EL_O", 1, 0, 11);
        hold.scrollRow = 5;
    }

    private ShipInventory.CargoItem put(String id, int count, int col, int row) {
        return EconomyItems.put(hold, id, count, col, row);
    }

    @Test
    void joinsStacksAndLinesThemUpByKindThenName() {
        InventorySorter.sort(hold);

        assertEquals(TIDY, EconomyItems.layout(hold));
        assertEquals(0, hold.scrollRow);
    }

    @Test
    void returnsTheStacksThatWereJoinedAway() {
        ShipInventory.CargoItem second = hold.getItemAt(4, 9);
        ShipInventory.CargoItem third = hold.getItemAt(0, 11);

        List<ShipInventory.CargoItem> joined = InventorySorter.sort(hold);

        assertEquals(List.of(second, third), joined);
    }

    @Test
    void selectionFollowsAStackIntoTheOneItJoined() {
        ShipInventory.CargoItem first = hold.getItemAt(3, 4);
        hold.selectedItem = hold.getItemAt(0, 11);

        InventorySorter.sort(hold);

        assertSame(first, hold.selectedItem);
    }

    @Test
    void selectionStaysOnAStackThatSurvives() {
        ShipInventory.CargoItem ore = hold.getItemAt(0, 7);
        hold.selectedItem = ore;

        InventorySorter.sort(hold);

        assertSame(ore, hold.selectedItem);
    }

    @Test
    void sortingATidyHoldChangesNothing() {
        InventorySorter.sort(hold);

        List<ShipInventory.CargoItem> joined = InventorySorter.sort(hold);

        assertTrue(joined.isEmpty());
        assertEquals(TIDY, EconomyItems.layout(hold));
    }

    @Test
    void itemsThatDoNotStackStayApart() {
        ShipInventory relics = EconomyItems.emptyHold();
        ShipInventory.ItemSpec relic = EconomyItems.custom("RELIC", "JUNK", false);
        EconomyItems.put(relics, relic, 1, 3, 3);
        EconomyItems.put(relics, relic, 1, 4, 4);

        InventorySorter.sort(relics);

        assertEquals(List.of("RELIC x1 @0,0", "RELIC x1 @1,0"), EconomyItems.layout(relics));
    }

    @Test
    void anEmptyHoldStaysEmpty() {
        ShipInventory empty = EconomyItems.emptyHold();

        assertTrue(InventorySorter.sort(empty).isEmpty());
        assertTrue(empty.items.isEmpty());
        assertNull(empty.selectedItem);
    }

    @Test
    void aCompletelyFullGridKeepsOneStackInEverySlot() {
        ShipInventory full = EconomyItems.bigHold();
        EconomyItems.fillSlots(full);

        InventorySorter.sort(full);

        long slots = full.items.stream().map(i -> i.gridCol + "," + i.gridRow).distinct().count();
        assertEquals(ShipInventory.COLS * ShipInventory.ROWS, slots);
        assertNull(full.findFirstEmptySlot());
    }
}
