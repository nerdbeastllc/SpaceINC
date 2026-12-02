package spaceinc.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FactionConfigLoaderTest {
    private static final Set<String> WEAPONS = Set.of("MOD_AUTOCANNON");
    private static final String PROFILE =
        "    - { reaction: 1.0, accuracy: 0.6, damageShare: 0.5, fleeAt: 0.5, holdRange: 0.0, attacksShip: WHEN_SHOT, squad: [1, 2], raiders: 0 }\n";
    private static final String HOSTILES = """
        hostiles:
          factions:
            RUST:  { name: "RUST GANG", prefix: "RUST", tiers: [1, 2], tint: [1.0, 0.4, 0.1], hulls: [SKIFF] }
            TOLLS: { name: "TOLL LORDS", tiers: [2, 5], tint: [0.9, 0.1, 0.2], hulls: [SKIFF, SWARM], tribute: true }
          calmMinutes: 30
          sightingMinutes: 10
          sightingEvery: 4
          firstContactMinutes: 60
          frontierFirstMinutes: 2
          graceMinutes: 8
          encounterMinutes: [10, 9, 8, 7, 6]
          disabled: { creditsShare: 0.2, hullAfterTow: 0.3, wreckMinutes: 45 }
          hulls:
            SKIFF: { name: "SKIFF", signature: 2.0, shield: 0, hull: 300, speed: 26, weapons: [MOD_AUTOCANNON], salvage: 15, bounty: 400 }
            SWARM: { name: "SWARM", signature: 1.0, shield: 0, hull: 100, speed: 30, weapons: [MOD_AUTOCANNON], salvage: 0, bounty: 0, role: DRONE }
          profiles:
        """ + PROFILE.repeat(5);

    private static HostileRules read(String text) {
        return HostileConfigLoader.read(EconomyYaml.section(text).block("hostiles"), WEAPONS);
    }

    @Test
    void readsTheFactions() {
        HostileRules rules = read(HOSTILES);
        HostileRules.Faction rust = rules.faction("RUST");
        HostileRules.Faction tolls = rules.faction("TOLLS");

        assertEquals("RUST GANG", rust.name());
        assertEquals("RUST SKIFF", rust.shipName(rules.hull("SKIFF")));
        assertEquals("SKIFF", tolls.shipName(rules.hull("SKIFF")));
        assertFalse(rust.tribute());
        assertTrue(tolls.tribute());
        assertEquals(List.of("RUST GANG"), rules.factionsIn(1).stream().map(HostileRules.Faction::name).toList());
        assertEquals(2, rules.factionsIn(2).size());
        assertEquals("RUST GANG", rules.faction());
    }

    @Test
    void anUnknownFactionIsTheFirst() {
        HostileRules rules = read(HOSTILES);

        assertEquals("RUST", rules.faction("NOBODY").key());
        assertEquals("RUST", rules.faction(null).key());
    }

    @Test
    void aSingleFactionNameFliesEveryTier() {
        String text = EconomyYaml.change(HOSTILES, """
              factions:
                RUST:  { name: "RUST GANG", prefix: "RUST", tiers: [1, 2], tint: [1.0, 0.4, 0.1], hulls: [SKIFF] }
                TOLLS: { name: "TOLL LORDS", tiers: [2, 5], tint: [0.9, 0.1, 0.2], hulls: [SKIFF, SWARM], tribute: true }
            """, "  faction: \"PIRATES\"\n");
        HostileRules rules = read(text);

        assertEquals("PIRATES", rules.faction());
        for (int tier = 1; tier <= 5; tier++) assertEquals(1, rules.factionsIn(tier).size());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "hulls: [SKIFF] }|hulls: [GHOST] }|hulls",
        "tiers: [1, 2]|tiers: [0, 2]|tiers",
        "tiers: [2, 5]|tiers: [4, 6]|tiers",
        "hulls: [SKIFF, SWARM]|hulls: [SWARM]|hulls",
        "tribute: true|tribute: maybe|tribute",
    })
    void aMistakeInTheFactionsIsReported(String from, String to, String key) {
        String text = EconomyYaml.change(HOSTILES, from, to);

        String message = assertThrows(IllegalStateException.class, () -> read(text)).getMessage();

        assertTrue(message.contains(key), message);
    }

    @Test
    void theGameHasThreeFactions() {
        HostileRules rules = HostileRules.get();

        assertEquals(List.of("SCAVENGERS", "SYNDICATE", "VOID"), List.copyOf(rules.factions().keySet()));
        assertEquals("SCAVENGER SKIFF", rules.firstFaction().shipName(rules.hull("SKIFF")));
        assertTrue(rules.faction("SYNDICATE").tribute());
        assertEquals(List.of("VOID"), rules.factionsIn(5).stream().map(HostileRules.Faction::key).toList());
    }
}
