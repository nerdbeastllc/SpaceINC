package spaceinc.config;

import spaceinc.combat.Hitpoints;
import spaceinc.structures.StructureType;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StructureCombatConfigLoaderTest {
    private static final Set<String> ITEMS = Set.of("SUB_REPAIR_KIT", "SUB_HULL_PLATE");
    private static final String BLOCK = """
        structureCombat:
          hulls: { PLAYER_STATION: [0, 8000], ORBITAL_FACTORY: [0, 5000], STORAGE_DEPOT: [0, 5000],
                   WEAPON_BATTERY: [0, 3000], SHIELD_ARRAY: [6000, 2000], SURFACE_MINE: [0, 3000],
                   GAS_HARVESTER: [0, 3000], SETTLEMENT: [0, 6000], JUMP_GATE: [0, 12000] }
          weaponSlots: 4
          accuracy: 0.75
          shieldRegen: 40
          shieldRadius: 60
          repairShare: 0.25
          stolenShare: 0.2
          repairKit: { item: SUB_REPAIR_KIT, hull: 150, seconds: 10 }
        """;

    private static StructureCombatRules read(String text) {
        return StructureCombatConfigLoader.read(EconomyYaml.section(text).block("structureCombat"), ITEMS);
    }

    @Test
    void readsEveryFigure() {
        StructureCombatRules rules = read(BLOCK);

        assertEquals(new Hitpoints.Capacity(6000, 2000), rules.of(StructureType.SHIELD_ARRAY));
        assertEquals(new Hitpoints.Capacity(0, 8000), rules.of(StructureType.PLAYER_STATION));
        assertEquals(new StructureCombatRules.Battery(4, 0.75), rules.battery());
        assertEquals(new StructureCombatRules.ShieldArray(40, 60), rules.array());
        assertEquals(new StructureCombatRules.Losses(0.25, 0.2), rules.losses());
        assertEquals(new StructureCombatRules.RepairKit("SUB_REPAIR_KIT", 150, 10), rules.repairKit());
    }

    @Test
    void theGameConfigMatchesTheBuiltInDefaults() {
        assertEquals(StructureCombatRules.DEFAULT, StructureCombatRules.get());
    }

    @Test
    void aKitThatIsNotAnItemIsRejected() {
        String message = assertThrows(IllegalStateException.class,
            () -> read(BLOCK.replace("item: SUB_REPAIR_KIT", "item: SUB_NOTHING"))).getMessage();
        assertTrue(message.contains("item"), message);
    }

    @Test
    void aStructureWithNoHullIsRejected() {
        assertThrows(IllegalStateException.class, () -> read(BLOCK.replace("STORAGE_DEPOT: [0, 5000]", "STORAGE_DEPOT: [0, 0]")));
    }

    @Test
    void tooManyWeaponSlotsAreRejected() {
        assertThrows(IllegalStateException.class, () -> read(BLOCK.replace("weaponSlots: 4", "weaponSlots: 7")));
    }

    @Test
    void aShareAboveOneIsRejected() {
        assertThrows(IllegalStateException.class, () -> read(BLOCK.replace("stolenShare: 0.2", "stolenShare: 1.5")));
    }

    @Test
    void aKitThatMendsNothingIsRejected() {
        assertThrows(IllegalStateException.class, () -> read(BLOCK.replace("hull: 150", "hull: 0")));
    }
}
