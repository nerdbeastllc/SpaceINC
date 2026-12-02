package spaceinc.render.fx;

import org.joml.Vector3f;

/**
 * The shape of a mining beam's lightning: strands that twist around the straight core
 * of the beam, pinched in to it at both ends, jagged and re-struck many times a second.
 */
final class MiningBeam {
    /** Strands of lightning around each beam. */
    static final int STRANDS = 3;
    /** Points along each strand, from the drone to the surface. */
    static final int POINTS = 16;
    /** How far a strand strays from the core at most, in km. */
    static final float REACH = 0.13f;
    /** Turns each strand makes around the core over the length of the beam. */
    private static final float TWISTS = 2.5f;
    /** How fast the strands spin around the core, in radians a second. */
    private static final float SPIN = 9f;
    /** How many times a second the jagged kinks are struck anew. */
    private static final float RESTRIKES = 22f;
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    private MiningBeam() {}

    /**
     * The points of one strand of lightning, in world space.
     *
     * @param strand which strand, from 0 to {@link #STRANDS} - 1
     * @param time   seconds of game time, which turns and re-strikes the strands
     * @param seed   makes each drone's lightning its own
     */
    static Vector3f[] strand(Vector3f from, Vector3f to, int strand, float time, int seed) {
        Vector3f axis = new Vector3f(to).sub(from);
        Vector3f[] across = across(axis);
        int strike = (int) Math.floor(time * RESTRIKES);
        float turn = time * SPIN + strand * TWO_PI / STRANDS;
        Vector3f[] points = new Vector3f[POINTS];
        for (int i = 0; i < POINTS; i++) {
            float t = i / (POINTS - 1f);
            int kink = hash(seed, strand, i, strike);
            float angle = turn + t * TWISTS * TWO_PI + (unit(kink) - 0.5f) * 1.6f;
            float radius = REACH * pinch(t) * (0.45f + 0.9f * unit(kink >>> 8));
            points[i] = new Vector3f(from).fma(t, axis)
                .fma(radius * (float) Math.cos(angle), across[0])
                .fma(radius * (float) Math.sin(angle), across[1]);
        }
        return points;
    }

    /** 0 at the ends of the beam, rising to 1 in the middle, so the strands meet the core there. */
    static float pinch(float t) {
        return (float) Math.sin(Math.PI * t);
    }

    /** Two directions at right angles to the beam and to each other. */
    private static Vector3f[] across(Vector3f axis) {
        Vector3f along = axis.lengthSquared() > 1e-10f ? new Vector3f(axis).normalize() : new Vector3f(0f, 1f, 0f);
        Vector3f helper = Math.abs(along.y) < 0.9f ? new Vector3f(0f, 1f, 0f) : new Vector3f(1f, 0f, 0f);
        Vector3f first = new Vector3f(along).cross(helper).normalize();
        return new Vector3f[] {first, new Vector3f(along).cross(first).normalize()};
    }

    /** A well-mixed number from its inputs, the same each time for the same inputs. */
    private static int hash(int seed, int strand, int point, int strike) {
        int h = seed * 0x9E3779B1 + strand * 0x85EBCA77 + point * 0xC2B2AE3D + strike * 0x27D4EB2F;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        h *= 0x297A2D39;
        return h ^ (h >>> 15);
    }

    /** The low byte of a hash as a number from 0 to 1. */
    private static float unit(int h) {
        return (h & 0xFF) / 255f;
    }
}
