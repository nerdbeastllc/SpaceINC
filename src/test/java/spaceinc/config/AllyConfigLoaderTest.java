package spaceinc.config;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shipped allies.yaml: every station owner has a warship, and the freighter flies unarmed. */
class AllyConfigLoaderTest {
    private final AllyRules rules = AllyConfigLoader.load("/config/allies.yaml");

    @Test
    void everyStationOwnerHasAnArmedHull() {
        for (String owner : Set.of("FEDERATION", "ORBIS", "KESSLER_VANCE", "HOLDOUTS")) {
            AllyRules.Hull hull = rules.hull(owner);
            assertNotNull(hull.gun(), owner);
            assertNotNull(hull.weapon(), owner);
            assertTrue(hull.speed() > 0f, owner);
        }
    }

    @Test
    void theFreighterIsSlowAndUnarmed() {
        AllyRules.Hull freighter = rules.hull(AllyRules.FREIGHTER);

        assertNull(freighter.gun());
        assertTrue(freighter.speed() < rules.hull("FEDERATION").speed());
    }

    @Test
    void escortsAreOfferedOnlyByFactionsWithAFee() {
        assertTrue(rules.escorts().offeredBy("FEDERATION"));
        assertTrue(rules.escorts().offeredBy("HOLDOUTS"));
        assertFalse(rules.escorts().offeredBy("SCAVENGERS"));
        assertTrue(rules.escorts().alliedShare() < 1.0);
    }

    @Test
    void theMilitiaDefendsTauCetiFasterForAllies() {
        assertEquals("TAU_CETI", rules.militia().systemId());
        assertEquals("HOLDOUTS", rules.militia().faction());
        assertTrue(rules.militia().alliedSeconds() < rules.militia().seconds());
    }

    @Test
    void convoyRangesRunLowToHigh() {
        AllyRules.Convoys convoys = rules.convoys();

        assertTrue(convoys.everyMinutes()[0] <= convoys.everyMinutes()[1]);
        assertTrue(convoys.ships()[0] <= convoys.ships()[1]);
        assertFalse(convoys.raid().isEmpty());
    }
}
