package spaceinc.render.fx;

import spaceinc.combat.CombatWorld;
import spaceinc.combat.weapons.CombatDummy;

import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatFxPainterTest {
    private final CombatWorld world = new CombatWorld();
    private final CombatFxPainter painter = new CombatFxPainter(world);
    private final FxBatch solid = new FxBatch(2000);
    private final FxBatch glow = new FxBatch(2000);

    private void paint() {
        for (FxBatch b : new FxBatch[] {solid, glow}) {
            b.clear();
            b.faceCamera(new Vector3f(0f, 50f, 50f), new Vector3f(1f, 0f, 0f), new Vector3f(0f, 1f, 0f));
        }
        painter.paint(solid, glow);
    }

    @Test
    void aQuietFightHasNothingToPaint() {
        assertTrue(painter.isEmpty());
    }

    @Test
    void aShotIsAGlowingStreak() {
        world.fx.shot(CombatDummy.weapon("MOD_PULSE_LASER"), new Vector3f(), new Vector3f(10f, 0f, 0f), true);

        paint();

        assertFalse(painter.isEmpty());
        assertTrue(glow.vertexCount() > 0);
    }

    @Test
    void anExplosionLeavesSmokeAndDebrisInTheSolidBatch() {
        world.fx.explosion(new Vector3f(), 2f);

        paint();

        assertTrue(solid.vertexCount() > 0);
        assertTrue(glow.vertexCount() > 0);
    }

    @Test
    void onlySmokeAndRockAreSolid() {
        assertFalse(CombatFxPainter.isGlowing(FxBatch.Shape.SMOKE));
        assertFalse(CombatFxPainter.isGlowing(FxBatch.Shape.ROCK));
        assertTrue(CombatFxPainter.isGlowing(FxBatch.Shape.GLOW));
    }

    @Test
    void fadingScalesOnlyTheAlpha() {
        Vector4f faded = CombatFxPainter.faded(new Vector4f(2f, 3f, 4f, 0.8f), 0.5f);

        assertEquals(new Vector4f(2f, 3f, 4f, 0.4f), faded);
    }
}
