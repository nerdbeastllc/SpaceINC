package spaceinc.render.fx;

import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.testsupport.AutomationKit;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Which quads the mining effects are drawn with, and which batch each goes in. */
class MiningFxPainterTest {
    private static final float STEP = 1f / 60f;

    private GameState game;
    private Drone miner;
    private final FxBatch solid = new FxBatch(4000);
    private final FxBatch glow = new FxBatch(4000);

    @BeforeEach
    void minerAtWork() {
        game = AutomationKit.game();
        miner = AutomationKit.drone(game, "MINING");
        Vector3f rockAt = new Vector3f(100f, 0f, 0f);
        miner.assignMiningTarget(new TargetInfo("ROCK", "TEST ROCK", List.of(), "UNCLAIMED", 2f, () -> rockAt));
        miner.position.set(rockAt).add(4.4f, 0f, 0f);
        miner.state = Drone.State.ORBIT_MINING;
        Vector3f eye = new Vector3f(rockAt).add(0f, 20f, 20f);
        solid.faceCamera(eye, new Vector3f(1f, 0f, 0f), new Vector3f(0f, 0.7f, -0.7f));
        glow.faceCamera(eye, new Vector3f(1f, 0f, 0f), new Vector3f(0f, 0.7f, -0.7f));
    }

    private void run(float seconds) {
        for (float t = 0f; t < seconds; t += STEP) game.miningEffects.update(game, STEP);
    }

    private int shapes(FxBatch batch, FxBatch.Shape shape) {
        int found = 0;
        for (int v = 0; v < batch.vertexCount(); v++) {
            if (batch.data()[v * FxBatch.FLOATS_PER_VERTEX + 9] == shape.ordinal()) found++;
        }
        return found / 6;
    }

    @Test
    void aFiringBeamIsACoreInTwoGlowsWithLightningAroundIt() {
        run(STEP);
        glow.clear();

        MiningFxPainter.paintBeam(game.miningEffects.of(miner), 1f, glow);

        // Three straight ribbons, and two ribbons along each piece of every strand.
        int strandPieces = MiningBeam.STRANDS * (MiningBeam.POINTS - 1) * 2;
        assertEquals(3 + strandPieces, shapes(glow, FxBatch.Shape.BEAM));
        assertTrue(shapes(glow, FxBatch.Shape.GLOW) >= 3);
    }

    @Test
    void smokeAndRockAreBlendedWhileSparksGlow() {
        run(1f);

        MiningFxPainter.paint(game.miningEffects, 1f, solid, glow);

        assertTrue(shapes(solid, FxBatch.Shape.SMOKE) > 0);
        assertTrue(shapes(solid, FxBatch.Shape.ROCK) > 0);
        assertEquals(0, shapes(solid, FxBatch.Shape.BEAM) + shapes(solid, FxBatch.Shape.GLOW));
        assertEquals(0, shapes(glow, FxBatch.Shape.SMOKE) + shapes(glow, FxBatch.Shape.ROCK));
    }

    @Test
    void onceMiningStopsNoBeamIsDrawn() {
        run(0.5f);
        miner.state = Drone.State.RETURN_TO_SHIP;
        run(STEP);

        MiningFxPainter.paint(game.miningEffects, 1f, solid, glow);

        assertEquals(0, shapes(glow, FxBatch.Shape.BEAM));
    }
}
