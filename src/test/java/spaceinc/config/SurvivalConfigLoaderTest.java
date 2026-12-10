package spaceinc.config;

import spaceinc.ship.ShipTanks;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SurvivalConfigLoaderTest {
    private static final Set<String> ITEMS = Set.of("EL_O", "EL_H", "EL_XE");

    private static SurvivalRules read(String text) {
        return SurvivalConfigLoader.read(EconomyYaml.section(text).block("survival"), ITEMS);
    }

    @ParameterizedTest
    @CsvSource({"OXYGEN, EL_O", "HYDROGEN, EL_H", "XENON, EL_XE"})
    void eachTankHasItsFuel(ShipTanks.Tank tank, String item) {
        assertEquals(item, read(EconomyYaml.REQUIRED).fuelItem(tank));
    }

    @Test
    void readsHowFastTheTanksDrain() {
        assertEquals(new SurvivalRules.Burn(60.0, 100.0, 2.5), read(EconomyYaml.REQUIRED).burn());
    }

    @Test
    void readsTheWarningTheGateRangeAndTheRescue() {
        SurvivalRules rules = read(EconomyYaml.REQUIRED);

        assertEquals(4, rules.lowOxygenUnits());
        assertEquals(new SurvivalRules.Warnings(4, 2, 3, 0, 0.0), rules.warnings());
        assertEquals(12.0f, rules.gateRange());
        assertEquals(new SurvivalRules.Rescue(0.25, Set.of("ORE", "ELEMENT")), rules.rescue());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"creditsShare: 0.25, | '' | 0.0", "creditsShare: 0.25 | creditsShare: 0 | 0.0",
        "creditsShare: 0.25 | creditsShare: 1 | 1.0"})
    void aRescueCostsFromNothingToEverything(String from, String to, double share) {
        String text = EconomyYaml.change(EconomyYaml.REQUIRED, from, to);

        assertEquals(share, read(text).rescue().creditsShare());
    }

    @ParameterizedTest(name = "{2}")
    @CsvSource(delimiter = '|', textBlock = """
        OXYGEN: EL_O              | OXYGEN: EL_AIR           | fuel.OXYGEN names unknown item EL_AIR
        , XENON: EL_XE            | , ARGON: EL_XE           | fuel.XENON is missing
        oxygenTankSeconds: 60     | oxygenTankSeconds: 0     | oxygenTankSeconds must be a number above 0
        hydrogenTankSeconds: 100  | hydrogenTankSeconds: -1  | hydrogenTankSeconds must be a number above 0
        afterburnerRate: 2.5      | afterburnerRate: fast    | afterburnerRate must be a number above 0
        lowOxygenUnits: 4         | lowOxygenUnits: -1       | lowOxygenUnits must be a whole number of at least 0
        lowHydrogenUnits: 3       | lowHydrogenUnits: few    | lowHydrogenUnits must be a whole number of at least 0
        gateRange: 12             | gateRange: 0             | gateRange must be a number above 0
        creditsShare: 0.25        | creditsShare: -0.1       | rescue.creditsShare must be from 0 to 1
        creditsShare: 0.25        | creditsShare: 1.1        | rescue.creditsShare must be from 0 to 1
        forfeits: [ORE, ELEMENT]  | forfeits: ORE            | rescue.forfeits must be a list
        rescue: {                 | tow: {                   | survival.rescue is missing
        """)
    void aMistakeIsRefused(String from, String to, String complaint) {
        String text = EconomyYaml.change(EconomyYaml.REQUIRED, from, to);

        String message = assertThrows(IllegalStateException.class, () -> read(text)).getMessage();

        assertTrue(message.contains(complaint), message);
    }

    @Test
    void theGameItselfUsesOneUnitOfOxygenAMinute() {
        SurvivalRules rules = ItemCatalog.get().survival;

        assertEquals(60.0, rules.burn().oxygenSeconds());
        assertEquals("EL_O", rules.fuelItem(ShipTanks.Tank.OXYGEN));
        assertEquals(new SurvivalRules.Rescue(0.5, Set.of("ORE", "ELEMENT", "SUBCOMPONENT")), rules.rescue());
    }
}
