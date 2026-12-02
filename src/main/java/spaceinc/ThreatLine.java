package spaceinc;

/**
 * One line in the top-left panel saying how dangerous the current system is and what
 * the threat is doing: "TIER 1 SECURE // SECTOR CALM (12 MIN)", or "TIER 2 LOW RISK // HEAT 34 //
 * SCAVENGERS ACTIVE" once the player's activity has warmed the system.
 */
final class ThreatLine {
    static final float X = 30f;
    static final float Y = 108f;
    private static final HudOverlay.Rgba DANGER = new HudOverlay.Rgba(1.00f, 0.36f, 0.28f, 1.0f);

    private ThreatLine() {}

    static String text(GameState s) {
        GalaxyMap.SystemNode node = s.galaxyMap.findById(s.currentSystemId);
        double heat = s.combat.heat.of(s.currentSystemId);
        String warmth = heat >= 1.0 ? " // HEAT " + Math.round(heat) : "";
        return ThreatTierLabel.text(node) + warmth + " // " + s.combat.threat.outlook(s);
    }

    static void draw(HudOverlay hud, GameState s) {
        GalaxyMap.SystemNode node = s.galaxyMap.findById(s.currentSystemId);
        HudOverlay.Rgba color = s.combat.hostiles.isEmpty()
            ? ThreatTierLabel.color(CombatRules.get().tierOf(node)) : DANGER;
        hud.drawText(X, Y, 1.35f, text(s), color);
    }
}
