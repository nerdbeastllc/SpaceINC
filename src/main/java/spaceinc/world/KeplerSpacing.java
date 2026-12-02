package spaceinc.world;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Spaces planets by Kepler's third law: for bodies circling the same centre,
 * distance^3 / period^2 is constant, so distance = k * speed^(-2/3).
 *
 * Each centre (a star, or the middle of a multi-star system) gets its own k,
 * chosen so its planets keep the same overall (geometric mean) size as their
 * listed distances.
 */
final class KeplerSpacing {
    /** A planet's listed orbit: what it circles, how far out, and how fast. */
    record Orbit(String center, float listedDistance, float speed) {
        private double periodFactor() {
            return Math.pow(Math.abs(speed), -2.0 / 3.0);
        }
    }

    private KeplerSpacing() {}

    /** The distance of each orbit, in the order given. Speeds must not be zero. */
    static float[] distances(List<Orbit> orbits) {
        Map<String, Double> logK = orbits.stream().collect(Collectors.groupingBy(Orbit::center,
            Collectors.averagingDouble(o -> Math.log(o.listedDistance() / o.periodFactor()))));
        float[] result = new float[orbits.size()];
        for (int i = 0; i < result.length; i++) {
            Orbit o = orbits.get(i);
            result[i] = (float) (Math.exp(logK.get(o.center())) * o.periodFactor());
        }
        return result;
    }
}
