package spaceinc.story;

import spaceinc.company.Campaigns;
import spaceinc.company.Company;
import spaceinc.config.MissionRules;
import spaceinc.discovery.Archive;
import spaceinc.discovery.Discoveries;
import spaceinc.discovery.Site;
import spaceinc.game.GameMode;
import spaceinc.game.GameState;
import spaceinc.ship.ShipTanks;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.wells.PlayerGates;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Act 3 (story pass 3): THE COMPACT, THE NEW GUNS, THE HEARING and rank 5; THE SONG, THE SEVERANCE FILE
 * and THE FIRST GATE.
 */
class ActThreeMissionsTest {
    static final String COMPACT = "THE_COMPACT";
    static final String GUNS = "THE_NEW_GUNS";
    static final String HEARING = "THE_HEARING";
    static final String SONG = "THE_SONG";
    static final String FILE = "THE_SEVERANCE_FILE";
    static final String GATE = "THE_FIRST_GATE";
    static final List<String> BEFORE = List.of("THE_PAPERWORK", "HALCYON_GEAR", "THE_UNDERBID", "THE_CHARTER",
        "THE_LONG_TABLE", "THE_DRIFT", "THE_LISTENING_POST", "SALVAGE_RIGHTS", "THE_FIRST_INVOICE", "SITE_PREPARATION",
        "SECOND_LANDING");

    /** A STORY game at rank 4 in a system, with Acts 1 and 2 and the given missions done, and no tours under way. */
    private static GameState game(String system, String... done) {
        return game(system, 4, done);
    }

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

    private static void tick(GameState s) {
        StoryEvents.update(s, 0.1f, false);
    }

    private static String shown(GameState s) {
        Mission m = s.story.missions.shown();
        return m == null ? null : m.id();
    }

    private static String step(GameState s) {
        return s.story.missions.shown().current().id();
    }

    private static void jump(GameState s, String system) {
        s.jumpToSystem(s.galaxyMap.findById(system));
        tick(s);
    }

