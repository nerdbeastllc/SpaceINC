package spaceinc.render;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RayPickTest {
    private final Vector3f origin = new Vector3f();
    private final Vector3f east = new Vector3f(1f, 0f, 0f);

    @Test
    void aRayThroughTheCentreReturnsTheDistanceAlongIt() {
        assertEquals(20f, RayPick.distanceAlong(new Vector3f(20f, 0f, 0f), 1f, origin, east), 1e-5f);
    }

    @Test
    void aRayThatMissesReturnsTheLargestFloat() {
        assertEquals(Float.MAX_VALUE, RayPick.distanceAlong(new Vector3f(20f, 0f, 5f), 1f, origin, east));
    }

    @Test
    void somethingBehindTheRayIsMissed() {
        assertEquals(Float.MAX_VALUE, RayPick.distanceAlong(new Vector3f(-20f, 0f, 0f), 1f, origin, east));
    }

    @Test
    void farThingsAreEasierToClick() {
        assertEquals(400f, RayPick.distanceAlong(new Vector3f(400f, 0f, 5f), 1f, origin, east), 0.1f);
    }
}
