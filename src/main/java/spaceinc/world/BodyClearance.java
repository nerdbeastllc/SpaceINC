package spaceinc.world;

import org.joml.Vector3f;

/**
 * How near things may come to the stars, planets, moons and stations of a system, and a way
 * to move something that has ended up too near, as when a saved game is loaded at another
 * system scale.
 */
public final class BodyClearance {
    static final float STAR_MARGIN = 14f;
    static final float BODY_MARGIN = 8f;
    private static final int PASSES = 8;

    private BodyClearance() {}

    /** True if something of this radius at this point is clear of every star, planet, moon and station. */
    public static boolean isClear(StarSystem system, Vector3f pos, float radius) {
        return !isInside(system, pos, radius);
    }

    /**
     * Moves the point straight out from whatever body it is too near, flat in the plane of
     * the system, until it is clear of them all or the passes run out. Does nothing to a
     * point that is already clear.
     */
    public static void pushOut(StarSystem system, Vector3f pos, float radius) {
        for (int pass = 0; pass < PASSES && !isClear(system, pos, radius); pass++) {
            for (StarSystem.StarBody star : system.stars) {
                moveClear(pos, star.position, star.starType.radius + radius + STAR_MARGIN);
            }
            for (StarSystem.Planet planet : system.planets) {
                moveClear(pos, planet.position, planet.radius + radius + BODY_MARGIN);
                for (StarSystem.Moon moon : planet.moons) {
                    moveClear(pos, moon.position, moon.radius + radius + BODY_MARGIN);
                }
            }
            for (StarSystem.MarketStation station : system.marketStations) {
                moveClear(pos, station.position, station.radius + radius + BODY_MARGIN);
            }
        }
    }

    private static boolean isInside(StarSystem system, Vector3f pos, float radius) {
        for (StarSystem.StarBody star : system.stars) {
            if (pos.distance(star.position) < star.starType.radius + radius + STAR_MARGIN) return true;
        }
        for (StarSystem.Planet planet : system.planets) {
            if (pos.distance(planet.position) < planet.radius + radius + BODY_MARGIN) return true;
            for (StarSystem.Moon moon : planet.moons) {
                if (pos.distance(moon.position) < moon.radius + radius + BODY_MARGIN) return true;
            }
        }
        for (StarSystem.MarketStation station : system.marketStations) {
            if (pos.distance(station.position) < station.radius + radius + BODY_MARGIN) return true;
        }
        return false;
    }

    private static void moveClear(Vector3f pos, Vector3f center, float minDistance) {
        float dx = pos.x - center.x;
        float dz = pos.z - center.z;
        float flat = (float) Math.sqrt(dx * dx + dz * dz);
        // A point in the plane is moved along it; one above or below, only as far as it must go up or down.
        float dy = pos.y - center.y;
        if (Math.sqrt(flat * flat + dy * dy) >= minDistance) return;
        float needed = (float) Math.sqrt(Math.max(0f, minDistance * minDistance - dy * dy)) + 0.01f;
        if (flat < 1e-3f) {
            pos.x = center.x + needed;
            pos.z = center.z;
        } else {
            pos.x = center.x + dx / flat * needed;
            pos.z = center.z + dz / flat * needed;
        }
    }
}
