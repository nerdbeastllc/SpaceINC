package spaceinc.render;

import spaceinc.testsupport.WorldTestSupport;

import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IsometricCameraTest {
    private static final float WIDTH = 1440f;
    private static final float HEIGHT = 900f;
    /** Long enough for every glide to finish in one step. */
    private static final float SETTLE = 100f;

    private final IsometricCamera camera = new IsometricCamera();
    private final Vector3f target = new Vector3f(10f, 0f, -20f);

    @BeforeEach
    void settle() {
        settle(target);
    }

    private void settle(Vector3f on) {
        camera.update(SETTLE, on, WIDTH / HEIGHT);
    }

    @Test
    void theCameraLooksDownOnItsTargetFromItsDistance() {
        assertEquals(target, camera.getFocusPos());
        assertEquals(36f, camera.getDistance());
        assertEquals(36f, camera.getEyePos().distance(target), 0.001f);
        assertTrue(camera.getEyePos().y > target.y + 20f);
    }

    @Test
    void theCameraGlidesTowardsANewTarget() {
        Vector3f next = new Vector3f(110f, 0f, -20f);

        camera.update(0.1f, next, WIDTH / HEIGHT);

        float travelled = camera.getFocusPos().x - target.x;
        assertEquals(100f * (1f - (float) Math.exp(-0.8)), travelled, 0.01f);
    }

    @Test
    void theTargetAppearsInTheMiddleOfTheScreen() {
        Vector4f clip = new Vector4f(target, 1f).mul(camera.getView()).mul(camera.getProjection());

        assertEquals(0f, clip.x / clip.w, 0.001f);
        assertEquals(0f, clip.y / clip.w, 0.001f);
    }

    @Test
    void theRayThroughTheMiddlePointsAtTheTarget() {
        Vector3f origin = new Vector3f();
        Vector3f direction = new Vector3f();

        camera.screenToRay(WIDTH / 2, HEIGHT / 2, WIDTH, HEIGHT, origin, direction);

        assertEquals(1f, direction.length(), 0.0001f);
        WorldTestSupport.assertNear(WorldTestSupport.direction(camera.getEyePos(), target), direction, 0.001f);
        assertTrue(origin.distance(camera.getEyePos()) < 1f, "starts at the near plane");
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "1440, 900", "720, 450", "300, 700"})
    void aScreenPointOnTheFlightPlaneProjectsBackToItself(float x, float y) {
        Vector3f ground = camera.screenToPlane(x, y, WIDTH, HEIGHT, 2f);

        assertNotNull(ground);
        assertEquals(2f, ground.y);
        Vector4f clip = new Vector4f(ground, 1f).mul(camera.getView()).mul(camera.getProjection());
        assertEquals(x, (clip.x / clip.w + 1f) * WIDTH / 2f, 0.5f);
        assertEquals(y, (1f - clip.y / clip.w) * HEIGHT / 2f, 0.5f);
    }

    @Test
    void thereIsNoPlanePointAboveTheHorizon() {
        camera.orbit(0f, -10f);
        settle(target);

        assertNull(camera.screenToPlane(WIDTH / 2, 0f, WIDTH, HEIGHT, 0f));
    }

    @Test
    void aRayThatNeverMeetsThePlaneGivesNoPoint() {
        camera.orbit(0f, -10f);
        settle(target);
        // The lowest pitch is 0.12 radians and half the field of view is 21 degrees, so one row
        // of the screen looks exactly level.
        float level = HEIGHT / 2f * (1f - (float) (Math.tan(0.12) / Math.tan(Math.toRadians(21))));
        Vector3f direction = new Vector3f();
        camera.screenToRay(WIDTH / 2, level, WIDTH, HEIGHT, new Vector3f(), direction);

        assertEquals(0f, direction.y, 1e-5f);
        assertNull(camera.screenToPlane(WIDTH / 2, level, WIDTH, HEIGHT, 0f));
    }

    @ParameterizedTest
    @CsvSource({"-10, 0.12", "10, 1.42"})
    void thePitchStaysWithinLimits(float turn, float pitch) {
        camera.orbit(0f, turn);
        settle(target);

        float height = camera.getEyePos().y - target.y;
        assertEquals(36f * (float) Math.sin(pitch), height, 0.001f);
    }

    @Test
    void turningCirclesTheTarget() {
        Vector3f before = new Vector3f(camera.getEyePos());

        camera.orbit((float) Math.PI, 0f);
        settle(target);

        Vector3f after = camera.getEyePos();
        assertEquals(before.y, after.y, 0.001f);
        assertEquals(2 * target.x - before.x, after.x, 0.001f);
        assertEquals(2 * target.z - before.z, after.z, 0.001f);
    }

    @Test
    void forwardAndRightAreLevelAndSquare() {
        Vector3f forward = camera.getForwardXZ();
        Vector3f right = camera.getRightXZ();

        assertEquals(0f, forward.y);
        assertEquals(1f, forward.length(), 0.0001f);
        assertEquals(0f, forward.dot(right), 0.0001f);
        // Right of someone facing forward with the sky above is forward x up.
        WorldTestSupport.assertNear(new Vector3f(forward).cross(0f, 1f, 0f), right, 0.0001f);
    }

    @Test
    void aCameraThatHasNotBeenPlacedFacesNegativeZ() {
        assertEquals(new Vector3f(0f, 0f, -1f), new IsometricCamera().getForwardXZ());
    }

    @ParameterizedTest
    @CsvSource({"1, 31.68", "-1, 40.909"})
    void theWheelZoomsInAndOut(float wheel, float zoom) {
        camera.zoom(wheel);

        assertEquals(zoom, camera.getZoom(), 0.001f);
    }

    @Test
    void theCameraGlidesToItsZoom() {
        camera.zoom(-5f);

        camera.update(0.05f, target, WIDTH / HEIGHT);

        assertTrue(camera.getDistance() > 36f && camera.getDistance() < camera.getZoom());
    }

    @ParameterizedTest
    @CsvSource({"1000, 4.5", "-1000, 28000"})
    void theZoomStaysWithinLimits(float wheel, float limit) {
        camera.zoom(wheel);

        assertEquals(limit, camera.getZoom(), 0.001f);
    }

    @ParameterizedTest
    @CsvSource({"0.5, 12, 4.5", "2, 12, 4.5", "10, 50, 13", "100, 500, 130"})
    void framingAnObjectZoomsToItsSizeAndKeepsTheCameraOutside(float radius, float zoom, float closest) {
        camera.frame(radius);
        assertEquals(zoom, camera.getZoom(), 0.001f);

        camera.zoom(1000f);

        assertEquals(closest, camera.getZoom(), 0.001f);
    }

    @Test
    void restoringTheZoomLiftsTheLimitOfAFramedObject() {
        camera.frame(100f);

        camera.restoreZoom(6f);

        assertEquals(6f, camera.getZoom());
    }

    @Test
    void theNearPlaneMovesOutWithTheZoom() {
        camera.restoreZoom(20_000f);
        settle(target);
        Vector3f origin = new Vector3f();

        camera.screenToRay(WIDTH / 2, HEIGHT / 2, WIDTH, HEIGHT, origin, new Vector3f());

        assertEquals(200f, origin.distance(camera.getEyePos()), 1f);
    }
}
