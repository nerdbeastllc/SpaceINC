package spaceinc.ui.hud;

import spaceinc.combat.threat.SystemHeat;
import spaceinc.config.CombatRules;
import spaceinc.world.GalaxyMap;

/**
 * How dangerous a system is, as the galaxy map shows it: "TIER 1 SECURE" in green up to
 * "TIER 5 LAWLESS" in red, with a bar for how much heat the player's activity has raised there.
 */
final class ThreatTierLabel {
    private static final HudOverlay.Rgba[] COLORS = {
        new HudOverlay.Rgba(0.36f, 0.88f, 0.48f, 0.95f),
        new HudOverlay.Rgba(0.78f, 0.90f, 0.30f, 0.95f),
        new HudOverlay.Rgba(1.00f, 0.80f, 0.24f, 0.95f),
        new HudOverlay.Rgba(1.00f, 0.52f, 0.20f, 0.95f),
        new HudOverlay.Rgba(1.00f, 0.26f, 0.26f, 0.95f)
    };

    private static final float HEAT_BAR = 50f;
    private static final HudOverlay.Rgba HEAT_BACK = new HudOverlay.Rgba(0.10f, 0.13f, 0.19f, 0.95f);

    private ThreatTierLabel() {}

    static String text(GalaxyMap.SystemNode node) {
        CombatRules rules = CombatRules.get();
        int tier = rules.tierOf(node);
        return "TIER " + tier + " " + rules.tierLabel(tier);
    }

    /** The tier's color; tiers past the last color take the last one. */
    static HudOverlay.Rgba color(int tier) {
        int index = Math.max(1, Math.min(tier, COLORS.length)) - 1;
        return COLORS[index];
    }

    static void draw(HudOverlay hud, GalaxyMap.SystemNode node, float x, float y) {
        hud.drawText(x, y, 1.15f, text(node), color(CombatRules.get().tierOf(node)));
    }

    /** A bar for a system's heat, with the figure beside it; nothing for a cold system. */
    static void drawHeat(HudOverlay hud, double heat, float x, float y) {
        if (heat < 1.0) return;
        float fraction = (float) (heat / SystemHeat.MAX);
        hud.drawRect(x, y + 2, HEAT_BAR, 6, HEAT_BACK);
        hud.drawRect(x, y + 2, HEAT_BAR * fraction, 6, color(1 + Math.round(fraction * (COLORS.length - 1))));
        hud.drawText(x + HEAT_BAR + 6, y, 1.05f, "HEAT " + Math.round(heat), HudOverlay.MUTED);
    }
}
