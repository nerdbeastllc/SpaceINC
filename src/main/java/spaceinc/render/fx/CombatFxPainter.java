package spaceinc.render.fx;

import spaceinc.combat.CombatWorld;
import spaceinc.combat.weapons.Projectile;

import org.joml.Vector4f;

/**
 * Lays out the fight's effects: shots as bright streaks, missiles as glowing points, and
 * the sparks, fire, smoke and debris of hits and explosions.
 */
public final class CombatFxPainter implements FxPainter {
    static final float PROJECTILE_GLOW = 0.45f;
    private static final Vector4f PROJECTILE_COLOR = new Vector4f(3.6f, 2.4f, 1.2f, 1f);

    private final CombatWorld world;

    public CombatFxPainter(CombatWorld world) {
        this.world = world;
    }

    @Override
    public boolean isEmpty() {
        return world.fx.isEmpty() && world.projectiles.flying().isEmpty();
    }

    @Override
    public void paint(FxBatch solid, FxBatch glow) {
        for (CombatFx.Streak streak : world.fx.streaks()) {
            float fade = streak.fade();
            glow.ribbon(streak.from, streak.to, streak.look.width() * (0.5f + 0.5f * fade), faded(streak.look.color(), fade));
        }
        for (CombatFx.Mote mote : world.fx.motes()) {
            paintMote(mote, isGlowing(mote.look.shape()) ? glow : solid);
        }
        for (Projectile p : world.projectiles.flying()) {
            glow.sprite(p.position, PROJECTILE_GLOW, 0f, PROJECTILE_COLOR, FxBatch.Shape.GLOW, 0f);
        }
    }

    /** Smoke and debris are drawn over what is behind them; everything else adds light. */
    static boolean isGlowing(FxBatch.Shape shape) {
        return shape != FxBatch.Shape.SMOKE && shape != FxBatch.Shape.ROCK;
    }

    /** A color with its alpha scaled down as it fades. */
    static Vector4f faded(Vector4f color, float fade) {
        return new Vector4f(color.x, color.y, color.z, color.w * fade);
    }

    private static void paintMote(CombatFx.Mote mote, FxBatch batch) {
        float progress = mote.progress();
        float grow = mote.look.shape() == FxBatch.Shape.SMOKE ? 1f + progress * 1.5f : 1f;
        float turn = mote.seed * 6.283f + mote.age * 1.5f;
        Vector4f color = faded(mote.look.color(), 1f - progress);
        batch.sprite(mote.position, mote.look.size() * grow, turn, color, mote.look.shape(), mote.seed);
    }
}