    private static void atStation(GameState s) {
        s.ship.position.set(s.starSystem.marketStations.get(0).position);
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

    private static void friendlyWithTheHoldouts(GameState s) {
        while (!s.story.reputation.band("HOLDOUTS").atLeast(StandingBand.FRIENDLY)) s.story.reputation.adjust("HOLDOUTS", 5);
        s.story.reputation.adjust("HOLDOUTS", 5);
        tick(s);
    }

    @Test
    void theThreeMissionsHaveTheirPostersOrderAndEntries() {
        MissionRules rules = MissionRules.get();
        List<String> ids = List.of(COMPACT, GUNS, HEARING);

        assertEquals(List.of("SORENSEN", "OKAFOR", "VANCE"), ids.stream().map(id -> rules.mission(id).poster()).toList());
        assertEquals(List.of("SITE_PREPARATION", COMPACT, GUNS), ids.stream().map(id -> rules.mission(id).after()).toList());
        assertEquals(List.of("annex_compact", "annex_export_licence", "annex_petition"),
            ids.stream().map(id -> rules.mission(id).reward().archive()).toList());
    }

    @Test
    void nothingFromActThreeBeforeSitePreparation() {
        GameState s = game("SOL");
        Map<String, Mission.Saved> saved = new HashMap<>();
        for (String id : BEFORE.subList(0, BEFORE.size() - 1)) saved.put(id, new Mission.Saved(Mission.Status.DONE, 0, 0, 0.0));
        s.story.missions.restore(new Missions.Saved(saved, Map.of()));

        tick(s);

        assertFalse(COMPACT.equals(shown(s)));
    }

    @Test
    void noActThreeMissionInFreePlay() {
        GameState s = game("SOL");
        s.mode = GameMode.FREE_PLAY;

        tick(s);

        assertNull(shown(s));
    }

    @Test
    void theCompactWaitsForTheHoldoutsTrustThenIsSignedAtTauCeti() {
        GameState s = game("SOL");
        tick(s);
        assertEquals(COMPACT, shown(s));
        s.story.missions.take(s, COMPACT);
        tick(s);
        assertEquals("trust", step(s));

        friendlyWithTheHoldouts(s);
        double holdouts = s.story.reputation.of("HOLDOUTS");
        jump(s, "TAU_CETI");
        atStation(s);
        assertEquals("sign", step(s));
        choose(s, "SIGN");

        assertTrue(s.story.missions.isDone(COMPACT));
        assertEquals(holdouts + 15, s.story.reputation.of("HOLDOUTS"), 0.5);
        assertTrue(s.discoveries.archive.isUnlocked("annex_compact"));
    }

    @Test
    void theNewGunsAreFoundAndOpenedAtAldebaran() {
        GameState s = game("SOL", COMPACT, SONG);
        tick(s);
        assertEquals(GUNS, shown(s));
        s.story.missions.take(s, GUNS);
        int credits = s.credits;

        jump(s, "ALDEBARAN");
        assertEquals("find", step(s));
        site(s, "aldebaran_kv_freighter", Site.State.FOUND);
        assertEquals("salvage", step(s));
        site(s, "aldebaran_kv_freighter", Site.State.SALVAGED);

        assertTrue(s.story.missions.isDone(GUNS));
        assertEquals(credits + 40_000, s.credits);
        assertTrue(s.discoveries.archive.isUnlocked("annex_export_licence"));
    }

    /** THE HEARING taken and run to Vance's question at the Centauri bureau. */
    private static GameState atTheHearing() {
        GameState s = game("SOL", COMPACT, SONG, GUNS);
        tick(s);
        assertEquals(HEARING, shown(s));
        s.story.missions.take(s, HEARING);
        jump(s, "CENTAURI");
        atStation(s);
        assertEquals("answer", step(s));
        return s;
    }

    @ParameterizedTest
    @CsvSource({"SERIALS, KESSLER_VANCE, -20", "CHARTER, KESSLER_VANCE, -5", "SETTLE, KESSLER_VANCE, 15", "SETTLE, HOLDOUTS, -10",
        "SERIALS, FEDERATION, 5"})
    void eachAnswerAtTheHearingMovesItsStanding(String option, String faction, double by) {
        GameState s = atTheHearing();
        double before = s.story.reputation.of(faction);

        choose(s, option);

        assertTrue(s.story.missions.isDone(HEARING));
        assertEquals(before + by, s.story.reputation.of(faction), 0.5);
        assertTrue(s.discoveries.archive.isUnlocked("annex_petition"));
    }

    /** The game with one campaign won, so FRONTIER POWER's numbers are met. */
    private static GameState campaignWon(GameState s) {
        s.company.campaigns.restore(new Campaigns.Saved("", 0, 0, "", List.of("RIGEL_LINE"), List.of(), -1.0));
        s.playClock.restore(s.playClock.seconds() + 3600.0);
        s.company.update(s);
        return s;
    }

    @Test
    void inStoryACampaignWonWaitsForTheHearingBeforeRankFive() {
        assertEquals(4, campaignWon(game("SOL", COMPACT, GUNS)).company.rank());

        GameState heard = atTheHearing();
        choose(heard, "CHARTER");

        assertEquals(5, campaignWon(heard).company.rank());
    }

    @Test
    void inFreePlayACampaignWonIsEnoughForRankFive() {
        GameState s = game("SOL");
        s.mode = GameMode.FREE_PLAY;

        assertEquals(5, campaignWon(s).company.rank());
    }

    @Test
    void aSaveAlreadyAtRankFiveCountsTheHearingAsDone() {
        GameState s = TestGames.in("SOL");
        s.mode = GameMode.STORY;
        s.company.restore(new Company.Saved(5, "", Company.NO_LIVERY, false, 10, 1, List.of()));
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);

        tick(s);

        assertTrue(s.story.missions.isDone(HEARING));
        assertEquals(5, s.company.rank());
    }

    private static void driveReady(GameState s) {
        s.ship.tanks.setLevel(ShipTanks.Tank.XENON, 1.0);
        TestGames.give(s.ship.inventory, "EL_XE", 1);
        tick(s);
    }

