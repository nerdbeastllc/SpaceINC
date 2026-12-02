package spaceinc.render.fx;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How each kind of mining particle moves, and when it is spent. */
class MiningParticleTest {
    private static final float STEP = 1f / 60f;
    private final Vector3f droneAt = new Vector3f(0f, 5f, 0f);

    private static MiningParticle particle(MiningParticle.Kind kind, Vector3f velocity, float life) {
        return new MiningParticle(kind, new Vector3f(), velocity, life, 0.05f, 0.5f);
    }

    /** Steps a particle until it is spent; the seconds that took, or -1 if it lasted the limit. */
    private float lifetime(MiningParticle p, float limit) {
        for (float t = 0f; t < limit; t += STEP) {
            if (!p.step(STEP, droneAt)) return t;
        }
        return -1f;
    }

    @Test
    void aSparkIsSpentWhenItsLifeRunsOut() {
        MiningParticle spark = particle(MiningParticle.Kind.SPARK, new Vector3f(1f, 0f, 0f), 0.3f);

        assertEquals(0.3f, lifetime(spark, 2f), 2 * STEP);
    }

    @Test
    void smokeSlowsDownAsItDrifts() {
        MiningParticle smoke = particle(MiningParticle.Kind.SMOKE, new Vector3f(1f, 0f, 0f), 5f);

        for (int i = 0; i < 60; i++) smoke.step(STEP, droneAt);

        assertTrue(smoke.velocity.length() < 0.6f);
        assertTrue(smoke.position.x > 0.5f);
    }

    @Test
    void aChunkLiftsOffBeforeTheDronePullsItIn() {
        MiningParticle chunk = particle(MiningParticle.Kind.CHUNK, new Vector3f(1f, 0f, 0f), 5f);

        float lift = MiningParticle.CHUNK_LIFT_SECONDS - STEP;
        for (float t = 0f; t < lift; t += STEP) chunk.step(STEP, droneAt);

        // Still heading the way it was thrown, not yet towards the drone above.
        assertEquals(0f, chunk.velocity.y, 1e-6f);
    }

    @Test
    void aChunkIsCaughtByTheDroneLongBeforeItsLifeRunsOut() {
        MiningParticle chunk = particle(MiningParticle.Kind.CHUNK, new Vector3f(1f, 0f, 0f), 5f);

        float caught = lifetime(chunk, 5f);

        assertTrue(caught > 0f && caught < 2.5f, "caught after " + caught);
        assertTrue(chunk.position.distance(droneAt) < MiningParticle.CAUGHT_DISTANCE);
    }

    @Test
    void aChunkCatchesADroneThatIsMovingAway() {
        MiningParticle chunk = particle(MiningParticle.Kind.CHUNK, new Vector3f(), 6f);
        boolean flying = true;
        for (float t = 0f; t < 6f && flying; t += STEP) {
            droneAt.add(5.6f * STEP, 0f, 0f);
            flying = chunk.step(STEP, droneAt);
        }

        assertFalse(flying);
        assertTrue(chunk.position.distance(droneAt) < MiningParticle.CAUGHT_DISTANCE);
    }

    @Test
    void particlesStartAtTheStrikeAndFlyOffTheSurface() {
        Vector3f strike = new Vector3f(2f, 0f, 0f);
        Vector3f drone = new Vector3f(4.4f, 0f, 0f);
        Random random = new Random(7);
        for (MiningParticle.Kind kind : MiningParticle.Kind.values()) {
            for (int i = 0; i < 50; i++) {
                MiningParticle p = MiningSpray.make(kind, new MiningSpray.Strike(strike, drone, new Vector3f()), random);
                assertTrue(p.position.distance(strike) < 0.2f, kind + " starts at " + p.position);
                // Sparks scatter every way; smoke and rock always rise off the surface.
                if (kind != MiningParticle.Kind.SPARK) assertTrue(p.velocity.x > 0f, kind + " flies into the surface");
                assertTrue(p.life > 0f && p.size > 0f);
            }
        }
    }

    @Test
    void chunksKeepUpWithTheSweepingBeam() {
        Vector3f sweep = new Vector3f(0f, 0f, 3f);
        MiningParticle chunk = MiningSpray.make(MiningParticle.Kind.CHUNK,
            new MiningSpray.Strike(new Vector3f(2f, 0f, 0f), new Vector3f(4.4f, 0f, 0f), sweep), new Random(1));

        // Thrown across the surface by up to 0.35, so the sweep must account for the rest.
        assertTrue(chunk.velocity.z > 2.6f);
    }
}
