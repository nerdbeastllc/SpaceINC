package spaceinc.combat.hostiles;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HostileSteeringTest {
    private final GameState s = TestGames.in("VEGA");

    private Hostile hostile(int tier, Vector3f at) {
        return HostileBrainTest.hostile(s, tier, Hostile.Mode.RAID, at);
    }

    private void fly(Hostile h, float seconds) {
        for (float t = 0f; t < seconds; t += 0.05f) HostileSteering.update(s, h, s.combat.hostiles.all(), 0.05f);
    }

    @Test
    void itSettlesIntoACircleAtItsHoldRadius() {
        Hostile h = hostile(2, new Vector3f(s.ship.position).add(150f, 0f, 0f));
        h.prey = new ShipPrey(s.ship);
        h.doing = Hostile.Doing.CHASE;

        fly(h, 40f);

        float radius = HostileSteering.holdRadius(h);
        assertEquals(h.reach() * 0.7, radius, 1e-3);
        assertEquals(radius, h.position.distance(s.ship.position), 3f);
        assertTrue(h.velocity.length() > 1f, "still circling");
    }

    @Test
    void aTierOneScavengerFliesStraightIn() {
        Hostile h = hostile(1, new Vector3f());

        assertEquals(h.reach() * HostileSteering.STRAIGHT_IN_SHARE, HostileSteering.holdRadius(h), 1e-3);
    }

    @Test
    void aSightingWatchesFromAfar() {
        Hostile h = HostileBrainTest.hostile(s, 1, Hostile.Mode.SIGHTING, new Vector3f());

        assertEquals(HostileSteering.WATCH_RADIUS, HostileSteering.holdRadius(h));
    }

    @Test
    void itNeverFliesFasterThanItsHull() {
        Hostile h = hostile(1, new Vector3f(s.ship.position).add(300f, 0f, 0f));
        h.prey = new ShipPrey(s.ship);

        fly(h, 10f);

        assertTrue(h.velocity.length() <= h.hull.build().speed() + 1e-3f);
    }

    @Test
    void aFleeingShipRunsAndLeavesTheSystem() {
        Hostile h = hostile(1, new Vector3f(s.ship.position).add(20f, 0f, 0f));
        h.doing = Hostile.Doing.FLEE;

        fly(h, 30f);

        assertTrue(h.departed);
        assertTrue(h.position.distance(s.ship.position) > HostileSteering.LEAVE_DISTANCE);
    }

    @Test
    void wingmenKeepApart() {
        Hostile a = hostile(1, new Vector3f(0f, 0f, 0f));
        Hostile b = hostile(1, new Vector3f(2f, 0f, 0f));

        Vector3f push = HostileSteering.separation(a, List.of(a, b));

        assertTrue(push.x < 0f, "pushed away " + push);
    }
}
