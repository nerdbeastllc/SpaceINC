package spaceinc.render.fx;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The lightning strands twisting around a mining beam. */
class MiningBeamTest {
    private final Vector3f from = new Vector3f(0f, 3f, 0f);
    private final Vector3f to = new Vector3f(0f, 0f, 0f);

    /** How far a point is from the straight line of the beam. */
    private static float offCore(Vector3f p) {
        return (float) Math.hypot(p.x, p.z);
    }

    @Test
    void eachStrandRunsFromTheDroneToTheSurface() {
        Vector3f[] strand = MiningBeam.strand(from, to, 0, 1.3f, 42);

        assertEquals(MiningBeam.POINTS, strand.length);
        assertEquals(0f, strand[0].distance(from), 1e-4f);
        assertEquals(0f, strand[strand.length - 1].distance(to), 1e-4f);
    }

    @Test
    void theStrandsStayCloseAroundTheCore() {
        for (int s = 0; s < MiningBeam.STRANDS; s++) {
            for (Vector3f p : MiningBeam.strand(from, to, s, 2.7f, 9)) {
                assertTrue(offCore(p) <= MiningBeam.REACH * 1.36f, "strand " + s + " strays to " + offCore(p));
            }
        }
    }

    @Test
    void theStrandsLeaveTheCoreAlongTheWay() {
        Vector3f[] strand = MiningBeam.strand(from, to, 1, 0.5f, 3);
        float widest = 0f;
        for (Vector3f p : strand) widest = Math.max(widest, offCore(p));

        assertTrue(widest > MiningBeam.REACH * 0.3f);
    }

    @Test
    void theSameMomentGivesTheSameLightning() {
        assertArrayEquals(MiningBeam.strand(from, to, 2, 4.2f, 5), MiningBeam.strand(from, to, 2, 4.2f, 5));
    }

    @Test
    void theLightningIsStruckAnewAsTimePasses() {
        Vector3f[] now = MiningBeam.strand(from, to, 0, 1.0f, 5);
        Vector3f[] later = MiningBeam.strand(from, to, 0, 1.1f, 5);

        assertFalse(now[MiningBeam.POINTS / 2].equals(later[MiningBeam.POINTS / 2], 1e-4f));
    }

    @Test
    void aBeamWithNoLengthStillHasAShape() {
        for (Vector3f p : MiningBeam.strand(to, to, 0, 1f, 1)) {
            assertTrue(Float.isFinite(p.x) && Float.isFinite(p.y) && Float.isFinite(p.z));
        }
    }

    @Test
    void theStrandsArePinchedToTheCoreAtBothEnds() {
        assertEquals(0f, MiningBeam.pinch(0f), 1e-6f);
        assertEquals(0f, MiningBeam.pinch(1f), 1e-6f);
        assertEquals(1f, MiningBeam.pinch(0.5f), 1e-6f);
    }
}
