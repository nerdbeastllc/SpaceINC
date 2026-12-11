package spaceinc.story;

import spaceinc.company.Company;
import spaceinc.config.MissionRules;
import spaceinc.discovery.Archive;
import spaceinc.discovery.Discoveries;
import spaceinc.discovery.Site;
import spaceinc.game.GameMode;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Act 1 (story pass 1b): four missions, offered as the player's skills allow, and rank 3 from THE CHARTER. */
class ActOneMissionsTest {
    static final String PAPERWORK = "THE_PAPERWORK";
    static final String GEAR = "HALCYON_GEAR";
    static final String UNDERBID = "THE_UNDERBID";
    static final String CHARTER = "THE_CHARTER";
    static final String TUG = "sol_halcyon_tug";

    /** A STORY game in a system at a rank, with no tours under way and the given missions done. */
    private static GameState game(String system, int rank, String... done) {
        GameState s = TestGames.in(system);
        s.mode = GameMode.STORY;
        s.company.restore(new Company.Saved(rank, "", Company.NO_LIVERY, false, 0, 1, List.of()));
        Map<String, Mission.Saved> saved = new HashMap<>();
        for (String id : done) saved.put(id, new Mission.Saved(Mission.Status.DONE, 0, 0, 0.0));
        s.story.missions.restore(new Missions.Saved(saved, Map.of()));
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.tours.restore(Map.of());
        return s;
    }

    private static void tick(GameState s) {
        StoryEvents.update(s, 0.1f, false);
    }

    private static String shown(GameState s) {
        Mission m = s.story.missions.shown();
        return m == null ? null : m.id();
    }

    private static void build(GameState s) {
        PlayerStructure ps = new PlayerStructure("PSTRUCT_1", s.currentSystemId, StructureType.STORAGE_DEPOT, new Vector3f());
        ps.proto = false;
        s.playerStructures.add(ps);
    }

    private static void completeContracts(GameState s, int more) {
        int rank = s.company.rank();
        int done = s.company.contracts.completed() + more;
        s.company.restore(new Company.Saved(rank, "", Company.NO_LIVERY, false, done, 1, List.of()));
    }

    private static void atStation(GameState s) {
        s.ship.position.set(s.starSystem.marketStations.get(0).position);
        tick(s);
    }

    private static void choose(GameState s, String option) {
        s.story.missions.press(s, option);
        s.story.missions.press(s, option);
    }

    private static void site(GameState s, Site.State state) {
        s.discoveries.restore(s, new Discoveries.Saved(Map.of(TUG, new Site.Saved(state, 300)), Archive.Saved.NONE, false, List.of()));
    }

    @Test
    void theFourMissionsHaveTheirPostersOrderAndEntries() {
        MissionRules rules = MissionRules.get();

        assertEquals(List.of("OKAFOR", "RATTLE", "VANCE", "OKAFOR"),
            List.of(PAPERWORK, GEAR, UNDERBID, CHARTER).stream().map(id -> rules.mission(id).poster()).toList());
        assertEquals(PAPERWORK, rules.mission(UNDERBID).after());
        assertEquals(PAPERWORK, rules.mission(CHARTER).after());
        assertEquals(List.of("sold_auction_record", "sold_tug_manifest", "sold_kv_bid", "sold_charter"),
            List.of(PAPERWORK, GEAR, UNDERBID, CHARTER).stream().map(id -> rules.mission(id).reward().archive()).toList());
        assertEquals(3, rules.mission(CHARTER).reward().rank());
    }

    @Test
    void nothingIsOfferedWhileTheInductionHasNotEnded() {
        GameState s = game("SOL", 1);

        tick(s);

        assertNull(shown(s));
    }

    @Test
    void okaforOffersThePaperworkOnceTheInductionIsOver() {
        GameState s = game("SOL", 1);
        s.story.tours.restore(Map.of("induction", new Induction.Saved(Induction.Status.SKIPPED, 0, false)));

        tick(s);

        assertEquals(PAPERWORK, shown(s));
    }

    @Test
    void noActOneMissionInFreePlay() {
        GameState s = game("SOL", 2);
        s.mode = GameMode.FREE_PLAY;
        build(s);

        tick(s);

        assertNull(shown(s));
    }

