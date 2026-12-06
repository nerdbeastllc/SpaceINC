package spaceinc.story;

import spaceinc.company.Company;
import spaceinc.config.InductionRules;
import spaceinc.config.MissionRules;
import spaceinc.config.StationRules;
import spaceinc.discovery.Archive;
import spaceinc.discovery.Discoveries;
import spaceinc.discovery.Site;
import spaceinc.game.GameMode;
import spaceinc.game.GameState;
import spaceinc.ship.ShipTanks;
import spaceinc.testsupport.TestGames;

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

/** Act 2 (story pass 2a): the first blind jump to the Long Table, then the Drift and the listening post. */
class ActTwoMissionsTest {
    static final String TABLE = "THE_LONG_TABLE";
    static final String DRIFT = "THE_DRIFT";
    static final String POST = "THE_LISTENING_POST";
    static final List<String> ACT_ONE = List.of("THE_PAPERWORK", "HALCYON_GEAR", "THE_UNDERBID", "THE_CHARTER");

    /** A STORY game at rank 3 in a system, with Act 1 and the given missions done, and no tours under way. */
    private static GameState game(String system, String... done) {
        GameState s = TestGames.in(system);
        s.mode = GameMode.STORY;
        s.company.restore(new Company.Saved(3, "", Company.NO_LIVERY, false, 10, 1, List.of()));
        Map<String, Mission.Saved> saved = new HashMap<>();
        for (String id : ACT_ONE) saved.put(id, new Mission.Saved(Mission.Status.DONE, 0, 0, 0.0));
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

    private static void xenon(GameState s, double tank, int spare) {
        s.ship.tanks.setLevel(ShipTanks.Tank.XENON, tank);
        s.ship.inventory.items.removeIf(i -> i.id.equals("EL_XE"));
        if (spare > 0) TestGames.give(s.ship.inventory, "EL_XE", spare);
    }

    /** The ship arrives in a system, keeping its hold and tanks, and ticks once there. */
    private static void jump(GameState s, String system) {
        s.jumpToSystem(s.galaxyMap.findById(system));
        tick(s);
    }

    private static void atStation(GameState s) {
        s.ship.position.set(s.starSystem.marketStations.get(0).position);
        tick(s);
    }

    private static void atMarket(GameState s, String stationId) {
        s.ship.position.set(s.starSystem.marketStations.stream().filter(m -> m.id.equals(stationId)).findFirst().orElseThrow().position);
        tick(s);
    }

    /** One raid called by the HOLD stage, arrived, and driven off; then the gap before the next passes. */
    private static void driveOffRaid(GameState s) {
        tick(s);
        assertTrue(s.combat.threat.pending.containsKey(s.currentSystemId), "the stage calls a raid");
        s.combat.threat.pending.remove(s.currentSystemId);
        StoryEvents.raise(s, StoryEvent.ENCOUNTER_ENDED, "SYNDICATE");
        tick(s);
        s.playClock.restore(s.playClock.seconds() + 3600.0);
    }

    private static void salvaged(GameState s, String site) {
        s.discoveries.restore(s, new Discoveries.Saved(Map.of(site, new Site.Saved(Site.State.SALVAGED, 0)), Archive.Saved.NONE, false, List.of()));
        tick(s);
    }

    @Test
    void theThreeMissionsHaveTheirPostersOrderAndEntries() {
        MissionRules rules = MissionRules.get();

        assertEquals(List.of("SORENSEN", "RATTLE", "OKAFOR"),
            List.of(TABLE, DRIFT, POST).stream().map(id -> rules.mission(id).poster()).toList());
        assertEquals(List.of("THE_CHARTER", TABLE, TABLE),
            List.of(TABLE, DRIFT, POST).stream().map(id -> rules.mission(id).after()).toList());
        assertEquals(List.of("quiet_first_winter", "quiet_crew_list", "quiet_vega_circular"),
            List.of(TABLE, DRIFT, POST).stream().map(id -> rules.mission(id).reward().archive()).toList());
    }

    @Test
    void nothingFromActTwoBeforeTheCharter() {
        GameState s = game("SOL");
        Map<String, Mission.Saved> saved = new HashMap<>();
        for (String id : ACT_ONE.subList(0, 3)) saved.put(id, new Mission.Saved(Mission.Status.DONE, 0, 0, 0.0));
        s.story.missions.restore(new Missions.Saved(saved, Map.of()));

        tick(s);

        assertFalse(TABLE.equals(shown(s)));
    }

    @Test
    void sorensenOffersTheLongTableOnceTheCharterIsSigned() {
        GameState s = game("SOL");

        tick(s);

        assertEquals(TABLE, shown(s));
    }

    @Test
    void noActTwoMissionInFreePlay() {
        GameState s = game("SOL");
        s.mode = GameMode.FREE_PLAY;

        tick(s);

        assertNull(shown(s));
    }

    @ParameterizedTest
    @CsvSource({"1.0, 1, true", "1.0, 0, false", "0.5, 1, false", "0.5, 2, true", "0.0, 3, true"})
    void theDriveIsReadyWithATankAndASpareForTheWayBack(double tank, int spare, boolean ready) {
        GameState s = game("SOL");
        xenon(s, tank, spare);
        InductionRules.Goal goal = new InductionRules.Goal(GoalKind.DRIVE_READY, null, 0);

        assertEquals(ready, GoalKind.DRIVE_READY.met(s, goal, null));
    }

    @Test
    void theLongTableRunsFromTheCoreToTauCetiAndItsRaids() {
        GameState s = game("SOL");
        xenon(s, 1.0, 0);
        tick(s);
        s.story.missions.take(s, TABLE);
        int credits = s.credits;
        double holdouts = s.story.reputation.of("HOLDOUTS");

        TestGames.give(s.ship.inventory, "EL_FE", 20);
        tick(s);
        tick(s);
        assertEquals("drive", s.story.missions.shown().current().id());
        xenon(s, 1.0, 1);
        tick(s);
        jump(s, "TAU_CETI");
        atMarket(s, "TAU_CETI_MARKET");
        s.story.missions.deliver(s);
        assertEquals(credits + 3000, s.credits);
        driveOffRaid(s);
        driveOffRaid(s);

        assertTrue(s.story.missions.isDone(TABLE));
        assertEquals(credits + 3000 + 25_000, s.credits);
        assertEquals(holdouts + 10, s.story.reputation.of("HOLDOUTS"), 0.5);
        assertTrue(s.discoveries.archive.isUnlocked("quiet_first_winter"));
    }

    @Test
    void rattleWaitsForHalcyonGearBeforeOfferingTheDrift() {
        GameState s = game("SOL", TABLE, POST);
        Map<String, Mission.Saved> saved = new HashMap<>();
        for (String id : List.of("THE_PAPERWORK", "THE_UNDERBID", "THE_CHARTER", TABLE, POST)) {
            saved.put(id, new Mission.Saved(Mission.Status.DONE, 0, 0, 0.0));
        }
        s.story.missions.restore(new Missions.Saved(saved, Map.of()));

        tick(s);

        assertFalse(DRIFT.equals(shown(s)));
    }

    @Test
    void theDriftIsTheStationAtTeideThenTheHauler() {
        GameState s = game("SOL", TABLE, POST);
        tick(s);
        assertEquals(DRIFT, shown(s));
        s.story.missions.take(s, DRIFT);

        jump(s, "TEIDE");
        atMarket(s, "TEIDE_MARKET");
        salvaged(s, "teide_hauler");

        assertTrue(s.story.missions.isDone(DRIFT));
        assertTrue(s.discoveries.archive.isUnlocked("quiet_crew_list"));
    }

    @Test
    void theListeningPostWaitsForTheDriveThenTheSalvage() {
        GameState s = game("SOL", TABLE, DRIFT);
        xenon(s, 1.0, 1);
        tick(s);
        assertEquals(POST, shown(s));
        s.story.missions.take(s, POST);
        int credits = s.credits;

        tick(s);
        jump(s, "VEGA");
        salvaged(s, "vega_listening_post");

        assertTrue(s.story.missions.isDone(POST));
        assertEquals(credits + 30_000, s.credits);
        assertTrue(s.discoveries.archive.isUnlocked("quiet_vega_circular"));
    }

    @Test
    void theDriftIsAScavengerMarketAtTeideSellingXenon() {
        StationRules.Station drift = StationRules.get().stations().get("TEIDE_MARKET");

        assertEquals(List.of("THE DRIFT", "SCAVENGERS", "TEIDE"), List.of(drift.name(), drift.owner(), drift.systemId()));
        assertTrue(drift.sells().containsKey("EL_XE"));
        assertTrue(drift.sellsOnly());
    }
}
