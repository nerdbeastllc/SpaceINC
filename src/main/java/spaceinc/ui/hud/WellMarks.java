package spaceinc.ui.hud;

import spaceinc.config.WellRules;
import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.structures.PlayerStructure;
import spaceinc.wells.PlayerGates;
import spaceinc.wells.Stir;
import spaceinc.world.GalaxyMap;

import java.util.function.Function;

/**
 * The galaxy map's wells and gate links: a note under each system with a known well, and dotted
 * lines for the core's gates and the company's.
 */
final class WellMarks {
    private static final HudOverlay.Rgba CORE_LINK = new HudOverlay.Rgba(0.35f, 0.85f, 1.00f, 0.35f);
    private static final HudOverlay.Rgba COMPANY_LINK = new HudOverlay.Rgba(1.00f, 0.84f, 0.42f, 0.85f);
    private static final HudOverlay.Rgba LIVING = new HudOverlay.Rgba(0.80f, 0.60f, 1.00f, 0.95f);
    /** Pixels between the dots of a link. */
    private static final float DOT_GAP = 9f;

    private WellMarks() {}

    /** "WELL", "LIVING WELL" or "COMPANY GATE" under a system whose well is known. */
    static void drawNote(HudOverlay hud, GameState s, String systemId, float x, float y) {
        WellRules.Well well = s.wells.rules.in(systemId);
        if (well == null || !s.wells.isKnown(systemId)) return;
        PlayerStructure gate = PlayerGates.gateAt(s, systemId);
        if (gate != null) {
            hud.drawText(x, y, 1.1f, gate.proto ? "GATE BUILDING" : "COMPANY GATE", HudOverlay.GOLD);
            return;
        }
        boolean living = Stir.isLiving(s, well);
        hud.drawText(x, y, 1.1f, living ? "LIVING WELL" : "WELL", living ? LIVING : HudOverlay.MUTED);
    }

    /** Dotted lines between gate-linked systems: faint for the core's, gold for the company's. */
    static void drawLinks(HudOverlay hud, GameState s, Function<GalaxyMap.SystemNode, HudOverlay.Pos> place, WindowRect panel) {
        for (GalaxyMap.SystemNode node : s.galaxyMap.systems) {
            for (String link : node.gateLinks) {
                if (node.id.compareTo(link) < 0) dots(hud, new Line(place.apply(node), place.apply(s.galaxyMap.findById(link))), CORE_LINK, panel);
            }
        }
        for (PlayerStructure gate : s.playerStructures) {
            if (!gate.type.isGate() || gate.systemId.compareTo(gate.gateTo) > 0) continue;
            if (!PlayerGates.isLinked(s, gate)) continue;
            dots(hud, new Line(place.apply(s.galaxyMap.findById(gate.systemId)), place.apply(s.galaxyMap.findById(gate.gateTo))), COMPANY_LINK, panel);
        }
    }

    private record Line(HudOverlay.Pos from, HudOverlay.Pos to) {}

    private static void dots(HudOverlay hud, Line line, HudOverlay.Rgba colour, WindowRect panel) {
        float dx = line.to().x - line.from().x;
        float dy = line.to().y - line.from().y;
        int steps = (int) (Math.hypot(dx, dy) / DOT_GAP);
        for (int i = 1; i < steps; i++) {
            float x = line.from().x + dx * i / steps;
            float y = line.from().y + dy * i / steps;
            if (HudOverlay.isInsideMap(x, y, panel)) hud.drawRect(x - 1f, y - 1f, 2f, 2f, colour);
        }
    }
}
