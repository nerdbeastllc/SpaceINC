package spaceinc.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefenceRulesTest {
    private static final DefenceConfigLoader.Known KNOWN = new DefenceConfigLoader.Known(
        Set.of("CARRIER"), Set.of("MOD_RAILGUN"), Set.of("SLUG"), Set.of("VOID"));
    private static final String DEFENCE = """
        defence:
          pointDefence: { most: 0.7, hulls: { CARRIER: 0.35 } }
          ammunition: { enabled: true, rounds: { MOD_RAILGUN: SLUG } }
          distress: { everyMinutes: 35, answerMinutes: 3, warningSeconds: 20, fightSeconds: 120 }
          adaptive: { faction: VOID, escapesPerInterceptor: 2, most: 3, decayPerHour: 1 }
        """;

    private static DefenceRules read(String text) {
        return DefenceConfigLoader.read(EconomyYaml.section(text).block("defence"), KNOWN);
    }

    @Test
    void readsTheDefenceBlock() {
        DefenceRules rules = read(DEFENCE);

        assertEquals(List.of(0.7, 0.35, 0.0, "SLUG", 35.0, true, "VOID", 3),
            List.of(rules.pointDefence().most(), rules.pointDefence().ofHull("CARRIER"), rules.pointDefence().ofHull("SKIFF"),
                rules.ammunition().roundFor("MOD_RAILGUN"), rules.distress().everyMinutes(), rules.distress().isOn(),
                rules.adaptive().faction(), rules.adaptive().most()));
    }

    @Test
    void theGameShipsWithoutAmmunitionAndWithDistressCalls() {
        DefenceRules rules = DefenceRules.get();

        assertFalse(rules.ammunition().enabled());
        assertNull(rules.ammunition().roundFor("MOD_RAILGUN"));
        assertTrue(rules.distress().isOn());
        assertEquals("VOID", rules.adaptive().faction());
    }

    @Test
    void ammunitionSwitchedOffSpendsNothingWhateverItsRounds() {
        DefenceRules.Ammunition off = new DefenceRules.Ammunition(false, Map.of("MOD_RAILGUN", "SLUG"));

        assertNull(off.roundFor("MOD_RAILGUN"));
    }

    @ParameterizedTest
    @CsvSource({
        "'CARRIER: 0.35', 'DREADNOUGHT: 0.35'",
        "'most: 0.7', 'most: 1.5'",
        "'MOD_RAILGUN: SLUG', 'MOD_LASER: SLUG'",
        "'MOD_RAILGUN: SLUG', 'MOD_RAILGUN: SHELL'",
        "'everyMinutes: 35', 'everyMinutes: -1'",
        "'faction: VOID', 'faction: PIRATES'",
    })
    void mistakesAreRejected(String good, String bad) {
        assertThrows(IllegalStateException.class, () -> read(DEFENCE.replace(good, bad)));
    }

    @Test
    void noDistressCallsWhenTheyComeEveryZeroMinutes() {
        assertFalse(read(DEFENCE.replace("everyMinutes: 35", "everyMinutes: 0")).distress().isOn());
    }

    @ParameterizedTest
    @CsvSource({ "VOID, 0, 0", "VOID, 1.9, 0", "VOID, 4, 2", "VOID, 50, 3", "'', 50, 0" })
    void escapesEarnInterceptorsUpToTheMost(String faction, double escapes, int interceptors) {
        DefenceRules.Adaptive adaptive = new DefenceRules.Adaptive(faction, 2.0, 3, 1.0);

        assertEquals(interceptors, adaptive.interceptors(escapes));
    }
}
