package spaceinc.render.fx;

import org.joml.Vector3f;

import java.util.Random;

/**
 * Makes the particles a mining strike throws up: where on the surface each starts, how
 * fast and which way it flies, how long it lasts and how big it is.
 */
final class MiningSpray {
    private MiningSpray() {}

    /**
     * Where a beam meets the surface, relative to the body's centre.
     *
     * @param point   the spot the beam strikes
     * @param droneAt the drone
     * @param sweep   how fast the spot is moving across the surface
     */
    record Strike(Vector3f point, Vector3f droneAt, Vector3f sweep) {}

    /** A new particle at the strike. */
    static MiningParticle make(MiningParticle.Kind kind, Strike strike, Random random) {
        Vector3f up = new Vector3f(strike.droneAt()).sub(strike.point());
        if (up.lengthSquared() < 1e-8f) up.set(strike.point());
        if (up.lengthSquared() < 1e-8f) up.set(0f, 1f, 0f);
        up.normalize();
        Kit kit = new Kit(strike.point(), up, random);
        return switch (kind) {
            case SPARK -> spark(kit);
            case SMOKE -> smoke(kit);
            case CHUNK -> chunk(kit, strike.sweep());
        };
    }

    /** What every new particle starts from: the strike, the way off the surface, and chance. */
    private record Kit(Vector3f strike, Vector3f up, Random random) {
        float between(float low, float high) {
            return low + random.nextFloat() * (high - low);
        }

        /** A random direction of this length. */
        Vector3f scatter(float length) {
            Vector3f v = new Vector3f(random.nextFloat() - 0.5f, random.nextFloat() - 0.5f, random.nextFloat() - 0.5f);
            return v.lengthSquared() < 1e-8f ? v : v.normalize(length);
        }

        /** A random direction of this length along the surface. */
        Vector3f across(float length) {
            Vector3f v = scatter(1f);
            v.fma(-v.dot(up), up);
            return v.lengthSquared() < 1e-8f ? v : v.normalize(length);
        }

        /** A point on the surface up to this far from the strike, lifted off it a little. */
        Vector3f near(float spread, float lift) {
            return new Vector3f(strike).add(across(between(0f, spread))).fma(lift, up);
        }

        MiningParticle make(MiningParticle.Kind kind, Vector3f at, Vector3f velocity, float life, float size) {
            return new MiningParticle(kind, at, velocity, life, size, random.nextFloat());
        }
    }

    private static MiningParticle spark(Kit kit) {
        Vector3f velocity = new Vector3f(kit.up()).mul(kit.between(0.6f, 1.8f)).add(kit.scatter(kit.between(0.5f, 1.4f)));
        return kit.make(MiningParticle.Kind.SPARK, kit.near(0.03f, 0.02f), velocity,
            kit.between(0.18f, 0.42f), kit.between(0.025f, 0.05f));
    }

    private static MiningParticle smoke(Kit kit) {
        Vector3f velocity = new Vector3f(kit.up()).mul(kit.between(0.15f, 0.4f)).add(kit.across(kit.between(0.05f, 0.2f)));
        return kit.make(MiningParticle.Kind.SMOKE, kit.near(0.08f, 0.04f), velocity,
            kit.between(1.2f, 2.2f), kit.between(0.1f, 0.18f));
    }

    /** A chunk keeps up with the sweeping beam, so the stream of rock rises along it. */
    private static MiningParticle chunk(Kit kit, Vector3f sweep) {
        Vector3f velocity = new Vector3f(kit.up()).mul(kit.between(0.45f, 0.9f)).add(kit.across(kit.between(0.1f, 0.35f)))
            .add(sweep);
        return kit.make(MiningParticle.Kind.CHUNK, kit.near(0.14f, 0.01f), velocity,
            kit.between(3.5f, 4.5f), kit.between(0.035f, 0.075f));
    }
}
