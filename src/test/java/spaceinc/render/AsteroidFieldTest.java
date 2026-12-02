package spaceinc.render;

import spaceinc.game.TargetInfo;
import spaceinc.testsupport.WorldTestSupport;
import spaceinc.world.StarSystemConfig;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Where the asteroids are, picking them out and what is told about them. */
class AsteroidFieldTest {
    private static final int BELT = 300;
    private static final int OORT = 200;
    private static final float SPREAD = StarSystemConfig.distanceScale();
    private static final Vector3f DOWN = new Vector3f(0f, -1f, 0f);

    private final AsteroidField field = new AsteroidField(BELT, OORT);

    private TargetInfo rock(AsteroidField from, int index, float time) {
        return from.getTargetInfo(index, () -> time);
    }

    private Vector3f place(int index, float time) {
        return rock(field, index, time).getPosition();
    }

    private static float fromCentre(Vector3f position) {
        return (float) Math.hypot(position.x, position.z);
    }

    @Test
    void bothRingsMakeUpTheField() {
        assertEquals(BELT + OORT, field.getInstanceCount());
    }

    @Test
    void everyGameHasTheSameAsteroids() {
        AsteroidField again = new AsteroidField(BELT, OORT);

        for (int i = 0; i < field.getInstanceCount(); i++) {
            assertEquals(place(i, 50f), rock(again, i, 50f).getPosition(), "asteroid " + i);
        }
    }

    @Test
    void theBeltLiesBetweenItsRadiiAndStaysFlat() {
        for (int i = 0; i < BELT; i++) {
            Vector3f at = place(i, 0f);
            float radius = fromCentre(at);
            assertTrue(radius >= 208f * SPREAD - 0.1f && radius <= 243f * SPREAD + 0.1f, "belt radius " + radius);
            assertTrue(Math.abs(at.y) <= 4.5f * SPREAD, "height " + at.y);
        }
    }

    @Test
    void theOortCloudLiesFarOutside() {
        for (int i = BELT; i < BELT + OORT; i++) {
            Vector3f at = place(i, 0f);
            float radius = fromCentre(at);
            assertTrue(radius >= 910f * SPREAD - 0.1f && radius <= 1225f * SPREAD + 0.1f, "oort radius " + radius);
            assertTrue(Math.abs(at.y) <= 9f * SPREAD, "height " + at.y);
        }
    }

    @Test
    void theBeltIsStoneAndMetalMostlyStone() {
        List<String> belt = IntStream.range(0, BELT).mapToObj(i -> rock(field, i, 0f).category).toList();
        long metal = belt.stream().filter("METALLIC ASTEROID"::equals).count();

        assertEquals(BELT, metal + belt.stream().filter("STONY ASTEROID"::equals).count());
        assertTrue(metal > BELT * 0.2 && metal < BELT * 0.45, "metallic " + metal);
    }

    @Test
    void theOortCloudIsAllIce() {
        for (int i = BELT; i < BELT + OORT; i++) {
            assertEquals("ICY PLANETESIMAL", rock(field, i, 0f).category);
        }
    }

    @Test
    void asteroidsAreNumberedFromOne() {
        TargetInfo first = rock(field, 0, 0f);
        TargetInfo comet = rock(field, BELT, 0f);

        assertTrue(first.name.endsWith(" #0001"), first.name);
        assertEquals("OORT COMET #0301", comet.name);
        assertEquals("UNCLAIMED", first.faction);
        assertTrue(first.radius >= 0.28f * StarSystemConfig.bodyScale() * 0.72f, "radius " + first.radius);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 17, BELT - 1, BELT, BELT + OORT - 1})
    void asteroidsCircleTheStarAsTimePasses(int index) {
        Vector3f start = place(index, 0f);

        Vector3f later = place(index, 5000f);

        assertEquals(fromCentre(start), fromCentre(later), 0.1f);
        assertEquals(start.y, later.y);
        assertTrue(start.distance(later) > 1f);
    }

    @Test
    void aTargetFollowsTheClockItWasGiven() {
        float[] clock = {0f};
        TargetInfo target = field.getTargetInfo(3, () -> clock[0]);
        Vector3f start = target.getPosition();

        clock[0] = 800f;

        assertEquals(place(3, 800f), target.getPosition());
        assertTrue(start.distance(target.getPosition()) > 1f);
    }

    @Test
    void oresArePurerOutsideTheFederation() {
        field.setCoreFederation(true);
        int core = rock(field, 5, 0f).deposits.get(0).purityPercent;
        field.setCoreFederation(false);
        int frontier = rock(field, 5, 0f).deposits.get(0).purityPercent;

        assertTrue(core < 30 && frontier >= 65, core + " and " + frontier);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 42, BELT - 1, BELT + 7})
    void anAsteroidUnderThePointerIsPicked(int index) {
        float time = 1234f;
        Vector3f above = place(index, time).add(0f, 3f, 0f);

        assertEquals(index, field.pick(above, DOWN, time));
    }

    @Test
    void pickingUsesTheTimeGiven() {
        Vector3f above = place(42, 0f).add(0f, 3f, 0f);

        assertTrue(field.pick(above, DOWN, 20_000f) != 42);
    }

    @Test
    void pointingAwayFromEveryAsteroidPicksNothing() {
        Vector3f highUp = new Vector3f(0f, 100_000f, 0f);

        assertEquals(-1, field.pick(highUp, new Vector3f(0f, 1f, 0f), 0f));
    }

    @Test
    void pointingBetweenTheRingsPicksNothing() {
        Vector3f aboveTheStar = new Vector3f(0f, 100f, 0f);

        assertEquals(-1, field.pick(aboveTheStar, DOWN, 0f));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void theNearerOfTwoAsteroidsInLineWins(int nearer) {
        AsteroidField two = new AsteroidField(2, 0);
        Vector3f near = rock(two, nearer, 0f).getPosition();
        Vector3f far = rock(two, 1 - nearer, 0f).getPosition();
        Vector3f toFar = WorldTestSupport.direction(near, far);
        Vector3f origin = new Vector3f(toFar).mul(-20f).add(near);

        assertEquals(nearer, two.pick(origin, toFar, 0f));
    }

    @Test
    void anEmptyFieldHasNothingToPick() {
        AsteroidField none = new AsteroidField(0, 0);

        assertEquals(0, none.getInstanceCount());
        assertEquals(-1, none.pick(new Vector3f(), DOWN, 0f));
    }

    @Test
    void aFieldNeverDrawnCanBeDisposedWithoutGraphics() {
        assertDoesNotThrow(field::dispose);
    }

    @Test
    void asteroidsAreNotJumpGates() {
        assertNull(rock(field, 1, 0f).jumpTargetSystemId);
    }
}
