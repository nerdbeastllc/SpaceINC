package spaceinc.ship;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.TargetInfo;
import spaceinc.testsupport.WorldTestSupport;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutopilotTest {
    private static final float STEP = 0.05f;
    private static final float RADIUS = 5f;
    private static final float TRACK = RADIUS + Autopilot.ORBIT_ALTITUDE;
    private static final float TOP_SPEED = 20f;
    private static final float BRAKE = 18f;

    private final Vector3f centre = new Vector3f(100f, 3f, 100f);
    private final Autopilot autopilot = new Autopilot();

    private TargetInfo body() {
        return new TargetInfo("ROCK", "TEST", List.of(), "NONE", RADIUS, () -> centre);
    }

    private Vector3f velocityAt(float offsetX, float offsetY, float offsetZ) {
        Vector3f ship = new Vector3f(centre).add(offsetX, offsetY, offsetZ);
        return autopilot.desiredVelocity(ship, STEP, TOP_SPEED, BRAKE);
    }

    private static Drone drone() {
        return new Drone(1, DroneType.fromItemId("DRONE_MINING"), "SOL", new Vector3f(100f, 0f, 0f));
    }

    @Test
    void anIdleAutopilotIsManual() {
        assertFalse(autopilot.isActive());
        assertEquals("MANUAL", autopilot.modeLabel());
    }

    @Test
    void engagingAndDisengaging() {
        autopilot.engage(body());
        assertTrue(autopilot.isActive());
        assertEquals("AUTOPILOT", autopilot.modeLabel());

        autopilot.disengage();

        assertFalse(autopilot.isActive());
        assertEquals("MANUAL", autopilot.modeLabel());
    }

    @Test
    void aDistantTargetIsApproachedAtTopSpeed() {
        autopilot.engage(body());

        Vector3f velocity = velocityAt(500f, 0f, 0f);

        WorldTestSupport.assertNear(new Vector3f(-TOP_SPEED, 0f, 0f), velocity, 0.001f);
        assertEquals("AUTOPILOT", autopilot.modeLabel());
    }

    @Test
    void theShipBrakesAsItNearsTheOrbitTrack() {
        autopilot.engage(body());

        Vector3f velocity = velocityAt(TRACK + 16f, 0f, 0f);

        // 16 km short of the track, the speed it can still stop from with 60% of its brakes.
        assertEquals((float) -Math.sqrt(2 * 0.6 * BRAKE * 16), velocity.x, 0.001f);
        assertEquals(0f, velocity.z, 0.001f);
    }

    @Test
    void onTheTrackTheShipCircles() {
        autopilot.engage(body());

        Vector3f velocity = velocityAt(TRACK, 0f, 0f);

        WorldTestSupport.assertNear(new Vector3f(0f, 0f, 6f), velocity, 0.001f);
        assertEquals("ORBIT", autopilot.modeLabel());
    }

    @Test
    void orbitingAtWeaponRangeCirclesFaster() {
        autopilot.engageAtRange(body(), 30f, Autopilot.RangeMode.ORBIT);

        Vector3f velocity = velocityAt(30f, 0f, 0f);

        WorldTestSupport.assertNear(new Vector3f(0f, 0f, Autopilot.COMBAT_ORBIT_SPEED), velocity, 0.001f);
        assertEquals("ORBIT", autopilot.modeLabel());
    }

    @Test
    void keepingAtRangeHoldsStill() {
        autopilot.engageAtRange(body(), 30f, Autopilot.RangeMode.KEEP_AT_RANGE);

        Vector3f velocity = velocityAt(30f, 0f, 0f);

        assertEquals(0f, velocity.length(), 0.001f);
        assertEquals("KEEP RANGE", autopilot.modeLabel());
    }

    @Test
    void aPlainEngageForgetsTheRange() {
        autopilot.engageAtRange(body(), 30f, Autopilot.RangeMode.KEEP_AT_RANGE);
        autopilot.engage(body());

        WorldTestSupport.assertNear(new Vector3f(0f, 0f, 6f), velocityAt(TRACK, 0f, 0f), 0.001f);
    }

    @Test
    void insideTheTrackTheShipBacksOut() {
        autopilot.engage(body());

        Vector3f velocity = velocityAt(0f, 0f, 8f);

        assertTrue(velocity.z > 0f, "outward " + velocity);
        assertTrue(velocity.x < 0f, "circling " + velocity);
    }

    @Test
    void theTrackIsLevelWithTheTarget() {
        autopilot.engage(body());

        Vector3f velocity = velocityAt(TRACK, 40f, 0f);

        assertTrue(velocity.y < -10f, "descends: " + velocity);
    }

    @Test
    void aShipStraightAboveTheCentreStillPicksAWayOut() {
        autopilot.engage(body());

        Vector3f velocity = velocityAt(0f, 0f, 0f);

        assertTrue(velocity.x > 0f && velocity.length() <= TOP_SPEED + 0.001f, "heads out: " + velocity);
    }

    @Test
    void theShipKeepsPaceWithAMovingTarget() {
        autopilot.engage(body());
        centre.add(0f, 0f, 0.4f);

        Vector3f velocity = velocityAt(TRACK, 0f, 0f);

        assertEquals(6f + 0.4f / STEP, velocity.z, 0.001f);
    }

    @Test
    void aFrameOfNoTimeDoesNotBreakTheSpeed() {
        autopilot.engage(body());

        Vector3f velocity = autopilot.desiredVelocity(new Vector3f(centre).add(TRACK, 0f, 0f), 0f, TOP_SPEED, BRAKE);

        assertTrue(Float.isFinite(velocity.length()));
        assertEquals(6f, velocity.z, 0.001f);
    }

    @Test
    void flyingToATargetEndsInASteadyOrbit() {
        Ship ship = new Ship();
        ship.position.set(centre).add(300f, 20f, 40f);
        ship.autopilot.engage(body());

        for (int i = 0; i < 1200; i++) ship.update(STEP, new Vector3f(), false);

        assertEquals("ORBIT", ship.autopilot.modeLabel());
        assertEquals(TRACK, ship.position.distance(centre), 1f);
        assertEquals(6f, ship.velocity.length(), 0.5f);
    }

    @ParameterizedTest
    @EnumSource(value = Drone.State.class, names = {"FOLLOW_SHIP", "WAITING_FOR_PLAYER", "RECALLING"})
    void aDroneOnItsWayToTheShipIsWaitedFor(Drone.State state) {
        Drone drone = drone();
        drone.state = state;
        autopilot.engage(TargetInfo.forDrone(drone));

        Vector3f velocity = autopilot.desiredVelocity(new Vector3f(), STEP, TOP_SPEED, BRAKE);

        assertEquals(new Vector3f(), velocity);
    }

    @Test
    void aDroneAtWorkIsFlownTo() {
        Drone drone = drone();
        drone.state = Drone.State.ORBIT_MINING;
        autopilot.engage(TargetInfo.forDrone(drone));

        Vector3f velocity = autopilot.desiredVelocity(new Vector3f(), STEP, TOP_SPEED, BRAKE);

        assertTrue(velocity.x > 0f, "towards the drone: " + velocity);
    }

    @ParameterizedTest
    @CsvSource({"true, false", "false, true"})
    void onlyTheLossOfTheFollowedDroneReleasesTheAutopilot(boolean sameDrone, boolean stillActive) {
        Drone followed = drone();
        autopilot.engage(TargetInfo.forDrone(followed));

        autopilot.release(sameDrone ? followed : drone());

        assertEquals(stillActive, autopilot.isActive());
    }

    @Test
    void releasingADroneWhileIdleDoesNothing() {
        autopilot.release(drone());

        assertFalse(autopilot.isActive());
    }
}
