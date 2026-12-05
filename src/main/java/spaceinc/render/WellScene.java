package spaceinc.render;

import spaceinc.config.WellRules;
import spaceinc.game.GameState;
import spaceinc.wells.GlassField;
import spaceinc.wells.Wells;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The well-glass field beside the well here: pale shards, fewer as it is mined, more as it regrows. */
final class WellScene {
    /** Glassy blue-white. */
    static final Vector4f GLASS_TINT = new Vector4f(0.70f, 0.85f, 1.00f, 0.75f);
    /** Shards drawn for a full field; a field with less shows fewer. */
    static final int MOST_SHARDS = 14;
    static final float SPREAD = 5f;
    static final float TUMBLE = 0.08f;

    private WellScene() {}

    /** A long eight-sided shard, pointed at both ends. */
    static Mesh createShard() {
        List<Float> v = new ArrayList<>();
        List<Integer> idx = new ArrayList<>();
        float[] top = {0f, 1.6f, 0f};
        float[] bottom = {0f, -1.6f, 0f};
        float[][] ring = {{0.45f, 0f, 0f}, {0f, 0f, 0.45f}, {-0.45f, 0f, 0f}, {0f, 0f, -0.45f}};
        for (int i = 0; i < ring.length; i++) {
            float[] a = ring[i];
            float[] b = ring[(i + 1) % ring.length];
            Mesh.addTri(v, idx, new float[][] {top, b, a}, 0f);
            Mesh.addTri(v, idx, new float[][] {bottom, a, b}, 0f);
        }
        return Mesh.buildFromLists(v, idx);
    }

    /** Draws the field here with the lit ship shader, which the caller has set up. */
    static void drawShards(GameState s, Shader shader, Mesh shard) {
        Wells wells = s.wells;
        WellRules.Well well = wells.here(s);
        if (well == null) return;
        GlassField field = wells.field(well.system());
        int shown = (int) Math.ceil((double) field.units() / field.most() * MOST_SHARDS);
        Vector3f centre = wells.fieldCentre(well);
        Random r = new Random(well.system().hashCode());
        shader.setVec4("uTint", GLASS_TINT);
        for (int i = 0; i < MOST_SHARDS; i++) {
            Vector3f at = new Vector3f(r.nextFloat() - 0.5f, (r.nextFloat() - 0.5f) * 0.4f, r.nextFloat() - 0.5f).mul(SPREAD * 2f).add(centre);
            float spin = s.currentElapsed * TUMBLE * (0.5f + r.nextFloat());
            float size = 0.4f + r.nextFloat() * 0.6f;
            if (i >= shown) continue;
            shader.setMat4("uModel", new Matrix4f().translate(at).rotateY(spin).rotateX(spin * 0.7f + i).scale(size));
            shard.draw();
        }
        shader.setVec4("uTint", CombatScene.NO_TINT);
    }
}
