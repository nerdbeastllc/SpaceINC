package spaceinc.render;

import spaceinc.game.GameState;
import spaceinc.world.JumpGateStyle;
import spaceinc.world.StarSystem;
import spaceinc.world.StarSystemConfig;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;

/**
 * Draws the jump gates over the finished scene, one pass for each gate in view,
 * each bending the picture left by the one before.
 */
final class JumpGateRenderer {
    /** Widest angle a lens may cover, so a very close gate cannot fold the view over itself. */
    private static final float MAX_REACH_ANGLE = 2.6f;

    /** A gate in view: where it is relative to the camera and how large it appears. */
    private record Sighting(StarSystem.JumpGate gate, Vector3f centre, float horizon, float reach) {}

    private final Shader lensShader = new Shader("shaders/screen.vert", "shaders/jump_gate_lens.frag");
    /** Passes alternate between two images, as one cannot be read while it is drawn into. */
    private final RenderTarget[] images = { new RenderTarget(false), new RenderTarget(false) };
    private final GatePreviewRenderer previews;
    private final Mesh quad;

    JumpGateRenderer(Mesh quad, GatePreviewRenderer.StarPainter starPainter) {
        this.quad = quad;
        this.previews = new GatePreviewRenderer(quad, starPainter);
    }

    /** Returns the texture holding the scene with the gates in it. */
    int apply(GameState s, int sceneColor, int sceneDepth) {
        int image = sceneColor;
        List<Sighting> inView = sightings(s);
        for (int i = 0; i < inView.size(); i++) {
            Sighting seen = inView.get(i);
            int destination = previews.render(
                s.galaxyMap.findById(seen.gate().targetSystemId), s.currentElapsed);
            RenderTarget target = images[i % images.length];
            target.bind(s.fbWidth, s.fbHeight);
            glDisable(GL_DEPTH_TEST);
            drawLens(s, seen, new int[] { image, sceneDepth, destination });
            image = target.texture();
        }
        glEnable(GL_DEPTH_TEST);
        return image;
    }

    /** The gates that can be seen or whose lensing reaches the screen, farthest first. */
    private static List<Sighting> sightings(GameState s) {
        JumpGateStyle style = StarSystemConfig.jumpGateStyle();
        Matrix4f projection = s.camera.getProjection();
        float pixelsPerRadian = s.fbHeight * 0.5f * projection.m11();
        float minHorizon = style.minScreenRadius() * s.fbHeight / s.winHeight / pixelsPerRadian;
        float cornerAngle = (float) Math.atan(Math.hypot(1f / projection.m00(), 1f / projection.m11()));

        List<Sighting> inView = new ArrayList<>();
        for (StarSystem.JumpGate gate : s.starSystem.jumpGates) {
            Vector3f centre = s.camera.getView().transformPosition(gate.position, new Vector3f());
            float distance = Math.max(0.001f, centre.length());
            float horizon = Math.max(minHorizon, (float) Math.asin(Math.min(0.95f, gate.radius / distance)));
            float reachAngle = Math.min(MAX_REACH_ANGLE, horizon * style.lensReach());
            if (centre.angle(new Vector3f(0f, 0f, -1f)) - reachAngle < cornerAngle) {
                inView.add(new Sighting(gate, centre, horizon, reachAngle / horizon));
            }
        }
        inView.sort(Comparator.comparingDouble((Sighting seen) -> seen.centre().lengthSquared()).reversed());
        return inView;
    }

    /** Textures are the picture so far, the scene's depth and the destination, in that order. */
    private void drawLens(GameState s, Sighting seen, int[] textures) {
        JumpGateStyle style = StarSystemConfig.jumpGateStyle();
        lensShader.use();
        for (int unit = textures.length - 1; unit >= 0; unit--) {
            glActiveTexture(GL_TEXTURE0 + unit);
            glBindTexture(GL_TEXTURE_2D, textures[unit]);
        }
        lensShader.setInt("uScene", 0);
        lensShader.setInt("uDepth", 1);
        lensShader.setInt("uDestination", 2);
        lensShader.setMat4("uProjection", s.camera.getProjection());
        lensShader.setMat4("uInvProjection", new Matrix4f(s.camera.getProjection()).invert());
        lensShader.setVec3("uCentre", seen.centre());
        // Anything inside the gate, such as a ship flying into it, stays visible.
        lensShader.setFloat("uBehind", seen.centre().length() + seen.gate().radius);
        lensShader.setFloat("uHorizon", seen.horizon());
        lensShader.setFloat("uReach", seen.reach());
        lensShader.setFloat("uEinstein", style.lensRadius());
        lensShader.setFloat("uGlow", style.glow());
        if (seen.gate().isFrontier) lensShader.setVec3("uRimColor", 1.00f, 0.55f, 0.20f);
        else lensShader.setVec3("uRimColor", 0.35f, 0.85f, 1.00f);
        lensShader.setFloat("uTime", s.currentElapsed);
        quad.draw();
    }

    void dispose() {
        for (RenderTarget image : images) image.dispose();
        previews.dispose();
        lensShader.dispose();
    }
}
