package spaceinc.render;

import spaceinc.choir.ChoirCreature;
import spaceinc.directive.Eldest;
import spaceinc.game.GameState;

import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

/** The Choir here: drifters and leviathans, drawn as the same pale manta shape at their own sizes. */
final class ChoirScene {
    /** Pale violet. */
    static final Vector4f DRIFTER_TINT = new Vector4f(0.66f, 0.48f, 1.00f, 0.70f);
    /** Deep blue-violet. */
    static final Vector4f LEVIATHAN_TINT = new Vector4f(0.42f, 0.56f, 1.00f, 0.70f);
    /** Pale silver-violet, and which way it faces. */
    static final Vector4f ELDEST_TINT = new Vector4f(0.78f, 0.74f, 1.00f, 0.80f);
    static final float ELDEST_HEADING = 2.2f;
    /** How far the wings sway as they swim, in radians, and how fast. */
    static final float SWAY = 0.18f;
    static final float SWAY_SPEED = 0.7f;

    private ChoirScene() {}

    /** A flat diamond with a ridge above and a keel below, its nose toward +z. */
    static Mesh createBody() {
        List<Float> v = new ArrayList<>();
        List<Integer> idx = new ArrayList<>();
        float[] nose = {0f, 0f, 1.1f};
        float[] tail = {0f, 0f, -1.5f};
        float[] left = {-1.0f, 0f, -0.2f};
        float[] right = {1.0f, 0f, -0.2f};
        float[] top = {0f, 0.25f, 0f};
        float[] keel = {0f, -0.2f, 0f};
        float[][][] faces = {
            {nose, right, top}, {nose, top, left}, {tail, top, right}, {tail, left, top},
            {nose, keel, right}, {nose, left, keel}, {tail, right, keel}, {tail, keel, left},
        };
        for (float[][] face : faces) Mesh.addTri(v, idx, face, 0f);
        return Mesh.buildFromLists(v, idx);
    }

    /** Draws the Choir here with the lit ship shader, which the caller has set up. */
    static void draw(GameState s, Shader shader, Mesh body) {
        for (ChoirCreature c : s.choir.here(s)) {
            shader.setVec4("uTint", c.kind == ChoirCreature.Kind.DRIFTER ? DRIFTER_TINT : LEVIATHAN_TINT);
            shader.setMat4("uModel", model(c, s.currentElapsed));
            body.draw();
        }
        drawEldest(s, shader, body);
        shader.setVec4("uTint", CombatScene.NO_TINT);
    }

    /** The eldest, if it is here: the same shape, far larger, still, its wings moving slowly. */
    private static void drawEldest(GameState s, Shader shader, Mesh body) {
        if (!Eldest.isHere(s)) return;
        Eldest eldest = s.directive.eldest;
        float sway = (float) Math.sin(s.currentElapsed * SWAY_SPEED * 0.25f) * SWAY * 0.5f;
        shader.setVec4("uTint", ELDEST_TINT);
        shader.setMat4("uModel", new Matrix4f().translate(eldest.position()).rotateY(ELDEST_HEADING).rotateZ(sway).scale(eldest.radius()));
        body.draw();
    }

    static Matrix4f model(ChoirCreature c, float time) {
        float sway = (float) Math.sin(time * SWAY_SPEED + c.name().hashCode()) * SWAY;
        return new Matrix4f().translate(c.position()).rotateY(c.heading()).rotateZ(sway).scale(c.radius());
    }
}
