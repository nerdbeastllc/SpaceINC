package spaceinc.ship;

import spaceinc.game.TargetInfo;
import spaceinc.testsupport.WorldTestSupport;
import spaceinc.world.StarSystemConfig;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Flying the ship and what its fitted modifications do for it. */
class ShipTest {
    private static final float STEP = 0.05f;
    private static final Vector3f NOTHING = new Vector3f();
    private static final Vector3f EAST = new Vector3f(1f, 0f, 0f);

    private final Ship ship = new Ship();

    private void fly(Vector3f input, boolean boost, int frames) {
        for (int i = 0; i < frames; i++) ship.update(STEP, input, boost);
    }

    /** Thrust goes where the ship points, so a ship already facing east gains speed at the full rate. */
    private void faceEast() {
        ship.yaw = (float) Math.PI / 2f;
    }

    private static TargetInfo beacon(Vector3f at) {
        return new TargetInfo("BEACON", "TEST", java.util.List.of(), "NONE", 1f, () -> at);
    }

    @Test
    void aShipStartsAtRestAtTheArrivalPointFacingTheStar() {
        assertEquals(new Vector3f(0f, 0f, 118f * StarSystemConfig.distanceScale()), ship.position);
        assertEquals(Ship.arrivalPoint(), ship.position);
        assertEquals((float) Math.PI, ship.yaw);
        assertFalse(ship.isMoving());
        assertFalse(ship.isAfterburning());
        assertEquals("MANUAL", ship.autopilot.modeLabel());
    }

    @Test
    void theArrivalPointIsAFreshCopy() {
        Ship.arrivalPoint().x = 99f;

        assertEquals(0f, Ship.arrivalPoint().x);
    }

    @ParameterizedTest
    @CsvSource({"false, 20", "true, 44"})
    void thrustAcceleratesUpToTopSpeed(boolean boost, float topSpeed) {
        Vector3f start = new Vector3f(ship.position);

        fly(EAST, boost, 100);

        assertEquals(topSpeed, ship.velocity.length(), 0.001f);
        assertTrue(ship.position.x - start.x > topSpeed * 3f);
        assertEquals(boost, ship.isAfterburning());
    }

    @ParameterizedTest
    @CsvSource({"false, 18", "true, 38"})
    void thrustBuildsSpeedAtTheEnginesRate(boolean boost, float acceleration) {
        faceEast();

        fly(EAST, boost, 4);

        assertEquals(acceleration * 0.2f, ship.velocity.length(), 0.001f);
    }

    @Test
    void theLengthOfTheInputDoesNotMatter() {
        faceEast();

        fly(new Vector3f(7f, 0f, 0f), false, 4);

        assertEquals(3.6f, ship.velocity.x, 0.001f);
    }

    @Test
    void barelyAnyInputIsNoInput() {
        fly(new Vector3f(0.05f, 0f, 0f), true, 4);

        assertEquals(new Vector3f(), ship.velocity);
        assertFalse(ship.isAfterburning());
    }

    @Test
    void theAfterburnerAloneDoesNothing() {
        fly(NOTHING, true, 10);

        assertFalse(ship.isAfterburning());
        assertFalse(ship.isMoving());
    }

    @Test
    void aShipLeftAloneDriftsToAStop() {
        fly(EAST, false, 40);
        float cruising = ship.velocity.length();

        fly(NOTHING, false, 20);

        assertEquals(cruising * (float) Math.exp(-2.2), ship.velocity.length(), 0.01f);
        fly(NOTHING, false, 100);
        assertFalse(ship.isMoving());
        assertEquals(0.15f, ship.thrustLevel, 0.001f);
        assertEquals(0f, ship.bank, 0.001f);
    }

    @ParameterizedTest
    @CsvSource({"false, 1.0", "true, 1.5"})
    void theEnginesGlowMoreUnderThrust(boolean boost, float level) {
        fly(EAST, boost, 40);

        assertEquals(level, ship.thrustLevel, 0.001f);
    }

    @ParameterizedTest
    @CsvSource({"0.4, false", "0.6, true"})
    void creepingCountsAsAtRest(float speed, boolean moving) {
        ship.velocity.set(speed, 0f, 0f);

        assertEquals(moving, ship.isMoving());
    }

    @ParameterizedTest
    @CsvSource({"1, 0", "-1, 0", "0, 1", "0, -1", "1, 1"})
    void theShipTurnsToFaceWhereItIsSteered(float x, float z) {
        fly(new Vector3f(x, 0f, z), false, 100);

        Vector3f heading = new Vector3f((float) Math.sin(ship.yaw), 0f, (float) Math.cos(ship.yaw));
        WorldTestSupport.assertNear(new Vector3f(x, 0f, z).normalize(), heading, 0.001f);
        assertTrue(Math.abs(ship.yaw) <= (float) Math.PI + 0.001f, "yaw stays within a turn: " + ship.yaw);
    }

    /** From either side of due south the short way round crosses the half turn mark. */
    @ParameterizedTest
    @CsvSource({"3.0, -3.0", "-3.0, 3.0"})
    void theShipTurnsTheShortWayRound(float from, float to) {
        ship.yaw = from;
        Vector3f heading = new Vector3f((float) Math.sin(to), 0f, (float) Math.cos(to));

        fly(heading, false, 1);
        assertTrue(Math.abs(ship.yaw) > 3.0f, "still near the half turn: " + ship.yaw);
        fly(heading, false, 100);

        assertEquals(to, ship.yaw, 0.001f);
    }

