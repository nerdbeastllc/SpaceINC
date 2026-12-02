package spaceinc.ui.hud;

import spaceinc.combat.defence.StructureDamageTest;
import spaceinc.combat.defence.StructureDefenseTest;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.items.ShipInventory;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.WindowRect;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BatteryPanelTest {
    private static final ModSpec GUN = StructureDefenseTest.AUTOCANNON;
    private final GameState s = TestGames.sol();
    private PlayerStructure battery;

    @BeforeEach
    void selectABatteryBesideTheShip() {
        battery = StructureDamageTest.built(s, StructureType.WEAPON_BATTERY, new Vector3f(s.ship.position).add(5f, 0f, 0f));
        s.selectedTarget = TargetInfo.forStructure(battery);
    }

    private ShipInventory.CargoItem carry(String itemId) {
        s.ship.inventory.addOrStack(ItemCatalog.get().items.get(itemId), 1);
        return s.ship.inventory.items.stream().filter(i -> i.id.equals(itemId)).findFirst().orElseThrow();
    }

    private boolean dropOnSlot(ShipInventory.CargoItem item, int index) {
        WindowRect slot = BatteryPanel.slot(s, index);
        return BatteryPanel.drop(s, s.ship.inventory, item, slot.x() + 5f, slot.y() + 5f);
    }

    private int carried(String itemId) {
        return s.ship.inventory.items.stream().filter(i -> i.id.equals(itemId)).mapToInt(i -> i.count).sum();
    }

    @Test
    void itShowsOnlyForAFinishedBattery() {
        assertSame(battery, BatteryPanel.shown(s));
        s.selectedTarget = TargetInfo.forStructure(StructureDamageTest.built(s, StructureType.STORAGE_DEPOT, new Vector3f()));
        assertNull(BatteryPanel.shown(s));
        battery.proto = true;
        s.selectedTarget = TargetInfo.forStructure(battery);
        assertNull(BatteryPanel.shown(s));
    }

    @Test
    void aWeaponDroppedOnASlotIsFitted() {
        int before = carried(GUN.item().id);
        ShipInventory.CargoItem item = carry(GUN.item().id);

        assertTrue(dropOnSlot(item, 2));

        assertSame(GUN, battery.guns.get(ModSlotType.WEAPON, 2));
        assertEquals(before, carried(GUN.item().id));
    }

    @Test
    void aWeaponDroppedBesideTheSlotsTakesTheFirstFreeOne() {
        battery.guns.fit(ModSlotType.WEAPON, 0, GUN);
        WindowRect panel = BatteryPanel.bounds(s);

        BatteryPanel.drop(s, s.ship.inventory, carry(GUN.item().id), panel.x() + 500f, panel.y() + 90f);

        assertSame(GUN, battery.guns.get(ModSlotType.WEAPON, 1));
    }

    @Test
    void onlyWeaponsFit() {
        dropOnSlot(carry("SUB_HULL_PLATE"), 0);

        assertNull(battery.guns.get(ModSlotType.WEAPON, 0));
        assertEquals("ONLY WEAPON MODS CAN BE FITTED TO A BATTERY", s.statusMsg);
    }

    @Test
    void theShipMustBeAlongside() {
        battery.position.add(100f, 0f, 0f);

        dropOnSlot(carry(GUN.item().id), 0);

        assertNull(battery.guns.get(ModSlotType.WEAPON, 0));
        assertTrue(s.statusMsg.startsWith("FLY WITHIN"), s.statusMsg);
    }

    @Test
    void clickingAGunTakesItOffIntoTheCargo() {
        battery.guns.fit(ModSlotType.WEAPON, 3, GUN);
        int before = carried(GUN.item().id);
        WindowRect slot = BatteryPanel.slot(s, 3);

        assertTrue(BatteryPanel.click(s, slot.x() + 5f, slot.y() + 5f));

        assertNull(battery.guns.get(ModSlotType.WEAPON, 3));
        assertEquals(before + 1, carried(GUN.item().id));
    }

    @Test
    void aDropElsewhereIsNotThePanels() {
        assertFalse(BatteryPanel.drop(s, s.ship.inventory, carry(GUN.item().id), 5f, 5f));
    }

    @Test
    void theHeadingCountsGunsAndDamage() {
        battery.guns.fit(ModSlotType.WEAPON, 0, GUN);

        assertEquals(String.format("BATTERY GUNS 1/4  //  %.0f DPS  //  75%% ACCURACY", 18 * 3.8),
            BatteryPanel.heading(battery));
    }
}
