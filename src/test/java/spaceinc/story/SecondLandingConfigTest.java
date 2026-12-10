package spaceinc.story;

import spaceinc.config.DiscoveryRules;
import spaceinc.config.MissionRules;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Phase 10's story order: SECOND LANDING after SITE PREPARATION, and THE CODES behind the Severance file. */
class SecondLandingConfigTest {
    private static MissionRules.Mission mission(String id) {
        return MissionRules.get().mission(id);
    }

    @Test
    void secondLandingFollowsSitePreparation() {
        assertEquals("SITE_PREPARATION", mission("SECOND_LANDING").after());
    }

    @Test
    void secondLandingWalksThePlanetLoop() {
        List<GoalKind> goals = mission("SECOND_LANDING").steps().stream().map(step -> step.goal().kind()).toList();

        assertEquals(List.of(GoalKind.SETTLEABLE_SURVEYED, GoalKind.SETTLEABLE_OUTPOST, GoalKind.CARGO_HELD,
            GoalKind.CARGO_HELD, GoalKind.SETTLEMENTS), goals);
    }

    @Test
    void theCodesNeedTheSeveranceFile() {
        assertEquals("THE_SEVERANCE_FILE", mission("THE_CODES").after());
    }

    @Test
    void theSeveranceFileNoLongerWaitsForTheSong() {
        assertEquals("THE_NEW_GUNS", mission("THE_SEVERANCE_FILE").after());
    }

    @Test
    void everySurfaceSiteAndTheLandingHaveAnArchiveEntry() {
        GameState s = TestGames.sol();
        DiscoveryRules.Chain surface = s.discoveries.archive.rules().chains().stream().filter(c -> c.id().equals("surface_surveys")).findFirst().orElseThrow();
        List<String> entries = surface.entries().stream().map(DiscoveryRules.Entry::id).toList();

        List<String> surfaceSites = DiscoveryRules.get().sites().stream().filter(site -> site.body() != null).map(DiscoveryRules.Site::entry).toList();

        assertTrue(entries.contains(mission("SECOND_LANDING").reward().archive()));
        assertTrue(entries.containsAll(surfaceSites));
        assertEquals(4, entries.size());
    }
}