    @ParameterizedTest
    @CsvSource({"1, -1", "-1, 1"})
    void theShipBanksIntoATurnWithinLimits(float turn, float bankSign) {
        ship.yaw = 0f;

        fly(new Vector3f(turn, 0f, 0f), false, 3);

        assertEquals(bankSign, Math.signum(ship.bank));
        assertTrue(Math.abs(ship.bank) <= 0.55f);
    }

    @ParameterizedTest
    @CsvSource({"10", "-10"})
    void manualFlightReturnsToTheFlightPlane(float height) {
        ship.position.y = height;
        ship.velocity.y = 3f;

        fly(EAST, false, 10);

        assertEquals(Math.signum(height) * 4f, ship.position.y, 0.001f);
        assertEquals(0f, ship.velocity.y);
        fly(EAST, false, 20);
        assertEquals(0f, ship.position.y, 0.001f);
    }

    @Test
    void takingTheControlsDisengagesTheAutopilot() {
        ship.autopilot.engage(beacon(new Vector3f(0f, 0f, 0f)));

        fly(EAST, false, 1);

        assertFalse(ship.autopilot.isActive());
    }

    @Test
    void theAutopilotFliesTheShipWhileTheControlsAreIdle() {
        Vector3f goal = new Vector3f(ship.position).add(200f, 0f, 0f);
        ship.autopilot.engage(beacon(goal));

        fly(NOTHING, false, 80);

        assertTrue(ship.autopilot.isActive());
        assertTrue(ship.position.distance(goal) < 150f);
        assertEquals((float) Math.PI / 2f, ship.yaw, 0.05f);
        assertTrue(ship.thrustLevel > 0.9f, "thrust " + ship.thrustLevel);
    }

    @Test
    void theAfterburnerSpeedsUpTheAutopilot() {
        ship.autopilot.engage(beacon(new Vector3f(ship.position).add(900f, 0f, 0f)));

        fly(NOTHING, true, 80);

        assertTrue(ship.isAfterburning());
        assertTrue(ship.velocity.length() > 30f, "speed " + ship.velocity.length());
    }

    @Test
    void theShipDoesNotSpinWhenTheAutopilotOnlyClimbs() {
        // The orbit track passes straight above the ship, 16 km out from the beacon.
        ship.autopilot.engage(beacon(new Vector3f(ship.position).add(-16f, 30f, 0f)));

        ship.update(0.001f, NOTHING, false);

        assertEquals((float) Math.PI, ship.yaw);
    }

    @ParameterizedTest
    @CsvSource({"MOD_CRUISE_DRIVE, 28, 44, 26, 46, 5.5", "MOD_AFTERBURNER, 20, 62, 32, 52, 5.5",
        "MOD_RCS_GYROS, 20, 44, 18, 38, 8.0"})
    void propulsionModsImproveFlight(String mod, float cruise, float boost, float accel, float boostAccel,
                                     float turn) {
        WorldTestSupport.fit(ship, 0, mod);

        assertEquals(cruise, ship.maxSpeed(false));
        assertEquals(boost, ship.maxSpeed(true));
        assertEquals(accel, ship.acceleration(false));
        assertEquals(boostAccel, ship.acceleration(true));
        assertEquals(turn, ship.turnRate());
    }

    @Test
    void shieldAndHullModsProtectTheShip() {
        assertEquals(0f, ship.maxShieldHp());
        assertEquals(500f, ship.maxHullHp());

        WorldTestSupport.fit(ship, 0, "MOD_SHIELD_GEN_1");
        WorldTestSupport.fit(ship, 1, "MOD_HULL_PLATING");

        assertEquals(250f, ship.maxShieldHp());
        assertEquals(8f, ship.shieldRegen());
        assertEquals(820f, ship.maxHullHp());
    }

    @Test
    void cargoPodsEnlargeTheHoldOnceSynced() {
        WorldTestSupport.fit(ship, 0, "MOD_CARGO_EXPANDER");

        ship.syncFittingStats();

        assertEquals(4500.0, ship.inventory.maxMassKg);
        assertEquals(1750.0, ship.inventory.maxVolumeM3);
    }

    @ParameterizedTest
    @CsvSource({"10, 0.0, true", "10, 2.1, true", "10, 2.3, false", "1000, 23, true", "1000, 25, false"})
    void theShipIsEasierToPickFromFarAway(float height, float aside, boolean hit) {
        Vector3f origin = new Vector3f(ship.position).add(aside, height, 0f);

        assertEquals(hit, ship.hitTest(origin, new Vector3f(0f, -1f, 0f)));
    }

    @Test
    void theShipCannotBePickedBehindTheViewer() {
        Vector3f above = new Vector3f(ship.position).add(0f, 10f, 0f);

        assertFalse(ship.hitTest(above, new Vector3f(0f, 1f, 0f)));
    }

    @Test
    void theModelSitsAtTheShipAndTurnsWithIt() {
        ship.position.set(5f, 6f, 7f);
        ship.yaw = (float) Math.PI / 2f;
        Matrix4f model = ship.getModelMatrix();

        Vector3f nose = model.transformPosition(new Vector3f(0f, 0f, 1f));

        WorldTestSupport.assertNear(new Vector3f(5.95f, 6f, 7f), nose, 0.0001f);
    }

    @Test
    void aShipWhoseTrailWasNeverBuiltCanBeDisposed() {
        assertDoesNotThrow(ship::dispose);
    }
}
