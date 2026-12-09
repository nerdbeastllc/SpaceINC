package spaceinc.ui.hud;

import spaceinc.config.CombatRules;
import spaceinc.world.GalaxyMap;

/**
 * How dangerous a system is, as the galaxy map shows it: "TIER 1 SECURE" in green up to
 * "TIER 5 LAWLESS" in red.
 */
final class ThreatTierLabel {
    private static final HudOverlay.Rgba[] COLORS = {
        new HudOverlay.Rgba(0.36f, 0.88f, 0.48f, 0.95f),
        new HudOverlay.Rgba(0.78f, 0.90f, 0.30f, 0.95f),
        new HudOverlay.Rgba(1.00f, 0.80f, 0.24f, 0.95f),
        new HudOverlay.Rgba(1.00f, 0.52f, 0.20f, 0.95f),
        new HudOverlay.Rgba(1.00f, 0.26f, 0.26f, 0.95f)
    };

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
}
