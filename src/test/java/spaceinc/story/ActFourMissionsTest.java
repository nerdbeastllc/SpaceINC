package spaceinc.story;

import spaceinc.company.Campaigns;
import spaceinc.company.Company;
import spaceinc.config.MissionRules;
import spaceinc.config.MissionRules.StepKind;
import spaceinc.directive.Relay;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The four missions before the Directive is chosen (story pass 4b), as config/missions.yaml sets them out. */
class ActFourMissionsTest {
    static final String CODES = "THE_CODES";
    static final String DARK = "CASE_FOR_THE_DARK";
    static final String CHOIR = "CASE_FOR_THE_CHOIR";
    static final String LOT_7 = "LOT_7";

    /** Acts 1 to 3, all done before THE CODES can be offered (it follows THE SEVERANCE FILE). */
    static final List<String> BEFORE = List.of("THE_PAPERWORK", "HALCYON_GEAR", "THE_UNDERBID", "THE_CHARTER",
        "THE_LONG_TABLE", "THE_DRIFT", "THE_LISTENING_POST", "SALVAGE_RIGHTS", "THE_FIRST_INVOICE", "SITE_PREPARATION",
        "SECOND_LANDING", "THE_COMPACT", "THE_SONG", "THE_NEW_GUNS", "THE_HEARING", "THE_SEVERANCE_FILE", "THE_FIRST_GATE");

    /** A rank 5 company in a system, with Acts 1 to 3 done, the Foundry won or not, and the given missions done. */
    private static GameState game(String system, boolean foundryWon, String... done) {
        GameState s = TestGames.in(system);
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.tours.restore(Map.of());
        s.company.restore(new Company.Saved(5, "", Company.NO_LIVERY, false, 0, 1, List.of()));
        List<String> won = foundryWon ? List.of("RIGEL_LINE", "FOUNDRY") : List.of("RIGEL_LINE");
        s.company.campaigns.restore(new Campaigns.Saved("", 0, 0, "", won, List.of(), -1.0));
        Map<String, Mission.Saved> saved = new HashMap<>();
        for (String id : BEFORE) saved.put(id, new Mission.Saved(Mission.Status.DONE, 0, 0, 0.0));
        for (String id : done) saved.put(id, new Mission.Saved(Mission.Status.DONE, 0, 0, 0.0));
        s.story.missions.restore(new Missions.Saved(saved, Map.of()));
        return s;
    }

    private static void tick(GameState s) {
        StoryEvents.update(s, 0.1f, false);
    }

    private static String shown(GameState s) {
        Mission m = s.story.missions.shown();
        return m == null ? null : m.id();
    }

    @Test
    void theFourMissionsHaveTheirPostersAndOrder() {
        MissionRules rules = MissionRules.get();

        assertEquals("OKAFOR", rules.mission(CODES).poster());
        assertEquals("VANCE", rules.mission(DARK).poster());
        assertEquals("SORENSEN", rules.mission(CHOIR).poster());
        assertEquals("LEDGER", rules.mission(LOT_7).poster());
        assertEquals("THE_SEVERANCE_FILE", rules.mission(CODES).after());
        for (String id : List.of(DARK, CHOIR, LOT_7)) assertEquals(CODES, rules.mission(id).after());
    }

    @Test
    void eachRewardsAnEntryOfTheDirectiveChain() {
        MissionRules rules = MissionRules.get();

        assertEquals("directive_bureau_memo", rules.mission(CODES).reward().archive());
        assertEquals("directive_kv_minutes", rules.mission(DARK).reward().archive());
        assertEquals("directive_colonist_diary", rules.mission(CHOIR).reward().archive());
        assertEquals("directive_ledger_file", rules.mission(LOT_7).reward().archive());
    }

    @Test
    void theDarkAndLotSevenUseCampaignStages() {
        MissionRules rules = MissionRules.get();

        assertEquals(List.of(StepKind.STAGE, StepKind.STAGE), rules.mission(DARK).steps().stream().map(MissionRules.Step::kind).toList());
        assertEquals(StepKind.STAGE, rules.mission(LOT_7).steps().get(1).kind());
    }

    @Test
    void nothingIsOfferedBeforeTheFoundryFalls() {
        GameState s = game("SOL", false);

        tick(s);

        assertNull(shown(s));
    }

    @Test
    void okaforOffersTheCodesOnceTheFoundryFalls() {
        GameState s = game("SOL", true);

        tick(s);

        assertEquals(CODES, shown(s));
    }

    @Test
    void theCodesRunsToTheRelayAndTheDirective() {
        GameState s = game("CRAB", true);
        tick(s);
        s.story.missions.take(s, CODES);
        int credits = s.credits;

        tick(s);
        s.ship.position.set(Relay.position());
        tick(s);
        s.directive.hail(s);
        tick(s);

        assertTrue(s.story.missions.isDone(CODES));
        assertEquals(credits + 50_000, s.credits);
        assertTrue(s.discoveries.archive.isUnlocked("directive_bureau_memo"));
    }

    @Test
    void bothCasesFollowTheCodes() {
        GameState s = game("SOL", true, CODES);

        tick(s);
        assertEquals(DARK, shown(s));
        s.story.missions.putOff();
        tick(s);

        assertEquals(CHOIR, shown(s));
    }

    @Test
    void lotSevenWaitsForBothCases() {
        GameState s = game("SOL", true, CODES, DARK);
        tick(s);
        s.story.missions.putOff();
        tick(s);
        assertEquals(Mission.Status.NONE, s.story.missions.get(LOT_7).status());

        s.story.missions.restore(new Missions.Saved(Map.of(
            CODES, new Mission.Saved(Mission.Status.DONE, 0, 0, 0.0),
            DARK, new Mission.Saved(Mission.Status.DONE, 0, 0, 0.0),
            CHOIR, new Mission.Saved(Mission.Status.DONE, 0, 0, 0.0)), Map.of()));
        tick(s);

        assertEquals(LOT_7, shown(s));
    }

    @Test
    void orForTwoHoursAfterTheCodes() {
        GameState s = game("SOL", true, CODES);
        tick(s);
        s.story.missions.putOff();
        tick(s);
        s.story.missions.putOff();
        tick(s);
        assertNull(shown(s));

        s.playClock.restore(s.playClock.seconds() + 121 * 60.0);
        tick(s);

        assertEquals(LOT_7, shown(s));
        assertFalse(s.story.missions.isDone(DARK));
    }
}
