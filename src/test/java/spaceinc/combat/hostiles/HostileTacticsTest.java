package spaceinc.combat.hostiles;

import spaceinc.combat.allies.DroneDamageTest;
import spaceinc.combat.defence.StructureDamageTest;
import spaceinc.config.HostileRules;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HostileTacticsTest {
    private final GameState s = TestGames.sol();

    private Hostile ship(String hull, int tier, float km) {
        return FrontierTestShips.ship(s, hull, tier, FrontierTestShips.fromShip(s, km));
    }

    @Test
    void aWornShieldPullsBackUntilItRecharges() {
        Hostile h = ship("RAIDER", 3, 40f);
        h.prey = new ShipPrey(s.ship);
        h.hitpoints.restore(h.capacity().shield() * 0.9, 0.0);

        assertTrue(HostileTactics.regroups(h));
        assertEquals(Hostile.Doing.REGROUP, h.doing);

        h.hitpoints.restore(h.capacity().shield() * 0.5, 0.0);
        assertTrue(HostileTactics.regroups(h));

        h.hitpoints.restore(0.0, 0.0);
        assertFalse(HostileTactics.regroups(h));
        assertEquals(Hostile.Doing.CHASE, h.doing);
    }

    @Test
    void aHullWithNoShieldNeverRegroups() {
        Hostile h = ship("SKIFF", 3, 40f);
        h.prey = new ShipPrey(s.ship);
        h.hitpoints.restore(0.0, 100.0);

        assertFalse(HostileTactics.regroups(h));
    }

    @Test
    void aRegroupingHostileBacksOffBeyondItsReach() {
        Hostile h = ship("RAIDER", 3, 10f);
        h.prey = new ShipPrey(s.ship);
        h.doing = Hostile.Doing.REGROUP;

        Vector3f wanted = HostileSteering.wantedVelocity(s, h);

        assertTrue(wanted.x > 0f, "it should fly away from the ship: " + wanted);
    }

    @Test
    void aBomberGoesForStructures() {
        StructureDamageTest.built(s, StructureType.STORAGE_DEPOT, FrontierTestShips.fromShip(s, 200f));
        DroneDamageTest.deploy(s, "DRONE_MINING", FrontierTestShips.fromShip(s, 160f));
        Hostile bomber = ship("BOMBER", 3, 180f);

        assertInstanceOf(StructurePrey.class, HostileTactics.bestPrey(s, bomber));
    }

    @Test
    void theWeakestNearbyTargetIsWorthMost() {
        Drone whole = DroneDamageTest.deploy(s, "DRONE_MINING", FrontierTestShips.fromShip(s, 120f));
        Drone hurt = DroneDamageTest.deploy(s, "DRONE_MINING", FrontierTestShips.fromShip(s, 140f));
        hurt.hitpoints.restore(0.0, hurt.capacity().hull() * 0.8);
        Hostile h = ship("RAIDER", 3, 130f);

        assertTrue(HostileTactics.score(s, h, new DronePrey(hurt)) > HostileTactics.score(s, h, new DronePrey(whole)));
    }

    @Test
    void aSquadFiresOnItsLeadersTarget() {
        Drone first = DroneDamageTest.deploy(s, "DRONE_MINING", FrontierTestShips.fromShip(s, 60f));
        DroneDamageTest.deploy(s, "DRONE_MINING", FrontierTestShips.fromShip(s, 90f));
        Hostile leader = ship("RAIDER", 5, 80f);
        Hostile wing = ship("RAIDER", 5, 85f);
        leader.squad = 7;
        wing.squad = 7;
        leader.prey = new DronePrey(first);

        assertSame(first, ((DronePrey) HostileTactics.squadTarget(s, wing)).drone());
    }

    @Test
    void aTacklerKeepsItsOwnTarget() {
        Drone first = DroneDamageTest.deploy(s, "DRONE_MINING", FrontierTestShips.fromShip(s, 60f));
        Hostile leader = ship("RAIDER", 5, 80f);
        Hostile tackler = ship("INTERCEPTOR", 5, 85f);
        leader.squad = 7;
        tackler.squad = 7;
        leader.prey = new DronePrey(first);

        assertEquals(null, HostileTactics.squadTarget(s, tackler));
    }

    @Test
    void aCarrierLaunchesItsDronesOnceWhenClose() {
        Hostile carrier = ship("CARRIER", 4, 50f);
        carrier.squad = 3;
        carrier.prey = new ShipPrey(s.ship);

        assertEquals(carrier.hull.launches(), HostileTactics.launchIfClose(s, carrier));
        assertEquals(0, HostileTactics.launchIfClose(s, carrier));

        List<Hostile> drones = s.combat.hostiles.all().stream().filter(h -> h != carrier).toList();
        assertEquals(carrier.hull.launches(), drones.size());
        assertTrue(drones.stream().allMatch(h -> h.squad == 3 && h.role() == HostileRules.Role.DRONE));
    }

    @Test
    void aFarCarrierHoldsItsDrones() {
        Hostile carrier = ship("CARRIER", 4, 150f);
        carrier.prey = new ShipPrey(s.ship);

        assertEquals(0, HostileTactics.launchIfClose(s, carrier));
        assertFalse(carrier.launched);
    }

    @Test
    void aRoamerOnlyFightsWhatComesNear() {
        Drone near = DroneDamageTest.deploy(s, "DRONE_MINING", FrontierTestShips.fromShip(s, 220f));
        DroneDamageTest.deploy(s, "DRONE_MINING", FrontierTestShips.fromShip(s, 320f));
        HostileRules rules = HostileRules.get();
        Hostile roamer = s.combat.hostiles.spawn(rules.hull("RAIDER"), rules.profile(3), Hostile.Mode.ROAM,
            FrontierTestShips.fromShip(s, 250f));

        List<Prey> candidates = HostileTactics.candidates(s, roamer);

        assertEquals(1, candidates.size());
        assertSame(near, ((DronePrey) candidates.get(0)).drone());
    }

    @Test
    void aKiterHoldsAtItsLongestReach() {
        Hostile gunboat = ship("GUNBOAT", 4, 50f);

        assertEquals((float) gunboat.longestReach() * HostileSteering.KITE_SHARE, HostileSteering.holdRadius(gunboat), 1e-4f);
    }

    @Test
    void aRoamerWithNothingToFightCirclesItsHome() {
        HostileRules rules = HostileRules.get();
        Hostile roamer = s.combat.hostiles.spawn(rules.hull("RAIDER"), rules.profile(3), Hostile.Mode.ROAM,
            FrontierTestShips.fromShip(s, 300f));
        roamer.home = FrontierTestShips.fromShip(s, 100f);

        Vector3f wanted = HostileSteering.wantedVelocity(s, roamer);

        assertTrue(wanted.x < 0f, "it should head back toward home: " + wanted);
    }
}
