package spaceinc.render;

import spaceinc.directive.Relay;
import spaceinc.game.GameState;

import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

/** The Halcyon command relay: a dish on a mast, tilted up and turning in step with the pulsar. */
final class RelayScene {
    /** Halcyon grey. */
    static final Vector4f RELAY_TINT = new Vector4f(0.70f, 0.72f, 0.76f, 0.65f);
    /** How far the dish leans back from upright, in radians. */
    static final float TILT = 0.55f;
    static final int RIM = 14;

    private RelayScene() {}

    /** A shallow dish facing +y with a feed spike above it and a mast below, about one unit across. */
    static Mesh createDish() {
        List<Float> v = new ArrayList<>();
        List<Integer> idx = new ArrayList<>();
        float[] centre = {0f, 0f, 0f};
        float[] feed = {0f, 0.9f, 0f};
        for (int i = 0; i < RIM; i++) {
            float[] a = rim(i, 1f, 0.32f);
            float[] b = rim(i + 1, 1f, 0.32f);
            Mesh.addTri(v, idx, new float[][] {centre, b, a}, 0f);
            Mesh.addTri(v, idx, new float[][] {centre, a, b}, 0f);
            Mesh.addTri(v, idx, new float[][] {feed, rim(i, 0.05f, 0.1f), rim(i + 1, 0.05f, 0.1f)}, 0f);
        }
        float[][] mast = {{-0.08f, -1.4f, -0.08f}, {0.08f, -1.4f, -0.08f}, {0.08f, -1.4f, 0.08f}, {-0.08f, -1.4f, 0.08f}};
        float[] top = {0f, 0f, 0f};
        for (int i = 0; i < mast.length; i++) Mesh.addTri(v, idx, new float[][] {top, mast[i], mast[(i + 1) % mast.length]}, 0f);
        return Mesh.buildFromLists(v, idx);
    }

    private static float[] rim(int i, float radius, float height) {
        double a = Math.PI * 2.0 * i / RIM;
        return new float[] {(float) Math.cos(a) * radius, height, (float) Math.sin(a) * radius};
    }

    /** Draws the relay, if it is here, with the lit ship shader, which the caller has set up. */
    static void draw(GameState s, Shader shader, Mesh dish) {
        if (!Relay.isHere(s)) return;
        shader.setVec4("uTint", RELAY_TINT);
        shader.setMat4("uModel", model(s.playClock.seconds()));
        dish.draw();
        shader.setVec4("uTint", CombatScene.NO_TINT);
    }

    static Matrix4f model(double seconds) {
        return new Matrix4f().translate(Relay.position()).rotateY(Relay.dishAngle(seconds)).rotateX(TILT).scale(Relay.radius());
    }
}
