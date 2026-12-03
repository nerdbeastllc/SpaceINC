package spaceinc.combat.threat;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.config.HostileRules;
import spaceinc.config.ItemCatalog;
import spaceinc.config.ThreatRules;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.Difficulty;
import spaceinc.game.GameState;
import spaceinc.items.ModSlotType;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThreatDirectorTest {
    /** A seed whose first roll is low enough to pick a raid in tier 4, where raids come first. */
    static final long RAID_SEED = 4096L;
    private static final double STEP = 0.1;
    private final GameState s = TestGames.sol();
    private final ThreatDirector threat = s.combat.threat;
    private final HostileRules.Calm calm = HostileRules.get().timing().calm();

    @BeforeEach
    void standardDifficulty() {
        s.settings.setDifficulty(Difficulty.STANDARD);
    }

    private void at(double minutes) {
        s.playClock.restore(minutes * 60.0);
    }

    private Drone drone() {
        Drone d = new Drone(s.nextDroneId++, DroneType.fromItemId("DRONE_MINING"), "SOL",
            new Vector3f(s.ship.position).add(30f, 0f, 0f));
        s.deployedDrones.add(d);
        return d;
    }

    private void arm() {
        s.ship.fitting.fit(ModSlotType.WEAPON, 0, ItemCatalog.get().mods.get("MOD_PULSE_LASER"));
        s.combat.weapons.sync(s.ship.fitting);
    }

    /** Past first contact, with an event due now. */
    private void eventDue() {
        threat.firstContactDone = true;
        at(100.0);
        threat.nextEncounterAt = 0.0;
    }

    @Test
    void theCoreIsCalmAtFirst() {
        drone();
        arm();
        at(calm.calmMinutes() - 1.0);

        threat.update(s, STEP);

        assertTrue(s.combat.hostiles.isEmpty());
        assertTrue(threat.outlook(s).startsWith("SECTOR CALM"));
    }

    @Test
    void afterTheCalmALoneSkiffComesInAfterTheDrones() {
        drone();
        at(calm.calmMinutes() + 1.0);

        threat.update(s, STEP);

        assertEquals(1, s.combat.hostiles.all().size());
        Hostile skiff = s.combat.hostiles.all().get(0);
        assertEquals(Hostile.Mode.RAID, skiff.mode);
        assertEquals(Hostile.Doing.INBOUND, skiff.doing);
        assertTrue(s.statusMsg.startsWith("SCAVENGER INBOUND"), s.statusMsg);
        assertFalse(threat.firstContactDone);
    }

    @Test
    void withNoDronesOutThereIsNothingToSight() {
        at(calm.calmMinutes() + 1.0);

        threat.update(s, STEP);

        assertTrue(s.combat.hostiles.isEmpty());
    }

    @Test
    void anArmedShipMeetsScavengersOnceTheSightingsAreOver() {
        arm();
        at(calm.sightingsEnd());

        threat.update(s, STEP);

        assertTrue(threat.firstContactDone);
        assertEquals(2, s.combat.hostiles.all().size());
        assertTrue(s.statusMsg.startsWith("FIRST CONTACT"));
    }

    @Test
    void anUnarmedShipMeetsThemLater() {
        at(calm.sightingsEnd() + 1.0);
        threat.update(s, STEP);
        assertFalse(threat.firstContactDone);

        at(calm.firstContactMinutes());
        threat.update(s, STEP);
        assertTrue(threat.firstContactDone);
    }

    @Test
    void aRelaxedGameStaysCalmLonger() {
        s.settings.setDifficulty(Difficulty.RELAXED);
        drone();
        at(calm.calmMinutes() + 1.0);

        threat.update(s, STEP);

        assertTrue(s.combat.hostiles.isEmpty());
        assertTrue(threat.outlook(s).startsWith("SECTOR CALM"));
    }

    @Test
    void afterFirstContactEventsComeOnTheTiersTimer() {
        drone();
        threat.firstContactDone = true;
        at(100.0);
        threat.nextEncounterAt = 100.0 * 60.0 + 1.0;

        threat.update(s, STEP);
        assertTrue(s.combat.hostiles.isEmpty());

        at(100.1);
        threat.update(s, STEP);
        assertFalse(s.combat.hostiles.isEmpty());
        double wait = threat.nextEncounterAt - 100.1 * 60.0;
        assertTrue(wait >= 20.0 * 60.0 - 1e-6 && wait <= 60.0 * 60.0 + 1e-6, "waits " + wait);
    }

    @Test
    void wavesInSolComeTwentyMinutesToAnHourApartAtRandom() {
        assertWaitsBetween(s, 20.0, 60.0);
    }

    @Test
    void theOtherCoreSystemsKeepTheirTiersWait() {
        assertWaitsBetween(TestGames.in("CENTAURI"), 3.0, 10.0);
    }

    /** The shortest and longest of many waits lie just inside these minutes. */
    private static void assertWaitsBetween(GameState game, double leastMinutes, double mostMinutes) {
        double least = Double.MAX_VALUE;
        double most = 0.0;
        for (int i = 0; i < 2000; i++) {
            double wait = ThreatDirector.interval(game) / 60.0;
            least = Math.min(least, wait);
            most = Math.max(most, wait);
        }
        double slack = (mostMinutes - leastMinutes) * 0.1;

        assertTrue(least >= leastMinutes && least < leastMinutes + slack, "shortest " + least);
        assertTrue(most <= mostMinutes && most > mostMinutes - slack, "longest " + most);
    }

    @Test
    void noSecondSightingComesInSolWithinTwentyMinutes() {
        drone();
        at(calm.calmMinutes() + 1.0);
        threat.update(s, STEP);
        assertEquals(1, s.combat.hostiles.all().size());
        s.combat.hostiles.clear();

        at(calm.calmMinutes() + 1.0 + calm.sightingEvery());
        threat.update(s, STEP);

        assertTrue(s.combat.hostiles.isEmpty());
    }

    @Test
    void aSightingSetsTheTwentyMinuteFloor() {
        drone();
        at(calm.calmMinutes() + 1.0);

        threat.update(s, STEP);

        assertEquals(20.0 * 60.0, threat.nextEncounterAt - s.playClock.seconds(), 1e-6);
    }

    @Test
    void heatDoesNotShortenTheWaitBetweenWaves() {
        s.combat.random.setSeed(3);
        double cold = ThreatDirector.interval(s);
        s.combat.heat.add("SOL", 100.0);
        s.combat.random.setSeed(3);

        assertEquals(cold, ThreatDirector.interval(s), 1e-6);
    }

    @Test
    void nothingNewComesWhileHostilesAreHere() {
        eventDue();
        threat.raid(s);
        int here = s.combat.hostiles.all().size();
        threat.nextEncounterAt = 0.0;

        threat.update(s, STEP);

        assertEquals(here, s.combat.hostiles.all().size());
    }

    @Test
    void theNextWaveIsTimedFromTheEndOfAFight() {
        eventDue();
        threat.raid(s);
        threat.update(s, STEP);
        s.combat.hostiles.clear();

        threat.update(s, STEP);

        double wait = threat.nextEncounterAt - 100.0 * 60.0;
        assertTrue(wait >= 20.0 * 60.0 - 1e-6 && wait <= 60.0 * 60.0 + 1e-6, "waits " + wait);
    }

    @Test
    void nothingNewComesWhileAStationWindowIsOpen() {
        eventDue();
        drone();
        s.marketMode = "BUY";

        threat.update(s, STEP);

        assertTrue(s.combat.hostiles.isEmpty());
    }

    @Test
    void aPeacefulGameHasNoEvents() {
        eventDue();
        drone();
        s.settings.setDifficulty(Difficulty.PEACEFUL);

        threat.update(s, STEP);

        assertTrue(s.combat.hostiles.isEmpty());
        assertEquals("PEACEFUL", threat.outlook(s));
    }

    @Test
    void aTowLeavesTheSystemAloneForAWhile() {
        eventDue();
        drone();
        threat.grantGrace("SOL", s.playClock.seconds());

        threat.update(s, STEP);
        assertTrue(s.combat.hostiles.isEmpty());

        at(100.0 + HostileRules.get().timing().graceMinutes());
        threat.update(s, STEP);
        assertFalse(s.combat.hostiles.isEmpty());
    }

    @Test
    void aFrontierRaidIsAnnouncedThenComes() {
        GameState frontier = TestGames.in("RIGEL");
        frontier.settings.setDifficulty(Difficulty.STANDARD);
        ThreatDirector director = frontier.combat.threat;
        double first = HostileRules.get().timing().frontierFirstMinutes() * 60.0;
        assertEquals(first, director.nextEncounterAt, 1e-6);

        frontier.playClock.restore(first);
        director.ambushIn = -1.0;
        // A first roll of 0.098 picks the raid, the heaviest of the tier's events.
        frontier.combat.random.setSeed(RAID_SEED);
        director.update(frontier, STEP);

        assertTrue(frontier.combat.hostiles.isEmpty());
        assertNotNull(director.pending.get("RIGEL"));
        assertTrue(director.outlook(frontier).startsWith("RAID INBOUND 01:30 FROM BEARING"), director.outlook(frontier));

        director.update(frontier, ThreatRules.get().pacing().raidWarningSeconds());

        assertNull(director.pending.get("RIGEL"));
        assertFalse(frontier.combat.hostiles.isEmpty());
        assertTrue(frontier.statusMsg.contains("RAID"), frontier.statusMsg);
    }

    @Test
    void aRaidsCountdownWaitsWhileThePlayerIsAway() {
        PendingRaid raid = new PendingRaid(60.0, 20.0, 0.0);
        threat.pending.put("VEGA", raid);

        threat.update(s, 10.0);

        assertEquals(60.0, raid.secondsLeft);
    }

    @Test
    void aTowCallsOffARaid() {
        threat.pending.put("SOL", new PendingRaid(60.0, 20.0, 0.0));

        threat.grantGrace("SOL", 0.0);

        assertTrue(threat.pending.isEmpty());
    }

    @Test
    void arrivingInTheCoreDelaysTheNextEvent() {
        at(100.0);
        threat.nextEncounterAt = 0.0;

        threat.arrive(s);

        assertEquals(100.0 * 60.0 + ThreatDirector.ARRIVAL_SECONDS, threat.nextEncounterAt, 1e-6);
    }

    @Test
    void aCombatDroneCountsAsArmed() {
        assertFalse(ThreatDirector.isArmed(s));

        s.deployedDrones.add(new Drone(9, DroneType.fromItemId("DRONE_COMBAT"), "SOL", new Vector3f()));

        assertTrue(ThreatDirector.isArmed(s));
    }

    @Test
    void theOutlookCountsHostiles() {
        HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, new Vector3f());

        assertEquals("1 HOSTILE IN SYSTEM", threat.outlook(s));
    }
}
