package spaceinc.render.fx;

import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Lays out the quads of the mining effects. Smoke and rock chunks go in one batch, which is
 * blended over the scene; the beams, lightning, blast and sparks go in another, which is
 * added to it so that they glow. Colours above 1 are bright enough for the bloom to catch.
 */
final class MiningFxPainter {
    private static final Vector4f CORE = new Vector4f(4.2f, 3.8f, 3.1f, 1f);
    private static final Vector4f INNER_GLOW = new Vector4f(2.6f, 1.5f, 0.4f, 0.8f);
    private static final Vector4f OUTER_GLOW = new Vector4f(1.4f, 0.6f, 0.15f, 0.22f);
    private static final Vector4f BOLT = new Vector4f(1.4f, 1.8f, 3.4f, 0.95f);
    private static final Vector4f BOLT_HALO = new Vector4f(0.5f, 0.75f, 1.7f, 0.3f);
    private static final Vector4f BLAST = new Vector4f(3.0f, 1.8f, 0.6f, 0.9f);
    private static final Vector4f BLAST_CORE = new Vector4f(5.0f, 4.4f, 3.4f, 1f);
    private static final Vector4f NOZZLE = new Vector4f(3.0f, 2.2f, 1.0f, 0.8f);
    private static final Vector3f SPARK_HOT = new Vector3f(4.0f, 3.0f, 1.4f);
    private static final Vector3f SPARK_COOL = new Vector3f(2.2f, 0.55f, 0.12f);
    private static final Vector3f SMOKE = new Vector3f(0.30f, 0.27f, 0.24f);
    private static final Vector3f SMOKE_LIT = new Vector3f(1.3f, 0.65f, 0.25f);
    private static final Vector3f ROCK = new Vector3f(0.2f, 0.17f, 0.15f);
    private static final Vector3f ROCK_HOT = new Vector3f(1.9f, 0.55f, 0.1f);
    /** Seconds a freshly broken chunk takes to cool from glowing to plain rock. */
    private static final float ROCK_COOLING = 0.55f;
    /** How far off the surface the blast's glow is centred, in km. */
    private static final float BLAST_LIFT = 0.12f;

    private MiningFxPainter() {}

    /** Every mining effect, its glowing parts in {@code glow} and the rest in {@code solid}. */
    static void paint(MiningEffects effects, float time, FxBatch solid, FxBatch glow) {
        for (MiningEmitter emitter : effects.emitters()) {
            if (emitter.isFiring()) paintBeam(emitter, time, glow);
            paintParticles(emitter, solid, glow);
        }
    }

    /** The beam: a white-hot core inside two glows, lightning twisting around it, and the blast. */
    static void paintBeam(MiningEmitter emitter, float time, FxBatch glow) {
        Vector3f from = emitter.nozzleWorld(), to = emitter.strikeWorld();
        int seed = emitter.seed();
        float flicker = 0.85f + 0.15f * (float) Math.sin(time * 37f + seed % 7);
        glow.ribbon(from, to, 0.38f, dim(OUTER_GLOW, flicker));
        glow.ribbon(from, to, 0.13f, dim(INNER_GLOW, flicker));
        glow.ribbon(from, to, 0.045f, CORE);
        for (int s = 0; s < MiningBeam.STRANDS; s++) {
            Vector3f[] bolt = MiningBeam.strand(from, to, s, time, seed);
            glow.ribbons(bolt, 0.08f, BOLT_HALO);
            glow.ribbons(bolt, 0.024f, BOLT);
        }
        // The blast sits just off the surface, so the body does not hide half of it.
        Vector3f blast = new Vector3f(to).lerp(from, BLAST_LIFT / Math.max(BLAST_LIFT, from.distance(to)));
        float pulse = 1f + 0.2f * (float) Math.sin(time * 29f);
        glow.sprite(blast, 0.4f * pulse, 0f, BLAST, FxBatch.Shape.GLOW, 0f);
        glow.sprite(blast, 0.14f, 0f, BLAST_CORE, FxBatch.Shape.GLOW, 0f);
        glow.sprite(from, 0.1f, 0f, NOZZLE, FxBatch.Shape.GLOW, 0f);
    }

    private static void paintParticles(MiningEmitter emitter, FxBatch solid, FxBatch glow) {
        Vector3f center = emitter.center();
        for (MiningParticle p : emitter.particles()) {
            Vector3f at = new Vector3f(center).add(p.position);
            switch (p.kind) {
                case SPARK -> paintSpark(p, at, glow);
                case SMOKE -> paintSmoke(p, at, solid);
                case CHUNK -> paintChunk(p, at, solid);
            }
        }
    }

    private static void paintSpark(MiningParticle p, Vector3f at, FxBatch glow) {
        float t = p.progress();
        Vector3f color = new Vector3f(SPARK_HOT).lerp(SPARK_COOL, t);
        glow.sprite(at, p.size * (1f - 0.5f * t), 0f, new Vector4f(color, 1f - t), FxBatch.Shape.GLOW, p.seed);
    }

    private static void paintSmoke(MiningParticle p, Vector3f at, FxBatch solid) {
        float t = p.progress();
        Vector3f color = new Vector3f(SMOKE_LIT).lerp(SMOKE, Math.min(1f, t * 6f));
        float fadeIn = Math.min(1f, t * 10f);
        float alpha = 0.55f * fadeIn * (float) Math.pow(1f - t, 1.4f);
        solid.sprite(at, p.size * (1f + 2.2f * t), p.seed * 6.3f, new Vector4f(color, alpha), FxBatch.Shape.SMOKE, p.seed);
    }

    private static void paintChunk(MiningParticle p, Vector3f at, FxBatch solid) {
        Vector3f color = new Vector3f(ROCK_HOT).lerp(ROCK, Math.min(1f, p.age / ROCK_COOLING));
        float alpha = Math.min(1f, (1f - p.progress()) * 8f);
        float turn = p.seed * 6.3f + p.age * (3f + p.seed * 6f);
        solid.sprite(at, p.size, turn, new Vector4f(color, alpha), FxBatch.Shape.ROCK, p.seed);
    }

    private static Vector4f dim(Vector4f color, float by) {
        return new Vector4f(color.x * by, color.y * by, color.z * by, color.w);
    }
}
