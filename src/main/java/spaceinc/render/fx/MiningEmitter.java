package spaceinc.render.fx;

import spaceinc.drones.Drone;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The mining effect of one drone: where its beam strikes, and the sparks, smoke and rock
 * chunks the strike throws up. While the drone mines, the strike makes new particles; once
 * it stops, the beam goes out and the particles already flying finish on their own.
 */
final class MiningEmitter {
    static final float SPARKS_PER_SECOND = 45f;
    static final float SMOKE_PER_SECOND = 9f;
    static final float CHUNKS_PER_SECOND = 10f;
    /** No drone's effect holds more particles than this at once. */
    static final int MAX_PARTICLES = 320;
    /** How far below the drone's centre the beam leaves it. */
    private static final float NOZZLE_DROP = 0.25f;

    private final Random random;
    private final int seed;
    private final List<MiningParticle> particles = new ArrayList<>();
    private final float[] owed = new float[MiningParticle.Kind.values().length];
    /** Centre of the body being mined, in world space. */
    private final Vector3f center = new Vector3f();
    /** The drone's position, relative to that centre. */
    private final Vector3f droneAt = new Vector3f();
    private final Vector3f strike = new Vector3f();
    /** How fast the strike is sweeping across the surface as the drone circles. */
    private final Vector3f sweep = new Vector3f();
    private final Vector3f nozzle = new Vector3f();
    private boolean firing;
    /** False until the strike has been placed once, so the first sweep is not measured from nowhere. */
    private boolean aimed;

    MiningEmitter(int seed) {
        this.seed = seed;
        this.random = new Random(seed);
    }

    /** Fixed for the drone, so its lightning has a shape of its own. */
    int seed() {
        return seed;
    }

    /**
     * Moves the effect on by one step.
     *
     * @param drone the drone, or null when it has gone; then only the flying particles move
     */
    void update(Drone drone, float dt) {
        firing = drone != null && isMining(drone);
        if (drone != null && drone.targetPosSupplier != null) aimAt(drone, dt);
        // A drone that stops and later mines elsewhere must not see the jump as a sweep.
        aimed &= firing;
        if (firing) spawn(dt);
        particles.removeIf(p -> !p.step(dt, droneAt));
    }

    static boolean isMining(Drone drone) {
        return drone.state == Drone.State.ORBIT_MINING && drone.targetPosSupplier != null;
    }

    private void aimAt(Drone drone, float dt) {
        Vector3f before = new Vector3f(strike);
        center.set(drone.resolveTargetPosition());
        droneAt.set(drone.position).sub(center);
        Vector3f up = droneAt.lengthSquared() > 1e-8f ? new Vector3f(droneAt).normalize() : new Vector3f(0f, 1f, 0f);
        strike.set(up).mul(drone.targetRadius);
        if (aimed && dt > 0f) sweep.set(strike).sub(before).div(dt);
        aimed = true;
        nozzle.set(droneAt).fma(-NOZZLE_DROP, up);
    }

    private void spawn(float dt) {
        spawnOwed(MiningParticle.Kind.SPARK, SPARKS_PER_SECOND * dt);
        spawnOwed(MiningParticle.Kind.SMOKE, SMOKE_PER_SECOND * dt);
        spawnOwed(MiningParticle.Kind.CHUNK, CHUNKS_PER_SECOND * dt);
    }

    /** Adds the particles that are due, carrying any fraction of one over to the next step. */
    private void spawnOwed(MiningParticle.Kind kind, float due) {
        owed[kind.ordinal()] += due;
        while (owed[kind.ordinal()] >= 1f) {
            owed[kind.ordinal()] -= 1f;
            if (particles.size() < MAX_PARTICLES) {
                particles.add(MiningSpray.make(kind, new MiningSpray.Strike(strike, droneAt, sweep), random));
            }
        }
    }

    boolean isFiring() {
        return firing;
    }

    /** True once the beam is off and the last particle has gone. */
    boolean isSpent() {
        return !firing && particles.isEmpty();
    }

    List<MiningParticle> particles() {
        return particles;
    }

    /** Centre of the body being mined, in world space; particle positions are relative to it. */
    Vector3f center() {
        return center;
    }

    /** Where the beam leaves the drone, in world space. */
    Vector3f nozzleWorld() {
        return new Vector3f(center).add(nozzle);
    }

    /** Where the beam strikes the surface, in world space. */
    Vector3f strikeWorld() {
        return new Vector3f(center).add(strike);
    }
}
