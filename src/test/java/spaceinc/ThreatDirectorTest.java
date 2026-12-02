package spaceinc;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThreatDirectorTest {
    private final GameState s = TestGames.sol();
    private final ThreatDirector threat = s.combat.threat;
    private final HostileRules.Calm calm = HostileRules.get().timing().calm();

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

    @Test
    void theCoreIsCalmAtFirst() {
        drone();
        arm();
        at(calm.calmMinutes() - 1.0);

        threat.update(s);

        assertTrue(s.combat.hostiles.isEmpty());
        assertTrue(threat.outlook(s).startsWith("SECTOR CALM"));
    }

    @Test
    void afterTheCalmALoneSkiffIsSightedNearTheDrones() {
        drone();
        at(calm.calmMinutes() + 1.0);

        threat.update(s);

        assertEquals(1, s.combat.hostiles.all().size());
        assertEquals(Hostile.Mode.SIGHTING, s.combat.hostiles.all().get(0).mode);
        assertTrue(s.statusMsg.startsWith("SCAVENGER SIGHTED NEAR"), s.statusMsg);
        assertFalse(threat.firstContactDone);
    }

    @Test
    void withNoDronesOutThereIsNothingToSight() {
        at(calm.calmMinutes() + 1.0);

        threat.update(s);

        assertTrue(s.combat.hostiles.isEmpty());
    }

    @Test
    void anArmedShipMeetsScavengersOnceTheSightingsAreOver() {
        arm();
        at(calm.sightingsEnd());

        threat.update(s);

        assertTrue(threat.firstContactDone);
        assertEquals(2, s.combat.hostiles.all().size());
        assertTrue(s.statusMsg.startsWith("FIRST CONTACT"));
    }

    @Test
    void anUnarmedShipMeetsThemLater() {
        at(calm.sightingsEnd() + 1.0);
        threat.update(s);
        assertFalse(threat.firstContactDone);

        at(calm.firstContactMinutes());
        threat.update(s);
        assertTrue(threat.firstContactDone);
    }

    @Test
    void afterFirstContactRaidsComeOnTheTiersTimer() {
        threat.firstContactDone = true;
        at(100.0);
        threat.nextEncounterAt = 100.0 * 60.0 + 1.0;

        threat.update(s);
        assertTrue(s.combat.hostiles.isEmpty());

        at(100.1);
        threat.update(s);
        assertFalse(s.combat.hostiles.isEmpty());
        assertEquals(100.1 * 60.0 + HostileRules.get().timing().encounterMinutes(1) * 60.0, threat.nextEncounterAt, 1e-6);
    }

    @Test
    void nothingNewComesWhileHostilesAreHere() {
        threat.firstContactDone = true;
        at(100.0);
        threat.raid(s);
        int here = s.combat.hostiles.all().size();
        threat.nextEncounterAt = 0.0;

        threat.update(s);

        assertEquals(here, s.combat.hostiles.all().size());
    }

    @Test
    void nothingNewComesWhileAStationWindowIsOpen() {
        threat.firstContactDone = true;
        at(100.0);
        threat.nextEncounterAt = 0.0;
        s.marketMode = "BUY";

        threat.update(s);

        assertTrue(s.combat.hostiles.isEmpty());
    }

    @Test
    void aTowLeavesTheSystemAloneForAWhile() {
        threat.firstContactDone = true;
        at(100.0);
        threat.nextEncounterAt = 0.0;
        threat.grantGrace("SOL", s.playClock.seconds());

        threat.update(s);
        assertTrue(s.combat.hostiles.isEmpty());

        at(100.0 + HostileRules.get().timing().graceMinutes());
        threat.update(s);
        assertFalse(s.combat.hostiles.isEmpty());
    }

    @Test
    void theFrontierIgnoresTheCalm() {
        GameState frontier = TestGames.in("RIGEL");
        double first = HostileRules.get().timing().frontierFirstMinutes() * 60.0;
        assertEquals(first, frontier.combat.threat.nextEncounterAt, 1e-6);

        frontier.playClock.restore(first);
        frontier.combat.threat.update(frontier);

        assertFalse(frontier.combat.hostiles.isEmpty());
        assertTrue(frontier.combat.threat.outlook(frontier).endsWith("IN SYSTEM"));
    }

    @Test
    void arrivingInTheCoreDelaysTheNextRaid() {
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
