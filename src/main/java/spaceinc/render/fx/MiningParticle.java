package spaceinc.render.fx;

import org.joml.Vector3f;

/**
 * One bit of the mining effect: a spark from the blast, a puff of smoke, or a chunk of rock
 * flying up to the drone. Its place is kept relative to the centre of the body being mined,
 * so the effect travels with the body as it moves along its orbit.
 */
final class MiningParticle {
    enum Kind {
        /** A bright, short-lived fleck thrown out of the blast. */
        SPARK,
        /** Dust and vapour that drifts up off the surface, growing and fading. */
        SMOKE,
        /** A tiny piece of rock that lifts off the surface and is drawn into the drone. */
        CHUNK
    }

    /** A chunk this close to the drone has been taken in. */
    static final float CAUGHT_DISTANCE = 0.18f;
    /** How long a chunk drifts up off the surface before the drone starts pulling it in. */
    static final float CHUNK_LIFT_SECONDS = 0.3f;
    /** How fast a chunk heads for the drone once pulled, in km a second, gaining speed as it goes. */
    private static final float CHUNK_PULL_SPEED = 3.0f;
    private static final float CHUNK_PULL_GAIN = 9.0f;
    private static final float CHUNK_PULL_MAX = 14.0f;
    /** How sharply a chunk turns onto its way to the drone. */
    private static final float CHUNK_STEER = 7.0f;
    private static final float SPARK_DRAG = 2.5f;
    private static final float SMOKE_DRAG = 0.6f;
    /** Slows a chunk as it lifts off, before the drone pulls it in. */
    private static final float CHUNK_LIFT_DRAG = 1.6f;

    final Kind kind;
    /** Position relative to the centre of the body being mined. */
    final Vector3f position;
    final Vector3f velocity;
    final float life;
    final float size;
    /** Fixed at birth; gives each particle its own shape and spin. */
    final float seed;
    float age;

    MiningParticle(Kind kind, Vector3f position, Vector3f velocity, float life, float size, float seed) {
        this.kind = kind;
        this.position = position;
        this.velocity = velocity;
        this.life = life;
        this.size = size;
        this.seed = seed;
    }

    /** How far through its life the particle is, from 0 to 1. */
    float progress() {
        return Math.min(1f, age / life);
    }

    /**
     * Moves the particle on. A chunk is pulled towards the drone once it has lifted off.
     *
     * @param droneAt the drone's position, relative to the same centre
     * @return false once the particle is spent: too old, or a chunk the drone has caught
     */
    boolean step(float dt, Vector3f droneAt) {
        age += dt;
        if (kind == Kind.CHUNK && age > CHUNK_LIFT_SECONDS) pullTowards(droneAt, dt);
        else velocity.mul(Math.max(0f, 1f - drag() * dt));
        position.fma(dt, velocity);
        return age < life && !(kind == Kind.CHUNK && position.distance(droneAt) < CAUGHT_DISTANCE);
    }

    /**
     * Steers a chunk onto a straight path to the drone, faster the longer it has been pulled,
     * so it catches a drone that is circling the body.
     */
    private void pullTowards(Vector3f droneAt, float dt) {
        Vector3f toDrone = new Vector3f(droneAt).sub(position);
        if (toDrone.lengthSquared() < 1e-8f) return;
        float speed = Math.min(CHUNK_PULL_MAX, CHUNK_PULL_SPEED + (age - CHUNK_LIFT_SECONDS) * CHUNK_PULL_GAIN);
        velocity.lerp(toDrone.normalize(speed), 1f - (float) Math.exp(-CHUNK_STEER * dt));
    }

    private float drag() {
        return switch (kind) {
            case SPARK -> SPARK_DRAG;
            case SMOKE -> SMOKE_DRAG;
            case CHUNK -> CHUNK_LIFT_DRAG;
        };
    }
}
