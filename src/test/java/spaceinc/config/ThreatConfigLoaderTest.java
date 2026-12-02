package spaceinc.config;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThreatConfigLoaderTest {
    private static final Set<String> HULLS =
        Set.of("SKIFF", "RAIDER", "GUNBOAT", "BOMBER", "INTERCEPTOR", "CARRIER", "WARLORD", "DRONE");
    private static final Set<String> WEAPONS = Set.of("MOD_AUTOCANNON");
    private static final String BLOCK = """
        threat:
          rampHours: 6
          raidWarningSeconds: 90
          jitter: 0.3
          wealth: { weight: 0.25, per: 1000000, max: 1.5 }
          heat:
            perOreUnit: 0.02
            factoryPerMinute: 0.5
            perDelivery: 0.1
            decayPerHour: 10
            floor: { PLAYER_STATION: 10, ORBITAL_FACTORY: 8, STORAGE_DEPOT: 5 }
            floorCap: 40
          hulls:
            SKIFF:       { cost: 10,  heat: 3 }
            RAIDER:      { cost: 30,  heat: 6 }
            GUNBOAT:     { cost: 40,  heat: 8 }
            BOMBER:      { cost: 50,  heat: 8 }
            INTERCEPTOR: { cost: 35,  heat: 6 }
            CARRIER:     { cost: 120, heat: 15 }
            WARLORD:     { cost: 300, heat: 25 }
            DRONE:       { cost: 5,   heat: 1 }
          tiers:
            - { base: 20,  cap: 40,  gapMinutes: 6,   events: { SIGHTING: 30, HARASSMENT: 70 } }
            - { base: 45,  cap: 90,  gapMinutes: 4,   events: { SIGHTING: 15, HARASSMENT: 40, RAID: 35, TRIBUTE: 10 } }
            - { base: 90,  cap: 180, gapMinutes: 3,   events: { HARASSMENT: 25, RAID: 45, AMBUSH: 10, TRIBUTE: 10, PATROL: 10 } }
            - { base: 160, cap: 320, gapMinutes: 2.5, events: { RAID: 55, AMBUSH: 20, TRIBUTE: 10, PATROL: 15 } }
            - { base: 260, cap: 520, gapMinutes: 2,   events: { RAID: 60, AMBUSH: 25, PATROL: 15 } }
          patrol:
            responseSeconds: 90
            ships: 2
            speed: 34
            weapon: MOD_AUTOCANNON
            accuracy: 0.8
            damageShare: 0.6
            contractCredits: 20000
            contractHours: 2
        """;

    private static ThreatRules read(String text) {
        return ThreatConfigLoader.read(EconomyYaml.section(text).block("threat"), HULLS, WEAPONS);
    }

    @Test
    void theBlockMatchesTheBuiltInDefaults() {
        assertEquals(ThreatRules.DEFAULT, read(BLOCK));
    }

    @Test
    void theGameConfigMatchesTheBuiltInDefaults() {
        assertEquals(ThreatRules.DEFAULT, ThreatRules.get());
    }

    @Test
    void everyHostileHullNeedsACost() {
        String message = assertThrows(IllegalStateException.class,
            () -> ThreatConfigLoader.read(EconomyYaml.section(BLOCK).block("threat"), Set.of("SKIFF", "RAIDER", "DREADNOUGHT"),
                WEAPONS)).getMessage();
        assertTrue(message.contains("DREADNOUGHT"), message);
    }

    @Test
    void anUnknownEventIsRejected() {
        String message = assertThrows(IllegalStateException.class,
            () -> read(EconomyYaml.change(BLOCK, "PATROL: 15 } }\n  patrol", "HEIST: 15 } }\n  patrol"))).getMessage();
        assertTrue(message.contains("HEIST"), message);
    }

    @Test
    void aCapBelowTheBaseIsRejected() {
        assertThrows(IllegalStateException.class, () -> read(EconomyYaml.change(BLOCK, "base: 20,  cap: 40", "base: 20,  cap: 10")));
    }

    @Test
    void everyTierIsNeeded() {
        String withoutTierFive = EconomyYaml.change(BLOCK,
            "    - { base: 260, cap: 520, gapMinutes: 2,   events: { RAID: 60, AMBUSH: 25, PATROL: 15 } }\n", "");

        assertThrows(IllegalStateException.class, () -> read(withoutTierFive));
    }

    @Test
    void anUnknownStructureIsRejected() {
        assertThrows(IllegalStateException.class, () -> read(EconomyYaml.change(BLOCK, "STORAGE_DEPOT: 5", "MOON_BASE: 5")));
    }
}
