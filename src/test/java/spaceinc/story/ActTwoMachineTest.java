package spaceinc.story;

import spaceinc.company.Company;
import spaceinc.discovery.Archive;
import spaceinc.discovery.Discoveries;
import spaceinc.discovery.Site;
import spaceinc.game.GameMode;
import spaceinc.game.GameState;
import spaceinc.ship.ShipTanks;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Act 2, the machine (story pass 2b): SALVAGE RIGHTS, THE FIRST INVOICE, SITE PREPARATION and rank 4. */
class ActTwoMachineTest {
    static final String RIGHTS = "SALVAGE_RIGHTS";
    static final String INVOICE = "THE_FIRST_INVOICE";
    static final String PREP = "SITE_PREPARATION";
    /** Act 3's first missions, done so they don't stand in front of the invoice once SITE PREPARATION is. */
    static final String[] ACT_THREE = {"SECOND_LANDING", "THE_COMPACT", "THE_SONG", "THE_NEW_GUNS", "THE_HEARING",
        "THE_SEVERANCE_FILE"};
    static final List<String> BEFORE = List.of("THE_PAPERWORK", "HALCYON_GEAR", "THE_UNDERBID", "THE_CHARTER",
        "THE_LONG_TABLE", "THE_DRIFT", "THE_LISTENING_POST");

    /** A STORY game at a rank in a system, with Act 1, 2a's missions and the given ones done, and no tours under way. */
    private static GameState game(String system, int rank, String... done) {
        GameState s = TestGames.in(system);
        s.mode = GameMode.STORY;
        s.company.restore(new Company.Saved(rank, "", Company.NO_LIVERY, false, 10, 1, List.of()));
        Map<String, Mission.Saved> saved = new HashMap<>();
        for (String id : BEFORE) saved.put(id, new Mission.Saved(Mission.Status.DONE, 0, 0, 0.0));
        for (String id : done) saved.put(id, new Mission.Saved(Mission.Status.DONE, 0, 0, 0.0));
        s.story.missions.restore(new Missions.Saved(saved, Map.of()));
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.tours.restore(Map.of());
        return s;
    }

    private static String[] withActThree(String... done) {
        return java.util.stream.Stream.concat(java.util.Arrays.stream(done), java.util.Arrays.stream(ACT_THREE)).toArray(String[]::new);
    }

    private static void tick(GameState s) {
        StoryEvents.update(s, 0.1f, false);
    }

    private static String shown(GameState s) {
        Mission m = s.story.missions.shown();
        return m == null ? null : m.id();
    }

    private static void driveReady(GameState s) {
        s.ship.tanks.setLevel(ShipTanks.Tank.XENON, 1.0);
        TestGames.give(s.ship.inventory, "EL_XE", 1);
        tick(s);
    }

    private static void jump(GameState s, String system) {
        s.jumpToSystem(s.galaxyMap.findById(system));
        tick(s);
    }

    private static void site(GameState s, String id, Site.State state) {
        s.discoveries.restore(s, new Discoveries.Saved(Map.of(id, new Site.Saved(state, 0)), Archive.Saved.NONE, false, List.of()));
        tick(s);
    }

    private static void choose(GameState s, String option) {
        s.story.missions.press(s, option);
        s.story.missions.press(s, option);
    }

    /** SALVAGE RIGHTS taken and run to its choice of the fleet logs. */
    private static GameState atTheLogs() {
        GameState s = game("SOL", 3, INVOICE);
        tick(s);
        assertEquals(RIGHTS, shown(s));
        s.story.missions.take(s, RIGHTS);
        driveReady(s);
        jump(s, "SIRIUS_B");
        site(s, "sirius_b_graveyard", Site.State.FOUND);
        site(s, "sirius_b_graveyard", Site.State.SALVAGED);
        assertEquals("logs", s.story.missions.shown().current().id());
        return s;
    }

