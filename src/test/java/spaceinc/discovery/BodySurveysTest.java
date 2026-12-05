package spaceinc.discovery;

import spaceinc.config.BodyRules;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.testsupport.TestGames;
import spaceinc.world.Bodies;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Holding V with a planet or moon targeted: surveys, what they pay, and what they turn up. */
class BodySurveysTest {
    private final GameState s = TestGames.sol();
    private final Discoveries d = s.discoveries;
    private final BodyRules.Survey survey = d.surveys.rules.survey();

    private Bodies.Body target(String name, float away) {
        Bodies.Body body = Bodies.find(s.starSystem, name);
        s.selectedTarget = s.starSystem.describe(body.planet());
        s.ship.position.set(body.position()).add(body.radius() + away, 0f, 0f);
        return body;
    }

    private void hold(double seconds) {
        for (double t = 0.0; t < seconds; t += 0.1) d.update(s, true, 0.1);
    }

    private void surveyNow(String name) {
        target(name, 5f);
        hold(SurveyScan.surveySeconds(s, d) + 0.3);
    }

    private static boolean hasOre(Bodies.Body body, String ore) {
        return body.surveyed().stream().anyMatch(dep -> dep.ore.key.equals(ore));
    }

    @Test
    void aSurveyTakesLongerThanASignalScan() {
        assertEquals(SurveyScan.seconds(s, d.rules) * survey.secondsFactor(), SurveyScan.surveySeconds(s, d), 1e-9);
        assertTrue(SurveyScan.surveySeconds(s, d) > SurveyScan.seconds(s, d.rules));
    }

    @Test
    void surveyingAPlanetPaysAndMarksIt() {
        long credits = (long) s.credits;

        surveyNow("MARS");

        assertTrue(d.surveys.isSurveyed("SOL", "MARS"));
        assertEquals(credits + survey.pay(), (long) s.credits);
        assertTrue(s.statusMsg.startsWith("SURVEYED MARS: MARGINAL"), s.statusMsg);
    }

    @Test
    void aHabitableWorldPaysMore() {
        long credits = (long) s.credits;

        surveyNow("EARTH");

        assertEquals(credits + survey.habitablePay(), (long) s.credits);
    }

    @Test
    void aSurveyAddsTheDepositTheBodyHid() {
        surveyNow("MARS");

        Bodies.Body mars = Bodies.find(s.starSystem, "MARS");
        assertTrue(hasOre(mars, "WOLFRAMITE"));
        assertTrue(mars.planet().getDeposits(s.starSystem.isCoreFederation).stream()
            .anyMatch(dep -> dep.ore.key.equals("WOLFRAMITE")));
        assertTrue(s.statusMsg.contains("NEW DEPOSIT"), s.statusMsg);
    }

    @Test
    void aSurveyRevealsASiteOnTheSurface() {
        Site shaft = d.sites.site("mars_ares_shaft");
        assertEquals(Site.State.HIDDEN, shaft.state());

        surveyNow("MARS");

        assertTrue(shaft.isSignal());
    }

    @Test
    void aBodyTooFarAwayCannotBeSurveyed() {
        target("MARS", (float) SurveyScan.range(s, d.rules) + 20f);

        hold(1.0);

        assertFalse(d.scan.active());
        assertTrue(s.statusMsg.startsWith("FLY WITHIN"), s.statusMsg);
    }

    @Test
    void aBodyIsSurveyedOnlyOnce() {
        surveyNow("EARTH");
        long credits = (long) s.credits;
        d.update(s, false, 0.1);

        hold(SurveyScan.surveySeconds(s, d) + 0.3);

        assertEquals(credits, (long) s.credits);
        assertEquals("EARTH IS ALREADY SURVEYED", s.statusMsg);
    }

    @Test
    void withNothingTargetedThereIsNothingToSurvey() {
        s.selectedTarget = null;

        hold(0.5);

        assertTrue(s.statusMsg.startsWith("NO SIGNAL WITHIN"), s.statusMsg);
    }

    @Test
    void aLoadedGameKnowsItsSurveysAndTheirDeposits() {
        GameState loaded = TestGames.sol();
        loaded.discoveries.restore(loaded, new Discoveries.Saved(Map.of(), Archive.Saved.NONE, false, List.of("SOL/MARS")));

        loaded.discoveries.surveys.apply(loaded);

        assertTrue(loaded.discoveries.surveys.isSurveyed("SOL", "MARS"));
        assertTrue(hasOre(Bodies.find(loaded.starSystem, "MARS"), "WOLFRAMITE"));
        assertEquals(List.of("SOL/MARS"), loaded.discoveries.saved().surveyed());
    }

    @Test
    void surveyContractsAlwaysHaveBodiesToCount() {
        int before = d.surveys.unsurveyedIn("SOL");

        surveyNow("MARS");

        assertTrue(before > 0);
        assertEquals(before - 1, d.surveys.unsurveyedIn("SOL"));
    }

    @Test
    void anUnlistedBodyFallsBackOnItsCategory() {
        Bodies.Body jupiter = Bodies.find(s.starSystem, "JUPITER");

        BodyRules.Profile profile = d.surveys.profile("SOL", jupiter);

        assertEquals(BodyRules.Habitability.UNINHABITABLE, profile.habitability());
        assertTrue(profile.description().contains("hydrogen"), profile.description());
        MineralRegistry.OreType none = d.surveys.survey("SOL", jupiter);
        assertEquals(null, none);
    }
}
