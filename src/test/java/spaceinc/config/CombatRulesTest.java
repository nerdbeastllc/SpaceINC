package spaceinc.config;

import spaceinc.combat.weapons.DamageType;
import spaceinc.world.GalaxyMap;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CombatRulesTest {
    private static final CombatRules RULES = new CombatRules(4.0, 5.0, Map.of(),
        List.of("SAFE", "RISKY", "DEADLY", "WORSE"), Map.of("SOL", 2), CombatRules.Engagement.DEFAULT);

    private static GalaxyMap.SystemNode node(String id, boolean core) {
        return new GalaxyMap.SystemNode(id, id, StarSystem.StarType.G_SOL_YELLOW, core, 0f, 0f, 1L);
    }

    @Test
    void aListedSystemHasItsListedTier() {
        assertEquals(2, RULES.tierOf(node("SOL", true)));
    }

    @Test
    void anUnlistedCoreSystemIsSafe() {
        assertEquals(CombatRules.CORE_TIER, RULES.tierOf(node("NEW_CORE", true)));
    }

    @Test
    void anUnlistedFrontierSystemIsContested() {
        assertEquals(CombatRules.FRONTIER_TIER, RULES.tierOf(node("NEW_FRONTIER", false)));
    }

    @Test
    void anUnlistedFrontierSystemNeverPassesTheLastTier() {
        CombatRules twoTiers = new CombatRules(4.0, 5.0, Map.of(), List.of("SAFE", "RISKY"), Map.of(),
            CombatRules.Engagement.DEFAULT);

        assertEquals(2, twoTiers.tierOf(node("NEW_FRONTIER", false)));
    }

    @ParameterizedTest
    @CsvSource({"1, SAFE", "3, DEADLY", "4, WORSE", "0, SAFE", "9, WORSE"})
    void eachTierHasItsLabelAndOutOfRangeTiersTakeTheNearest(int tier, String label) {
        assertEquals(label, RULES.tierLabel(tier));
    }

    @ParameterizedTest
    @EnumSource(DamageType.class)
    void aDamageTypeWithNoMultipliersHitsEvenly(DamageType type) {
        assertEquals(CombatRules.Multipliers.EVEN, RULES.multipliers(type));
    }

    @ParameterizedTest
    @EnumSource(DamageType.class)
    void theDefaultRulesHitEvenly(DamageType type) {
        assertEquals(CombatRules.Multipliers.EVEN, CombatRules.DEFAULT.multipliers(type));
    }
}
