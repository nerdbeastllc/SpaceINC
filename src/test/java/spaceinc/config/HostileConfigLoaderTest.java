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

class HostileConfigLoaderTest {
    private static final Set<String> WEAPONS = Set.of("MOD_AUTOCANNON", "MOD_PULSE_LASER");
    private static final String PROFILE =
        "    - { reaction: 1.0, accuracy: 0.6, damageShare: 0.5, fleeAt: 0.5, holdRange: 0.0, attacksShip: WHEN_SHOT, squad: [1, 2], raiders: 0 }\n";
    private static final String HOSTILES = """
        hostiles:
          faction: "PIRATES"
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
          profiles:
        """ + PROFILE.repeat(5);

    private static HostileRules read(String text) {
        return HostileConfigLoader.read(EconomyYaml.section(text).block("hostiles"), WEAPONS);
    }

    @Test
    void readsTheTimings() {
        HostileRules rules = read(HOSTILES);

        assertEquals("PIRATES", rules.faction());
        assertEquals(new HostileRules.Calm(30.0, 10.0, 4.0, 60.0), rules.timing().calm());
        assertEquals(40.0, rules.timing().calm().sightingsEnd());
        assertEquals(9.0, rules.timing().encounterMinutes(2));
        assertEquals(10.0, rules.timing().encounterMinutes(0));
        assertEquals(6.0, rules.timing().encounterMinutes(9));
        assertEquals(new HostileRules.Disabled(0.2, 0.3, 45.0), rules.disabled());
    }

    @Test
    void aSystemCanKeepItsOwnWait() {
        String text = HOSTILES.replace("  disabled:", "  systemWaits:\n    SOL: { leastMinutes: 20, mostMinutes: 60 }\n  disabled:");

        HostileRules.Timing timing = read(text).timing();

        assertEquals(new HostileRules.Wait(20.0, 60.0), timing.waitIn("SOL", 1));
        assertEquals(new HostileRules.Wait(10.0, 10.0), timing.waitIn("CENTAURI", 1));
    }

    @Test
    void aSystemsLeastWaitMayNotPassItsMost() {
        String text = HOSTILES.replace("  disabled:", "  systemWaits:\n    SOL: { leastMinutes: 70, mostMinutes: 60 }\n  disabled:");

        String message = assertThrows(IllegalStateException.class, () -> read(text)).getMessage();

        assertTrue(message.contains("SOL.leastMinutes"), message);
    }

    @Test
    void solWaitsTwentyMinutesToAnHourInTheGameConfig() {
        assertEquals(new HostileRules.Wait(20.0, 60.0), HostileRules.get().timing().waitIn("SOL", 1));
    }

    @Test
    void readsTheHulls() {
        HostileRules.HullSpec skiff = read(HOSTILES).hull("SKIFF");

        assertEquals(new Hitpoints.Capacity(0.0, 300.0), skiff.build().capacity());
        assertEquals(26f, skiff.build().speed());
        assertEquals(List.of("MOD_AUTOCANNON"), skiff.weapons());
        assertEquals(new HostileRules.Loot(15, 400), skiff.loot());
    }

    @Test
    void readsAProfileForEachTier() {
        HostileRules rules = read(HOSTILES);

        assertEquals(5, rules.profiles().size());
        HostileRules.AiProfile first = rules.profile(1);
        assertEquals(1.0, first.reactionSeconds());
        assertEquals(new HostileRules.Aim(0.6, 0.5), first.aim());
        assertEquals(HostileRules.ShipRule.WHEN_SHOT, first.temper().shipRule());
        assertEquals(new HostileRules.Squad(1, 2, 0), first.squad());
    }

    @Test
    void theGameConfigHasSkiffsAndRaiders() {
        HostileRules rules = HostileRules.get();

        assertTrue(rules.hulls().containsKey("SKIFF"));
        assertTrue(rules.hulls().containsKey("RAIDER"));
        assertEquals(HostileRules.ShipRule.ALWAYS, rules.profile(5).temper().shipRule());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        firstContactMinutes: 60          | firstContactMinutes: 20          | firstContactMinutes
        encounterMinutes: [10, 9, 8, 7, 6] | encounterMinutes: [10, 9, 8]   | encounterMinutes
        creditsShare: 0.2                | creditsShare: 1.5                | creditsShare
        weapons: [MOD_AUTOCANNON]        | weapons: [MOD_LANCE]             | weapons
        attacksShip: WHEN_SHOT, squad: [1, 2] | attacksShip: SOMETIMES, squad: [1, 2] | attacksShip
        squad: [1, 2]                    | squad: [3, 2]                    | squad
        fleeAt: 0.5                      | fleeAt: 1.5                      | fleeAt
        """)
    void mistakesAreRejected(String from, String to, String key) {
        String text = HOSTILES.replace(from, to);

        String message = assertThrows(IllegalStateException.class, () -> read(text)).getMessage();

        assertTrue(message.contains(key), message);
    }

    @Test
    void eachTierNeedsAProfile() {
        String text = HOSTILES.replace(PROFILE.repeat(5), PROFILE.repeat(4));

        assertThrows(IllegalStateException.class, () -> read(text));
    }
}
