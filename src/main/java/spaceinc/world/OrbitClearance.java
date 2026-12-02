package spaceinc.world;

/**
 * Keeps scaled orbits from squeezing bodies into one another. Distances shrink with the
 * player's system scale but body sizes do not, so at small scales an orbit could end up
 * inside the body it circles. Every method returns the wanted distance, or the nearest
 * distance that leaves a gap.
 */
final class OrbitClearance {
    /** Empty space left between two bodies' surfaces at the closest, in km. */
    static final float GAP = 6f;

    private OrbitClearance() {}

    /** A moon's orbit, so that it clears the surface of its planet. */
    static float moon(float wanted, float planetRadius, float moonRadius) {
        return Math.max(wanted, planetRadius + moonRadius + GAP);
    }

    /**
     * Moons of one planet, nearest first, each given a distance outside the one before.
     * The result keeps the order of the wanted distances.
     */
    static float[] moons(float[] wanted, float[] radii, float planetRadius) {
        return outward(wanted, radii, planetRadius);
    }

    /** A station's orbit, clearing its planet's surface. */
    static float station(float wanted, float planetRadius, float stationRadius) {
        return Math.max(wanted, planetRadius + stationRadius + GAP);
    }

    /**
     * Planets circling one star, nearest first, each given a distance clear of the star and
     * of the planet inside it, with that planet's moons. The result keeps the order of the
     * wanted distances. A planet's reach is its radius or its farthest moon, if that is more.
     */
    static float[] planets(float[] wanted, float[] reach, float starRadius) {
        return outward(wanted, reach, starRadius);
    }

    /** Bodies around one centre, nearest first, each placed clear of the one inside it. */
    private static float[] outward(float[] wanted, float[] reach, float innerEdge) {
        float[] result = new float[wanted.length];
        float edge = innerEdge;
        for (int i : nearestFirst(wanted)) {
            result[i] = Math.max(wanted[i], edge + reach[i] + GAP);
            edge = result[i] + reach[i];
        }
        return result;
    }

    /**
     * Stars that circle one centre together, each on its own side, such as a close pair. Their
     * distances grow by one factor, if need be, so that none touch each other and all of them
     * clear whatever lies inside them, out to {@code reach}. The distances stay in proportion.
     */
    static float[] starGroup(float[] wanted, float[] radii, float reach) {
        float factor = 1f;
        for (int a = 0; a < wanted.length; a++) {
            factor = Math.max(factor, growthFor(a, wanted, radii, reach));
        }
        float[] result = new float[wanted.length];
        for (int i = 0; i < result.length; i++) result[i] = wanted[i] * factor;
        return result;
    }

    /** How much star {@code a} needs the group to grow to clear the centre and the stars after it. */
    private static float growthFor(int a, float[] wanted, float[] radii, float reach) {
        // A star at the centre has no distance to grow, so it can only stay where it is.
        float factor = wanted[a] > 0f ? (reach + radii[a] + GAP) / wanted[a] : 1f;
        for (int b = a + 1; b < wanted.length; b++) {
            factor = Math.max(factor, pairGrowth(wanted[a] + wanted[b], radii[a] + radii[b]));
        }
        return factor;
    }

    /** How much two stars this far apart, on opposite sides, need to grow so they do not touch. */
    private static float pairGrowth(float apart, float radii) {
        return apart > 0f ? (radii + GAP) / apart : 1f;
    }

    private static Integer[] nearestFirst(float[] distances) {
        Integer[] order = new Integer[distances.length];
        for (int i = 0; i < order.length; i++) order[i] = i;
        java.util.Arrays.sort(order, java.util.Comparator.comparingDouble(i -> distances[i]));
        return order;
    }
}
