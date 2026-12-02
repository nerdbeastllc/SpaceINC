package spaceinc.config;

import spaceinc.combat.weapons.DamageType;
import spaceinc.world.GalaxyMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatConfigLoaderTest {
    private static final String COMBAT = """
        combat:
          shieldRegenDelay: 3.5
          repairCreditsPerHp: 4
          damage:
            ENERGY:    [1.5, 0.5]
            KINETIC:   [0.5, 1.5]
            EXPLOSIVE: [1.0, 1.0]
          lockSeconds: 1.5
          accuracy: 0.8
          wreckMinutes: 12
          tierLabels: [SAFE, RISKY, DEADLY]
          systemTiers:
            SOL: 1
            RIGEL: 3
        """;

    private static CombatRules read(String text) {
        return CombatConfigLoader.read(EconomyYaml.section(text).block("combat"));
    }

    @Test
    void readsTheTimingsAndRepairPrice() {
        CombatRules rules = read(COMBAT);

        assertEquals(3.5, rules.shieldRegenDelay());
        assertEquals(4.0, rules.repairCreditsPerHp());
    }

    @Test
    void readsHowTargetsAreLockedAndHitAndHowLongWrecksStay() {
        assertEquals(new CombatRules.Engagement(1.5, 0.8, 12.0), read(COMBAT).engagement());
    }

    @Test
    void lockingAimingAndWrecksFallBackToTheirDefaults() {
        String text = COMBAT.replace("  lockSeconds: 1.5\n  accuracy: 0.8\n  wreckMinutes: 12\n", "");

        assertEquals(CombatRules.Engagement.DEFAULT, read(text).engagement());
    }

    @Test
    void readsHowHardEachDamageTypeHits() {
        CombatRules rules = read(COMBAT);

        assertEquals(new CombatRules.Multipliers(1.5, 0.5), rules.multipliers(DamageType.ENERGY));
        assertEquals(new CombatRules.Multipliers(0.5, 1.5), rules.multipliers(DamageType.KINETIC));
        assertEquals(new CombatRules.Multipliers(1.0, 1.0), rules.multipliers(DamageType.EXPLOSIVE));
    }

    @Test
    void readsTheTierNamesAndTheSystemsTiers() {
        CombatRules rules = read(COMBAT);

        assertEquals(List.of("SAFE", "RISKY", "DEADLY"), rules.tierLabels());
        assertEquals(Map.of("SOL", 1, "RIGEL", 3), rules.systemTiers());
    }

    @ParameterizedTest(name = "{2}")
    @CsvSource(delimiter = '|', textBlock = """
        shieldRegenDelay: 3.5   | shieldRegenDelay: 0     | shieldRegenDelay must be a number above 0
        repairCreditsPerHp: 4   | repairCreditsPerHp: -1  | repairCreditsPerHp must be a number above 0
        ENERGY:    [1.5, 0.5]   | ENERGY: [1.5]           | damage.ENERGY must list 2 numbers
        ENERGY:    [1.5, 0.5]   | ENERGY: [0, 0.5]        | damage.ENERGY must list two numbers above 0
        EXPLOSIVE: [1.0, 1.0]   | FIRE: [1.0, 1.0]        | damage.EXPLOSIVE is missing
        accuracy: 0.8           | accuracy: 1.2          | accuracy must be above 0 and at most 1
        lockSeconds: 1.5        | lockSeconds: 0         | lockSeconds must be a number above 0
        wreckMinutes: 12        | wreckMinutes: -2       | wreckMinutes must be a number above 0
        RIGEL: 3                | RIGEL: 4                | systemTiers.RIGEL must be at most 3
        RIGEL: 3                | RIGEL: 0                | systemTiers.RIGEL must be a whole number of at least 1
        tierLabels: [SAFE, RISKY, DEADLY] | tierLabels: [] | tierLabels must name at least one tier
        """)
    void rejectsAMistake(String from, String to, String problem) {
        String text = EconomyYaml.change(COMBAT, from, to);

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> read(text));
        assertTrue(e.getMessage().contains(problem), e.getMessage());
    }

    @Test
    void theGameGivesEverySystemOnTheMapATier() {
        CombatRules rules = CombatRules.get();

        for (GalaxyMap.SystemNode node : new GalaxyMap().systems) {
            assertTrue(rules.systemTiers().containsKey(node.id), node.id + " has no tier");
        }
    }

    @Test
    void theGameKeepsTheCoreSafeAndTheFarFrontierLawless() {
        CombatRules rules = CombatRules.get();
        GalaxyMap map = new GalaxyMap();

        for (GalaxyMap.SystemNode node : map.systems) {
            if (node.isCoreFederation) assertEquals(1, rules.tierOf(node), node.id);
            else assertTrue(rules.tierOf(node) >= 2, node.id);
        }
        assertEquals(5, rules.tierOf(map.findById("WR104")));
        assertEquals("LAWLESS", rules.tierLabel(5));
    }

    @Test
    void theGameHasLasersStrongAgainstShieldsAndCannonsAgainstHulls() {
        CombatRules rules = CombatRules.get();

        assertTrue(rules.multipliers(DamageType.ENERGY).shield() > rules.multipliers(DamageType.ENERGY).hull());
        assertTrue(rules.multipliers(DamageType.KINETIC).hull() > rules.multipliers(DamageType.KINETIC).shield());
    }
}
