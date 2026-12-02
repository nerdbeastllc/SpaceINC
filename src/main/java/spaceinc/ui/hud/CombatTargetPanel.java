package spaceinc.ui.hud;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.Hitpoints;
import spaceinc.combat.weapons.DamageModel;
import spaceinc.combat.weapons.TargetLock;
import spaceinc.combat.weapons.WeaponMount;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.config.CombatRules;
import spaceinc.game.GameState;

import java.util.List;

/**
 * The locked target's panel, above the ship's own gauges: how far the lock has got, the
 * target's shield and hull, its distance, and each weapon's chance to hit it.
 */
final class CombatTargetPanel {
    private static final float X = 18f;
    private static final float WIDTH = 410f;
    private static final float GAP = 8f;
    private static final float TOP_ROWS = 86f;
    private static final float WEAPON_ROW = 18f;
    private static final float BAR_X = 94f;
    private static final float BAR_WIDTH = 190f;
    private static final HudOverlay.Rgba BACK = new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.72f);
    private static final HudOverlay.Rgba BAR_BACK = new HudOverlay.Rgba(0.10f, 0.13f, 0.19f, 0.95f);
    private static final HudOverlay.Rgba HOLD = new HudOverlay.Rgba(1.00f, 0.66f, 0.20f, 1.0f);

    private CombatTargetPanel() {}

    static float height(int weapons) {
        return TOP_ROWS + Math.max(1, weapons) * WEAPON_ROW + 8f;
    }

    static float top(GameState s) {
        return HullGauges.top(s) - GAP - height(s.combat.weapons.fitted().size());
    }

    static void draw(HudOverlay hud, GameState s) {
        CombatTarget target = s.combat.lock.target();
        if (target == null) return;
        List<WeaponMount> mounts = s.combat.weapons.fitted();
        float top = top(s);
        hud.drawRect(X, top, WIDTH, height(mounts.size()), BACK);
        hud.drawText(X + 12, top + 10, 1.5f, title(s.combat.lock), s.combat.lock.isLocked() ? HudOverlay.GOLD : HudOverlay.CYAN);
        Hitpoints.Capacity max = target.capacity();
        drawBar(hud, top + 32, share(target.hitpoints().shield(max), max.shield()), HullGauges.SHIELD_COLOR);
        double hull = share(target.hitpoints().hull(max), max.hull());
        drawBar(hud, top + 50, hull, HullGauges.hullColor(hull));
        hud.drawText(X + 12, top + 70, 1.3f, distanceLine(s, target), HudOverlay.WHITE);
        drawWeapons(hud, s, top + TOP_ROWS, mounts);
    }

    static double share(double value, double max) {
        return max <= 0.0 ? 0.0 : Math.max(0.0, Math.min(1.0, value / max));
    }

    /** "LOCKING 40%: NAME" while the lock builds, then "LOCKED: NAME". */
    static String title(TargetLock lock) {
        String name = lock.target().name();
        if (lock.isLocked()) return "LOCKED: " + name;
        return String.format("LOCKING %d%%: %s", Math.round(lock.fraction() * 100), name);
    }

    static String distanceLine(GameState s, CombatTarget target) {
        float km = s.ship.position.distance(target.position());
        String fire = s.combat.weaponsFree ? "WEAPONS FREE" : "WEAPONS HOLD";
        return String.format("%.1f KM   %s [G]   ORBIT [O]  RANGE [K]", km, fire);
    }

    /** A weapon's name and its chance to hit, or that the target is out of its reach. */
    static String weaponLine(WeaponSpec weapon, DamageModel.Shooter from, CombatTarget target) {
        if (!DamageModel.inRange(weapon, from, target)) {
            return String.format("%-14s OUT OF RANGE (%.0f KM)", weapon.name(), weapon.range());
        }
        double chance = DamageModel.hitChance(weapon, from, target, CombatRules.get().engagement().accuracy());
        return String.format("%-14s %3.0f%% TO HIT", weapon.name(), chance * 100);
    }

    private static void drawWeapons(HudOverlay hud, GameState s, float y, List<WeaponMount> mounts) {
        if (mounts.isEmpty()) {
            hud.drawText(X + 12, y, 1.3f, "NO WEAPONS FITTED", HudOverlay.MUTED);
            return;
        }
        DamageModel.Shooter from = new DamageModel.Shooter(s.ship.position, s.ship.velocity);
        HudOverlay.Rgba color = s.combat.weaponsFree ? HudOverlay.GREEN : HOLD;
        for (int i = 0; i < mounts.size(); i++) {
            hud.drawText(X + 12, y + i * WEAPON_ROW, 1.3f, weaponLine(mounts.get(i).weapon, from, s.combat.lock.target()), color);
        }
    }

    private static void drawBar(HudOverlay hud, float y, double fraction, HudOverlay.Rgba color) {
        hud.drawRect(X + BAR_X, y, BAR_WIDTH, 12, BAR_BACK);
        hud.drawRect(X + BAR_X, y, BAR_WIDTH * (float) fraction, 12, color);
        String label = color == HullGauges.SHIELD_COLOR ? "SHIELD" : "HULL";
        hud.drawText(X + 12, y + 1, 1.25f, label, color);
        hud.drawText(X + BAR_X + BAR_WIDTH + 10, y + 1, 1.25f, String.format("%.0f%%", fraction * 100), HudOverlay.WHITE);
    }
}
