package spaceinc.render.fx;

import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The camera-facing quads that effects are built from. */
class FxBatchTest {
    private static final Vector4f WHITE = new Vector4f(1f, 1f, 1f, 1f);

    private FxBatch batch;

    @BeforeEach
    void facingDownTheZAxis() {
        batch = new FxBatch(4);
        batch.faceCamera(new Vector3f(0f, 0f, 10f), new Vector3f(1f, 0f, 0f), new Vector3f(0f, 1f, 0f));
    }

    private float at(int vertex, int field) {
        return batch.data()[vertex * FxBatch.FLOATS_PER_VERTEX + field];
    }

    @Test
    void aRibbonIsTwoTrianglesAsWideAsAskedAndFacingTheCamera() {
        batch.ribbon(new Vector3f(0f, 0f, 0f), new Vector3f(0f, 4f, 0f), 0.5f, WHITE);

        assertEquals(6, batch.vertexCount());
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE;
        for (int v = 0; v < 6; v++) {
            minX = Math.min(minX, at(v, 0));
            maxX = Math.max(maxX, at(v, 0));
            assertEquals(0f, at(v, 2), 1e-6f);
            assertEquals(FxBatch.Shape.BEAM.ordinal(), at(v, 9));
        }
        assertEquals(0.5f, maxX - minX, 1e-5f);
    }

    @Test
    void aRibbonPointingAtTheCameraIsLeftOut() {
        batch.ribbon(new Vector3f(0f, 0f, 0f), new Vector3f(0f, 0f, 5f), 0.5f, WHITE);

        assertEquals(0, batch.vertexCount());
    }

    @Test
    void aSpriteIsASquareAroundItsCentreWithItsShapeAndSeed() {
        batch.sprite(new Vector3f(1f, 2f, 3f), 0.5f, 0f, WHITE, FxBatch.Shape.ROCK, 0.25f);

        assertEquals(6, batch.vertexCount());
        for (int v = 0; v < 6; v++) {
            assertEquals(0.5f, Math.abs(at(v, 0) - 1f), 1e-5f);
            assertEquals(0.5f, Math.abs(at(v, 1) - 2f), 1e-5f);
            assertEquals(FxBatch.Shape.ROCK.ordinal(), at(v, 9));
            assertEquals(0.25f, at(v, 10));
        }
    }

    @Test
    void aBentRibbonHasARoundJointAtEachBend() {
        Vector3f[] points = {new Vector3f(0f, 0f, 0f), new Vector3f(1f, 1f, 0f), new Vector3f(2f, 0f, 0f)};

        batch.ribbons(points, 0.2f, WHITE);

        // Two pieces of ribbon and one joint.
        assertEquals(18, batch.vertexCount());
        assertEquals(FxBatch.Shape.GLOW.ordinal(), at(6, 9));
    }

    @Test
    void aFullBatchTakesNoMoreQuads() {
        for (int i = 0; i < 10; i++) batch.sprite(new Vector3f(), 1f, 0f, WHITE, FxBatch.Shape.GLOW, 0f);

        assertEquals(24, batch.vertexCount());
        assertTrue(batch.isFull());

        batch.clear();
        assertEquals(0, batch.vertexCount());
    }
}
