package spaceinc.render;

import spaceinc.config.WellRules;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.wells.PlayerGates;
import spaceinc.wells.Stir;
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
 * each bending the picture left by the one before. A well is drawn the same way, fainter,
 * and with nothing to see through it.
 */
final class JumpGateRenderer {
    /** Widest angle a lens may cover, so a very close gate cannot fold the view over itself. */
    private static final float MAX_REACH_ANGLE = 2.6f;

    /** Something that bends light: a gate, or a well (no target), its rim colour and how bright. */
    private record Lens(Vector3f position, float radius, String targetSystemId, Vector3f rim, float glow) {}

    /** A lens in view: where it is relative to the camera and how large it appears. */
    private record Sighting(Lens lens, Vector3f centre, float horizon, float reach) {}

    private static final Vector3f FRONTIER_RIM = new Vector3f(1.00f, 0.55f, 0.20f);
    private static final Vector3f CORE_RIM = new Vector3f(0.35f, 0.85f, 1.00f);
    private static final Vector3f COMPANY_RIM = new Vector3f(1.00f, 0.84f, 0.42f);
    private static final Vector3f EMPTY_WELL_RIM = new Vector3f(0.55f, 0.65f, 0.80f);
    private static final Vector3f LIVING_WELL_RIM = new Vector3f(0.80f, 0.60f, 1.00f);
    /** A well's rim, as a share of a gate's. */
    private static final float WELL_GLOW = 0.35f;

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
            String through = seen.lens().targetSystemId();
            int destination = through == null ? image : previews.render(s.galaxyMap.findById(through), s.currentElapsed);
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
        for (Lens lens : lenses(s)) {
            Vector3f centre = s.camera.getView().transformPosition(lens.position(), new Vector3f());
            float distance = Math.max(0.001f, centre.length());
            float horizon = Math.max(minHorizon, (float) Math.asin(Math.min(0.95f, lens.radius() / distance)));
            float reachAngle = Math.min(MAX_REACH_ANGLE, horizon * style.lensReach());
            if (centre.angle(new Vector3f(0f, 0f, -1f)) - reachAngle < cornerAngle) {
                inView.add(new Sighting(lens, centre, horizon, reachAngle / horizon));
            }
        }
        inView.sort(Comparator.comparingDouble((Sighting seen) -> seen.centre().lengthSquared()).reversed());
        return inView;
    }

    /** The gates here, and the well here unless a working company gate stands on it. */
    private static List<Lens> lenses(GameState s) {
        List<Lens> lenses = new ArrayList<>();
        for (StarSystem.JumpGate gate : s.starSystem.jumpGates) {
            Vector3f rim = gate.isPlayerBuilt ? COMPANY_RIM : gate.isFrontier ? FRONTIER_RIM : CORE_RIM;
            lenses.add(new Lens(gate.position, gate.radius, gate.targetSystemId, rim, 1f));
        }
        WellRules.Well well = s.wells.here(s);
        PlayerStructure gate = well == null ? null : PlayerGates.gateAt(s, well.system());
        if (well != null && (gate == null || !PlayerGates.isLinked(s, gate))) {
            Vector3f rim = Stir.isLiving(s, well) ? LIVING_WELL_RIM : EMPTY_WELL_RIM;
            lenses.add(new Lens(well.position(), StarSystemConfig.jumpGateStyle().radius(), null, rim, WELL_GLOW));
        }
        return lenses;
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
        lensShader.setFloat("uBehind", seen.centre().length() + seen.lens().radius());
        lensShader.setFloat("uHorizon", seen.horizon());
        lensShader.setFloat("uReach", seen.reach());
        lensShader.setFloat("uEinstein", style.lensRadius());
        lensShader.setFloat("uGlow", style.glow() * seen.lens().glow());
        lensShader.setVec3("uRimColor", seen.lens().rim());
        lensShader.setFloat("uTime", s.currentElapsed);
        quad.draw();
    }

    void dispose() {
        for (RenderTarget image : images) image.dispose();
        previews.dispose();
        lensShader.dispose();
    }
}