    @Test
    void sellingTheLogsPaysAndPleasesKesslerVance() {
        GameState s = atTheLogs();
        int credits = s.credits;
        double kv = s.story.reputation.of("KESSLER_VANCE");

        choose(s, "SELL");

        assertTrue(s.story.missions.isDone(RIGHTS));
        assertEquals(credits + 60_000, s.credits);
        assertEquals(kv + 10, s.story.reputation.of("KESSLER_VANCE"), 0.5);
        assertTrue(s.discoveries.archive.isUnlocked("quiet_roll_call"));
    }

    @Test
    void keepingTheLogsGivesLedgersBlueprint() {
        GameState s = atTheLogs();
        int credits = s.credits;

        choose(s, "KEEP");

        assertTrue(s.story.missions.isDone(RIGHTS));
        assertEquals(credits, s.credits);
        assertEquals(1, TestGames.count(s.ship.inventory, "BP_TORPEDO_BAY_MK2"));
    }

    @Test
    void theInvoiceWaitsForTheSyndicateToAskForTribute() {
        GameState s = game("SOL", 3, withActThree(RIGHTS, PREP));
        tick(s);
        assertNull(shown(s));

        StoryEvents.raise(s, StoryEvent.TRIBUTE_DEMANDED, "SCAVENGERS");
        tick(s);
        assertNull(shown(s));
        StoryEvents.raise(s, StoryEvent.TRIBUTE_DEMANDED, "SYNDICATE");
        tick(s);

        assertEquals(INVOICE, shown(s));
    }

    private static GameState invoiceTaken() {
        GameState s = game("ALDEBARAN", 3, withActThree(RIGHTS, PREP));
        tick(s);
        StoryEvents.raise(s, StoryEvent.TRIBUTE_DEMANDED, "SYNDICATE");
        tick(s);
        s.story.missions.take(s, INVOICE);
        tick(s);
        return s;
    }

    @Test
    void payingOnAccountCostsCreditsAndWinsTheSyndicate() {
        GameState s = invoiceTaken();
        int credits = s.credits;
        double syndicate = s.story.reputation.of("SYNDICATE");

        choose(s, "PAY");

        assertTrue(s.story.missions.isDone(INVOICE));
        assertEquals(credits - 15_000, s.credits);
        assertEquals(syndicate + 10, s.story.reputation.of("SYNDICATE"), 0.5);
        assertTrue(s.discoveries.archive.isUnlocked("quiet_articles"));
    }

    @Test
    void contestingMeansDrivingOffTheCollectorsAtAldebaran() {
        GameState s = invoiceTaken();
        int credits = s.credits;
        double syndicate = s.story.reputation.of("SYNDICATE");

        choose(s, "CONTEST");
        tick(s);
        for (int i = 0; i < 3; i++) StoryEvents.raise(s, StoryEvent.HOSTILE_KILLED, "SYNDICATE");
        tick(s);

        assertTrue(s.story.missions.isDone(INVOICE));
        assertEquals(credits + 20_000, s.credits);
        assertTrue(s.story.reputation.of("SYNDICATE") < syndicate - 5);
    }

    @Test
    void sitePreparationWaitsForTheLogsAndTheListeningPost() {
        GameState s = game("SOL", 3, INVOICE);
        tick(s);
        assertFalse(PREP.equals(shown(s)));

        GameState ready = game("SOL", 3, INVOICE, RIGHTS);
        tick(ready);
        assertEquals(PREP, shown(ready));
    }

    @Test
    void theScanAtRigelIsTheReveal() {
        GameState s = game("SOL", 3, INVOICE, RIGHTS);
        tick(s);
        s.story.missions.take(s, PREP);
        int credits = s.credits;

        driveReady(s);
        jump(s, "RIGEL");
        site(s, "rigel_site_prep", Site.State.FOUND);

        assertTrue(s.story.missions.isDone(PREP));
        assertEquals(credits + 50_000, s.credits);
        assertTrue(s.discoveries.archive.isUnlocked("quiet_work_order"));
    }

    @Test
    void aSaveAlreadyAtRankFourCountsSitePreparationAsDone() {
        GameState s = game("SOL", 4, INVOICE);

        tick(s);

        assertTrue(s.story.missions.isDone(PREP));
        assertEquals(4, s.company.rank());
    }
}
