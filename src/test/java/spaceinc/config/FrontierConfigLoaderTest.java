package spaceinc.config;

import spaceinc.combat.Hitpoints;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrontierConfigLoaderTest {
    private static final FrontierConfigLoader.Known KNOWN = new FrontierConfigLoader.Known(
        Set.of("DRONE", "SKIFF"), Set.of("MOD_RAILGUN", "MOD_AUTOCANNON"), Set.of("BP_RAILGUN_MK2"), Set.of("SCAVENGERS"));
    private static final String FRONTIER = """
        frontier:
          tactics: { scrambleKm: 25, shieldRegen: 0.1, regroupShield: 0.3, rejoinShield: 0.7, reinforceAt: 0.5, droneHull: DRONE }
          ambush: { km: [50, 70], arrivalChance: 0.2, fromTier: 3 }
          tribute: { share: 0.1, least: 500, answerSeconds: 45, quietMinutes: 30 }
          outpost:
            fromTier: 4
            shield: 1000
            hull: 2000
            guns: [MOD_RAILGUN]
            accuracy: 0.7
            distanceKm: 200
            guardKm: 100
            bounty: 9000
            salvage: 100
            quietHours: 2
            respawnHours: [1, 2]
          drops:
            modChance: [0.1, 0.2, 0.3, 0.4, 0.5]
            blueprintChance: [0, 0, 0, 0.05, 0.1]
            blueprints: [BP_RAILGUN_MK2]
        """;

    private static FrontierRules read(String text) {
        return FrontierConfigLoader.read(EconomyYaml.section(text).block("frontier"), KNOWN);
    }

    @Test
    void readsTheFrontier() {
        FrontierRules rules = read(FRONTIER);

        assertEquals(25.0, rules.tactics().scrambleKm());
        assertEquals("DRONE", rules.tactics().droneHull());
        assertEquals(50.0, rules.ambush().nearKm());
        assertEquals(70.0, rules.ambush().farKm());
        assertEquals(500, rules.tribute().least());
        assertEquals(new Hitpoints.Capacity(1000.0, 2000.0), rules.outpost().capacity());
        assertEquals(List.of("MOD_RAILGUN"), rules.outpost().guns());
        assertEquals(9000, rules.outpost().loot().bounty());
        assertEquals(List.of(1.0, 2.0), rules.outpost().respawnHours());
        assertEquals(0.5, rules.drops().modChance(5), 1e-6);
        assertEquals(0.05, rules.drops().blueprintChance(4), 1e-6);
        assertEquals(List.of("BP_RAILGUN_MK2"), rules.drops().blueprints());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "droneHull: DRONE|droneHull: GHOST|droneHull",
        "rejoinShield: 0.7|rejoinShield: 0.2|rejoinShield",
        "km: [50, 70]|km: [70, 50]|km",
        "guns: [MOD_RAILGUN]|guns: [MOD_LANCE]|guns",
        "respawnHours: [1, 2]|respawnHours: [0, 2]|respawnHours",
        "modChance: [0.1, 0.2, 0.3, 0.4, 0.5]|modChance: [0.1, 0.2]|modChance",
        "blueprints: [BP_RAILGUN_MK2]|blueprints: [BP_NOTHING]|blueprints",
    })
    void aMistakeInTheFrontierIsReported(String from, String to, String key) {
        String text = EconomyYaml.change(FRONTIER, from, to);

        String message = assertThrows(IllegalStateException.class, () -> read(text)).getMessage();

        assertTrue(message.contains(key), message);
    }

    @Test
    void theGameReadsItsFrontier() {
        FrontierRules rules = FrontierRules.get();

        assertEquals(30.0, rules.tactics().scrambleKm());
        assertEquals(3, rules.outpost().fromTier());
        assertEquals(1000, rules.tribute().least());
        assertEquals(0.0, rules.drops().blueprintChance(1));
        assertEquals(7, rules.drops().blueprints().size());
        for (String blueprint : rules.drops().blueprints()) {
            assertTrue(ItemCatalog.get().items.containsKey(blueprint), blueprint);
        }
    }
}