    @Test
    void theSongIsTheShoalThenTheHerdThenALeviathanRising() {
        GameState s = game("SOL", COMPACT);
        tick(s);
        assertEquals(SONG, shown(s));
        s.story.missions.take(s, SONG);
        double scavengers = s.story.reputation.of("SCAVENGERS");

        driveReady(s);
        jump(s, "BETELGEUSE");
        site(s, "betelgeuse_song", Site.State.FOUND);
        assertEquals("herd", step(s));
        s.choir.update(s, 0.01f);
        s.ship.position.set(s.choir.herd().centre());
        tick(s);
        assertEquals("rise", step(s));
        StoryEvents.raise(s, StoryEvent.CHOIR_LEVIATHAN_RISEN, null);
        tick(s);

        assertTrue(s.story.missions.isDone(SONG));
        assertEquals(scavengers + 10, s.story.reputation.of("SCAVENGERS"), 0.5);
        assertTrue(s.discoveries.archive.isUnlocked("annex_survey_12"));
    }

    @Test
    void theSeveranceFileWaitsForTheGunsButNotTheSong() {
        GameState noGuns = game("SOL", 4, COMPACT, SONG, HEARING);
        tick(noGuns);
        assertEquals(GUNS, shown(noGuns));
        noGuns.story.missions.putOff();
        tick(noGuns);
        assertNull(shown(noGuns));

        GameState noSong = game("SOL", 4, COMPACT, GUNS, HEARING);
        tick(noSong);
        assertEquals(SONG, shown(noSong));
        noSong.story.missions.putOff();
        tick(noSong);
        assertEquals(FILE, shown(noSong));
    }

    @Test
    void theFileIsHandedOverAtTheBureauAndReadAtBetelgeusesWell() {
        GameState s = game("SOL", COMPACT, SONG, GUNS, HEARING);
        tick(s);
        s.story.missions.take(s, FILE);

        jump(s, "CENTAURI");
        atStation(s);
        assertEquals("drive", step(s));
        driveReady(s);
        jump(s, "BETELGEUSE");
        s.ship.position.set(s.wells.here(s).position());
        tick(s);

        assertTrue(s.story.missions.isDone(FILE));
        assertTrue(s.discoveries.archive.isUnlocked("annex_a"));
    }

    /** Both ends of a finished company gate, from Sol's well to Betelgeuse's, or a begun one if not finished. */
    private static void gate(GameState s, boolean finished) {
        PlayerStructure near = new PlayerStructure("PSTRUCT_G1", "SOL", StructureType.JUMP_GATE, new Vector3f());
        near.gateTo = "BETELGEUSE";
        near.proto = !finished;
        s.playerStructures.add(near);
        if (!finished) return;
        PlayerStructure far = new PlayerStructure("PSTRUCT_G2", "BETELGEUSE", StructureType.JUMP_GATE, new Vector3f());
        far.gateTo = "SOL";
        far.proto = false;
        s.playerStructures.add(far);
    }

    @Test
    void aGateCountsOnceBothEndsAreUp() {
        GameState begun = game("SOL");
        gate(begun, false);
        GameState built = game("SOL");
        gate(built, true);

        assertEquals(List.of(0, 1), List.of(PlayerGates.finished(begun), PlayerGates.finished(built)));
    }

    @Test
    void theFirstGateWaitsForRankFive() {
        GameState rankFour = game("SOL", 4, COMPACT, SONG, GUNS, HEARING, FILE);
        tick(rankFour);

        assertFalse(GATE.equals(shown(rankFour)));
    }

    @Test
    void theFirstGateIsDoneWhenAGateIsBuiltAndForemanNotices() {
        GameState s = game("SOL", 5, COMPACT, SONG, GUNS, HEARING, FILE);
        tick(s);
        assertEquals(GATE, shown(s));
        s.story.missions.take(s, GATE);
        int credits = s.credits;
        tick(s);
        assertFalse(s.story.missions.isDone(GATE));

        gate(s, true);
        tick(s);

        assertTrue(s.story.missions.isDone(GATE));
        assertEquals(credits + 100_000, s.credits);
        assertTrue(s.discoveries.archive.isUnlocked("annex_gate_spec"));
    }

    @Test
    void aGateBuiltBeforeTheOfferStillCounts() {
        GameState s = game("SOL", 5, COMPACT, SONG, GUNS, HEARING, FILE);
        gate(s, true);
        tick(s);
        s.story.missions.take(s, GATE);

        tick(s);

        assertTrue(s.story.missions.isDone(GATE));
    }
}
