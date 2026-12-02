package spaceinc.render.fx;

import spaceinc.render.Shader;
import spaceinc.render.Viewpoint;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

/**
 * Draws the mining drones' beams, blasts, sparks, smoke and rock chunks into the scene. The
 * effects are tested against the depth of what is already drawn but leave it unchanged.
 */
public final class MiningFxRenderer {
    /** Quads each batch holds before it is drawn and started again. */
    private static final int MAX_QUADS = 6000;
    private static final int STRIDE = FxBatch.FLOATS_PER_VERTEX * Float.BYTES;

    private final Shader shader = new Shader("shaders/fx.vert", "shaders/fx.frag");
    private final FxBatch solid = new FxBatch(MAX_QUADS);
    private final FxBatch glow = new FxBatch(MAX_QUADS);
    private final int vao = glGenVertexArrays();
    private final int vbo = glGenBuffers();
    private final FloatBuffer upload = MemoryUtil.memAllocFloat(MAX_QUADS * 6 * FxBatch.FLOATS_PER_VERTEX);

    public MiningFxRenderer() {
        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, (long) MAX_QUADS * 6 * STRIDE, GL_DYNAMIC_DRAW);
        attribute(0, 3, 0);
        attribute(1, 2, 3);
        attribute(2, 4, 5);
        attribute(3, 2, 9);
        glBindVertexArray(0);
    }

    private static void attribute(int index, int size, int offsetFloats) {
        glEnableVertexAttribArray(index);
        glVertexAttribPointer(index, size, GL_FLOAT, false, STRIDE, (long) offsetFloats * Float.BYTES);
    }

    public void render(MiningEffects effects, Viewpoint from, float time) {
        render(new FxPainter() {
            @Override
            public boolean isEmpty() {
                return effects.emitters().isEmpty();
            }

            @Override
            public void paint(FxBatch solid, FxBatch glow) {
                MiningFxPainter.paint(effects, time, solid, glow);
            }
        }, from);
    }

    /** Draws whatever a painter lays out: solid effects blended over the scene, glowing ones added to it. */
    public void render(FxPainter painter, Viewpoint from) {
        if (painter.isEmpty()) return;
        Matrix4f view = from.view();
        Vector3f right = new Vector3f(view.m00(), view.m10(), view.m20());
        Vector3f up = new Vector3f(view.m01(), view.m11(), view.m21());
        for (FxBatch batch : new FxBatch[] {solid, glow}) {
            batch.clear();
            batch.faceCamera(from.eye(), right, up);
        }
        painter.paint(solid, glow);

        shader.use();
        shader.setMat4("uView", view);
        shader.setMat4("uProjection", from.projection());
        glEnable(GL_BLEND);
        glDisable(GL_CULL_FACE);
        glDepthMask(false);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        draw(solid);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE);
        draw(glow);
        glDepthMask(true);
        glEnable(GL_CULL_FACE);
        glDisable(GL_BLEND);
    }

    private void draw(FxBatch batch) {
        int vertices = batch.vertexCount();
        if (vertices == 0) return;
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        upload.clear();
        upload.put(batch.data(), 0, vertices * FxBatch.FLOATS_PER_VERTEX).flip();
        glBufferSubData(GL_ARRAY_BUFFER, 0, upload);
        glBindVertexArray(vao);
        glDrawArrays(GL_TRIANGLES, 0, vertices);
        glBindVertexArray(0);
    }

    public void dispose() {
        glDeleteVertexArrays(vao);
        glDeleteBuffers(vbo);
        MemoryUtil.memFree(upload);
        shader.dispose();
    }
}
