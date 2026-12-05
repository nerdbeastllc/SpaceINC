package spaceinc.config;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.world.Bodies;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** config/bodies.yaml and config/stations.yaml, as the game reads them. */
class BodyConfigLoaderTest {
    private final BodyRules rules = BodyRules.get();

    @Test
    void everyListedBodyAndSurfaceSiteIsARealPlanetOrMoon() {
        Map<String, GameState> games = new TreeMap<>();
        for (BodyRules.Body body : rules.bodies()) {
            GameState s = games.computeIfAbsent(body.systemId(), TestGames::in);
            assertNotNull(Bodies.find(s.starSystem, body.name()), body.systemId() + "/" + body.name());
        }
        for (DiscoveryRules.Site site : DiscoveryRules.get().sites()) {
            if (site.body() == null) continue;
            GameState s = games.computeIfAbsent(site.systemId(), TestGames::in);
            assertNotNull(Bodies.find(s.starSystem, site.body()), site.id());
        }
    }

    @Test
    void aHabitableWorldPaysMoreThanAnyOther() {
        BodyRules.Survey survey = rules.survey();

        assertTrue(survey.habitablePay() > survey.pay());
        assertEquals(survey.pay(), survey.payFor(BodyRules.Habitability.MARGINAL));
        assertEquals(survey.habitablePay(), survey.payFor(BodyRules.Habitability.HABITABLE));
    }

    @Test
    void anUnlistedBodyFallsBackOnItsCategoryThenOnTheFallback() {
        assertSame(rules.defaults().get("GAS GIANT"), rules.profile("SOL", "JUPITER", "GAS GIANT"));
        assertSame(rules.fallback(), rules.profile("SOL", "NOWHERE", "NO SUCH CATEGORY"));
        assertEquals(BodyRules.Habitability.HABITABLE, rules.profile("SOL", "EARTH", "TERRAN WORLD").habitability());
    }

    @Test
    void bothOutpostsHaveARateAndAStore() {
        for (String type : new String[] {"SURFACE_MINE", "GAS_HARVESTER"}) {
            BodyRules.Outpost outpost = rules.outpost(type);
            assertTrue(outpost.perMinute() > 0 && outpost.store() > 0, type);
        }
        assertEquals("VOLATILE_ICES", rules.outpost("GAS_HARVESTER").goods().get("ICE GIANT"));
    }

    @Test
    void everyStationIsOwnedByAFactionAndOnlyTauCetiGainsOne() {
        StationRules stations = StationRules.get();

        stations.stations().values().forEach(st ->
            assertTrue(ReputationRules.get().factions().containsKey(st.owner()), st.id()));
        assertEquals(1, stations.addedIn("TAU_CETI").size());
        assertEquals("HOLDOUTS", stations.owner("TAU_CETI_MARKET"));
        assertEquals(0, stations.addedIn("SOL").size());
    }
}
