package spaceinc.config;

import spaceinc.combat.Hitpoints;
import spaceinc.drones.DroneType;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DroneCombatConfigLoaderTest {
    private static final Set<String> WEAPONS = Set.of("MOD_AUTOCANNON", "MOD_PULSE_LASER");
    private static final String BLOCK = """
        droneCombat:
          hulls: { MINING: [0, 200], COMBAT: [200, 500], BUILDER: [0, 250], LOGISTICS: [0, 400] }
          shieldRegen: 20
          destroyedFromTier: 4
          evadeDistance: 40
          safeSeconds: 3
          recoverDistance: 5
          guardRadius: 8
          weapon: MOD_AUTOCANNON
          accuracy: 0.75
          damageShare: 0.45
        """;

    private static DroneCombatRules read(String text) {
        return DroneCombatConfigLoader.read(EconomyYaml.section(text).block("droneCombat"), WEAPONS);
    }

    @Test
    void readsEveryFigure() {
        DroneCombatRules rules = read(BLOCK);

        assertEquals(new Hitpoints.Capacity(200, 500), rules.durability().of(DroneType.Model.COMBAT));
        assertEquals(new Hitpoints.Capacity(0, 200), rules.durability().of(DroneType.Model.MINING));
        assertEquals(4, rules.durability().destroyedFromTier());
        assertEquals(new DroneCombatRules.Ranges(40, 3, 5, 8), rules.ranges());
        assertEquals(new DroneCombatRules.Gun("MOD_AUTOCANNON", 0.75, 0.45), rules.gun());
    }

    @Test
    void theGameConfigMatchesTheBuiltInDefaults() {
        assertEquals(DroneCombatRules.DEFAULT, DroneCombatRules.get());
    }

    @Test
    void aGunThatIsNotAWeaponIsRejected() {
        String message = assertThrows(IllegalStateException.class,
            () -> read(BLOCK.replace("MOD_AUTOCANNON", "MOD_SHIELD_GEN_1"))).getMessage();
        assertTrue(message.contains("weapon"), message);
    }

    @Test
    void aDroneWithNoHullIsRejected() {
        assertThrows(IllegalStateException.class, () -> read(BLOCK.replace("MINING: [0, 200]", "MINING: [0, 0]")));
    }

    @Test
    void aShareAboveOneIsRejected() {
        assertThrows(IllegalStateException.class, () -> read(BLOCK.replace("damageShare: 0.45", "damageShare: 1.5")));
    }
}
