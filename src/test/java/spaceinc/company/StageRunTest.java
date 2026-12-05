package spaceinc.company;

import spaceinc.config.CampaignRules;
import spaceinc.config.DiscoveryRules;
import spaceinc.discovery.Archive;
import spaceinc.discovery.Discoveries;
import spaceinc.discovery.Site;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A campaign stage run on its own for a story mission. */
class StageRunTest {
    static final String SYSTEM = "SIRIUS_B";
    private static final CampaignRules.Stage SURVEY =
        new CampaignRules.Stage(CampaignRules.Kind.SURVEY, SYSTEM, null, 1, null, null, 0, "SURVEY THE DEPOT", null);

    /** Every body in the system surveyed and every site in it identified. */
    private static void surveyEverything(GameState s) {
        int left = s.discoveries.toSurvey(List.of(SYSTEM)).getOrDefault(SYSTEM, 0);
        List<String> surveyed = new ArrayList<>();
        for (int i = 0; i < left; i++) surveyed.add(SYSTEM + "/body " + i);
        Map<String, Site.Saved> sites = new HashMap<>();
        for (DiscoveryRules.Site site : DiscoveryRules.get().sites()) {
            if (site.systemId().equals(SYSTEM)) sites.put(site.id(), new Site.Saved(Site.State.FOUND, 0));
        }
        s.discoveries.restore(s, new Discoveries.Saved(sites, Archive.Saved.NONE, false, surveyed));
    }

    @Test
    void aSurveyWithNothingLeftToSurveyIsDoneOnArrival() {
        GameState s = TestGames.in(SYSTEM);
        surveyEverything(s);
        StageRun run = new StageRun(SURVEY, 0, 0.0);

        run.update(s);

        assertTrue(run.isDone());
    }

    @Test
    void aSurveyWithSomethingLeftWaitsForIt() {
        StageRun run = new StageRun(SURVEY, 0, 0.0);

        run.update(TestGames.in(SYSTEM));

        assertFalse(run.isDone());
    }

    @Test
    void aSurveyElsewhereIsNotDoneByArrivingHere() {
        GameState s = TestGames.in("SOL");
        surveyEverything(s);
        StageRun run = new StageRun(SURVEY, 0, 0.0);

        run.update(s);

        assertFalse(run.isDone());
    }

    @Test
    void anOutpostAlreadyDestroyedIsDoneOnArrival() {
        GameState s = TestGames.in("RIGEL");
        StageRun run = new StageRun(outpost("RIGEL"), 0, 0.0);
        run.update(s);
        assertFalse(run.isDone());

        s.combat.outposts.neverRebuild("RIGEL");
        run.update(s);

        assertTrue(run.isDone());
    }

    @Test
    void anOutpostGoneElsewhereIsNotDoneByArrivingHere() {
        GameState s = TestGames.in("SOL");
        StageRun run = new StageRun(outpost("RIGEL"), 0, 0.0);

        run.update(s);

        assertFalse(run.isDone());
    }

    private static CampaignRules.Stage outpost(String system) {
        return new CampaignRules.Stage(CampaignRules.Kind.OUTPOST, system, null, 1, null, null, 0, "DESTROY THE OUTPOST", null);
    }
}
