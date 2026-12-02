package spaceinc;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThreatConfigLoaderTest {
    private static final Set<String> HULLS = Set.of("SKIFF", "RAIDER");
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
            SKIFF:  { cost: 10, heat: 3 }
            RAIDER: { cost: 30, heat: 6 }
          tiers:
            - { base: 20,  cap: 40,  gapMinutes: 6,   events: { SIGHTING: 30, HARASSMENT: 70 } }
            - { base: 45,  cap: 90,  gapMinutes: 4,   events: { SIGHTING: 15, HARASSMENT: 45, RAID: 40 } }
            - { base: 90,  cap: 180, gapMinutes: 3,   events: { HARASSMENT: 30, RAID: 70 } }
            - { base: 160, cap: 320, gapMinutes: 2.5, events: { RAID: 100 } }
            - { base: 260, cap: 520, gapMinutes: 2,   events: { RAID: 100 } }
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
            () -> ThreatConfigLoader.read(EconomyYaml.section(BLOCK).block("threat"), Set.of("SKIFF", "RAIDER", "GUNBOAT"),
                WEAPONS)).getMessage();
        assertTrue(message.contains("GUNBOAT"), message);
    }

    @Test
    void anUnknownEventIsRejected() {
        assertThrows(IllegalStateException.class, () -> read(BLOCK.replace("RAID: 100 } }\n  patrol",
            "AMBUSH: 100 } }\n  patrol")));
    }

    @Test
    void aCapBelowTheBaseIsRejected() {
        assertThrows(IllegalStateException.class, () -> read(BLOCK.replace("base: 20,  cap: 40", "base: 20,  cap: 10")));
    }

    @Test
    void everyTierIsNeeded() {
        assertThrows(IllegalStateException.class,
            () -> read(BLOCK.replace("    - { base: 260, cap: 520, gapMinutes: 2,   events: { RAID: 100 } }\n", "")));
    }

    @Test
    void anUnknownStructureIsRejected() {
        assertThrows(IllegalStateException.class, () -> read(BLOCK.replace("STORAGE_DEPOT: 5", "MOON_BASE: 5")));
    }
}