    @Test
    void thePaperworkRunsToTheBureauAndOneContract() {
        GameState s = game("CENTAURI", 1);
        s.story.tours.restore(Map.of("induction", new Induction.Saved(Induction.Status.SKIPPED, 0, false)));
        tick(s);
        s.story.missions.take(s, PAPERWORK);
        int credits = s.credits;

        tick(s);
        atStation(s);
        StoryEvents.raise(s, StoryEvent.CONTRACT_ACCEPTED, "FEDERATION");
        tick(s);
        completeContracts(s, 1);
        tick(s);

        assertTrue(s.story.missions.isDone(PAPERWORK));
        assertEquals(credits + 10_000, s.credits);
        assertTrue(s.discoveries.archive.isUnlocked("sold_auction_record"));
    }

    @Test
    void rattleOffersTheTugAfterFirstContactAndCombatTraining() {
        GameState s = game("SOL", 1, PAPERWORK);
        tick(s);
        assertNull(shown(s));

        s.combat.threat.firstContactDone = true;
        s.story.tours.restore(Map.of("combat_training", new Induction.Saved(Induction.Status.SKIPPED, 0, false)));
        tick(s);

        assertEquals(GEAR, shown(s));
    }

    @Test
    void halcyonGearIsFoundThenSalvaged() {
        GameState s = game("SOL", 2, PAPERWORK, UNDERBID);
        s.combat.threat.firstContactDone = true;
        tick(s);
        s.story.missions.take(s, GEAR);

        site(s, Site.State.FOUND);
        tick(s);
        site(s, Site.State.SALVAGED);
        tick(s);

        assertTrue(s.story.missions.isDone(GEAR));
        assertTrue(s.discoveries.archive.isUnlocked("sold_tug_manifest"));
    }

    @Test
    void vanceUnderbidsAtRankTwoAndCompetingTakesTwoContracts() {
        GameState s = game("SOL", 2, PAPERWORK, GEAR);
        tick(s);
        assertEquals(UNDERBID, shown(s));
        s.story.missions.take(s, UNDERBID);
        double kv = s.story.reputation.of("KESSLER_VANCE");

        choose(s, "COMPETE");
        tick(s);
        completeContracts(s, 1);
        tick(s);
        assertTrue(!s.story.missions.isDone(UNDERBID));
        completeContracts(s, 1);
        tick(s);

        assertTrue(s.story.missions.isDone(UNDERBID));
        assertEquals(kv - 5, s.story.reputation.of("KESSLER_VANCE"), 0.01); // standing drifts a little each tick
        assertTrue(s.discoveries.archive.isUnlocked("sold_kv_bid"));
    }

    @Test
    void inStoryTheNumbersAloneDoNotMakeRankThree() {
        GameState s = game("SOL", 2, PAPERWORK, GEAR, UNDERBID);
        completeContracts(s, 10);
        s.credits = 2_500_000;

        s.company.settle(s);

        assertEquals(2, s.company.rank());
        assertTrue(s.company.ranking.ready(s, 3));
    }

    @Test
    void inFreePlayTheNumbersStillMakeRankThree() {
        GameState s = game("SOL", 2);
        s.mode = GameMode.FREE_PLAY;
        completeContracts(s, 10);
        s.credits = 2_500_000;

        s.company.settle(s);

        assertEquals(3, s.company.rank());
    }

    @Test
    void signingTheCharterMakesRankThree() {
        GameState s = game("CENTAURI", 2, PAPERWORK, GEAR, UNDERBID);
        completeContracts(s, 10);
        s.credits = 2_500_000;
        tick(s);
        assertEquals(CHARTER, shown(s));
        s.story.missions.take(s, CHARTER);

        tick(s);
        atStation(s);
        choose(s, "SIGN");

        assertTrue(s.story.missions.isDone(CHARTER));
        assertEquals(3, s.company.rank());
        assertEquals(2_550_000, s.credits);
        assertTrue(s.discoveries.archive.isUnlocked("sold_charter"));
    }

    @Test
    void aSaveAlreadyAtRankThreeCountsTheCharterAsDone() {
        GameState s = game("SOL", 3);

        tick(s);

        assertTrue(s.story.missions.isDone(CHARTER));
        assertEquals(3, s.company.rank());
        assertTrue(!CHARTER.equals(shown(s)));
    }
}
