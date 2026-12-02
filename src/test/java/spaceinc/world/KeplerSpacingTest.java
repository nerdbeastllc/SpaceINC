package spaceinc.world;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeplerSpacingTest {
    private static KeplerSpacing.Orbit orbit(String center, float distance, float speed) {
        return new KeplerSpacing.Orbit(center, distance, speed);
    }

    /** Distance cubed times speed squared, which Kepler's third law keeps constant. */
    private static double keplerConstant(float distance, float speed) {
        return Math.pow(distance, 3) * speed * speed;
    }

    @Test
    void bodiesRoundOneCentreObeyTheThirdLaw() {
        float[] d = KeplerSpacing.distances(List.of(
            orbit("A", 50f, 0.02f), orbit("A", 90f, 0.01f), orbit("A", 300f, 0.002f)));

        double first = keplerConstant(d[0], 0.02f);
        assertEquals(first, keplerConstant(d[1], 0.01f), first * 1e-4);
        assertEquals(first, keplerConstant(d[2], 0.002f), first * 1e-4);
        assertTrue(d[0] < d[1] && d[1] < d[2], "slower bodies are farther out");
    }

    @Test
    void theGroupKeepsItsGeometricMeanSize() {
        float[] d = KeplerSpacing.distances(List.of(
            orbit("A", 50f, 0.02f), orbit("A", 90f, 0.01f), orbit("A", 300f, 0.002f)));

        assertEquals(50.0 * 90.0 * 300.0, (double) d[0] * d[1] * d[2], 50.0 * 90.0 * 300.0 * 1e-4);
    }

    @Test
    void eachCentreIsSpacedByItself() {
        float[] d = KeplerSpacing.distances(List.of(
            orbit("A", 40f, 0.03f), orbit("B", 500f, 0.001f), orbit("A", 60f, 0.02f)));

        assertEquals(500f, d[1], 0.01f, "a body alone round its centre keeps its listed distance");
        double a = keplerConstant(d[0], 0.03f);
        assertEquals(a, keplerConstant(d[2], 0.02f), a * 1e-4);
    }

    @Test
    void theDirectionOfTravelDoesNotMatter() {
        float[] forward = KeplerSpacing.distances(List.of(orbit("A", 40f, 0.03f), orbit("A", 60f, 0.02f)));
        float[] backward = KeplerSpacing.distances(List.of(orbit("A", 40f, 0.03f), orbit("A", 60f, -0.02f)));

        assertArrayEquals(forward, backward);
    }

    @Test
    void noOrbitsGiveNoDistances() {
        assertEquals(0, KeplerSpacing.distances(List.of()).length);
    }
}
