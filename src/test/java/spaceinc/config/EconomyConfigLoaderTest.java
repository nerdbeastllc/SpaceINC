package spaceinc.config;

import spaceinc.items.ElementRarity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EconomyConfigLoaderTest {
    private static EconomyRules read(String text) {
        return EconomyConfigLoader.read(EconomyYaml.section(text).block("economy"));
    }

    @Test
    void readsTheStartingCredits() {
        assertEquals(5, read(EconomyYaml.REQUIRED).startingCredits());
    }

    @Test
    void readsHowDemandBehavesWithTheRecoveryInSeconds() {
        assertEquals(new EconomyRules.Demand(0.5, 100.0, 120.0), read(EconomyYaml.REQUIRED).demand());
    }

    @Test
    void readsWhatARefineryCanDo() {
        Map<ElementRarity, Double> yields = Map.of(
            ElementRarity.COMMON, 1.0, ElementRarity.UNCOMMON, 0.5, ElementRarity.RARE, 0.25);

        assertEquals(new EconomyRules.Refining(2, 3, yields), read(EconomyYaml.REQUIRED).refining());
    }

    @Test
    void theGameItselfStartsWithTheIntendedRules() {
        EconomyRules rules = ItemCatalog.get().economy;

        assertEquals(2000, rules.startingCredits());
        assertEquals(new EconomyRules.Demand(0.30, 20000.0, 900.0), rules.demand());
        assertEquals(2, rules.refining().feePerOre());
    }

    @ParameterizedTest(name = "{2}")
    @CsvSource(delimiter = '|', textBlock = """
        startingCredits: 5     | startingCredits: -1    | startingCredits must be a whole number of at least 0
        floor: 0.5             | floor: 0               | demand.floor must be a number above 0
        floor: 0.5             | floor: 1.01            | demand.floor must be at most 1
        depthCredits: 100      | depthCredits: 0        | demand.depthCredits must be a number above 0
        recoveryMinutes: 2     | recoveryMinutes: soon  | demand.recoveryMinutes must be a number above 0
        maxRefineries: 2       | maxRefineries: -1      | refinery.maxRefineries must be a whole number of at least 0
        feePerOre: 3           | feePerOre: 0.5         | refinery.feePerOre must be a whole number of at least 0
        RARE: 0.25             | RARE: 2                | rarityYield.RARE must be at most 1
        , RARE: 0.25           | , SPARE: 0.25          | rarityYield.RARE is missing
        demand: {              | supply: {              | economy.demand is missing
        """)
    void aMistakeIsRefused(String from, String to, String complaint) {
        String text = EconomyYaml.change(EconomyYaml.REQUIRED, from, to);

        String message = assertThrows(IllegalStateException.class, () -> read(text)).getMessage();

        assertTrue(message.contains(complaint), message);
    }

    @Test
    void sharesOfExactlyOneAreAllowed() {
        String text = EconomyYaml.change(EconomyYaml.REQUIRED, "floor: 0.5", "floor: 1");

        assertEquals(1.0, read(text).demand().floor());
    }
}
