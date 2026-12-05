package spaceinc.ui.company;

import spaceinc.config.ItemCatalog;
import spaceinc.config.WellRules;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.wells.PlayerGates;
import spaceinc.wells.Stir;

import java.util.Locale;
import java.util.Map;

/**
 * The gate window, opened by JUMP GATE on the build menu with a well targeted: what a gate costs,
 * and the known wells it may lead to, each with LINK. A living well at either end asks twice.
 */
public final class GateWindow {
    static final float WIDTH = 760f;
    static final float TOP = 90f;
    static final String TITLE = "JUMP GATE";
    static final String HINT = "ESC TO CLOSE";
    private static final float TEXT = 1.25f;

    private GateWindow() {}

    public static void draw(HudOverlay hud, GameState s) {
        if (s.storyWindows.gateFrom != null) page(s).draw(hud, TITLE, HINT);
    }

    /** A click while the window is open. @return true if it was on the window */
    public static boolean click(GameState s, float x, float y) {
        if (s.storyWindows.gateFrom == null) return false;
        Page page = page(s);
        if (!page.area().contains(x, y)) return false;
        page.press(s, x, y);
        return true;
    }

    static Page page(GameState s) {
        String from = s.storyWindows.gateFrom;
        WellRules rules = s.wells.rules;
        Page page = new Page((s.winWidth - WIDTH) * 0.5f, TOP, WIDTH).gap(34f);
        page.text("FROM " + s.galaxyMap.findById(from).name + " · " + kind(s, rules.in(from)), 1.45f, HudOverlay.GOLD);
        page.text(cost(rules.gate()), TEXT, HudOverlay.WHITE);
        page.text("BUILDERS BRING THE PARTS. THE FAR END APPEARS WHEN IT IS FINISHED.", TEXT, HudOverlay.MUTED).gap(Page.GAP);
        page.text("LEAD IT TO", 1.35f, HudOverlay.CYAN);
        for (WellRules.Well to : PlayerGates.destinations(s, from)) row(page, s, to);
        return page;
    }

    private static void row(Page page, GameState s, WellRules.Well to) {
        boolean armed = to.system().equals(s.storyWindows.gateArmed);
        page.button(0, armed ? "SURE? CLICK AGAIN" : "LINK", armed ? HudOverlay.GOLD : HudOverlay.GREEN,
            w -> w.setStatus(PlayerGates.build(w, to.system())));
        page.text(s.galaxyMap.findById(to.system()).name + " · " + kind(s, to), TEXT, Stir.isLiving(s, to) ? HudOverlay.GOLD : HudOverlay.WHITE).gap(6f);
    }

    /** What the well is; a living well's gate is free once the wells stir, and the empty wells have woken. */
    static String kind(GameState s, WellRules.Well well) {
        if (Stir.isOn(s) && well.kind() != WellRules.Kind.CORE) return "LIVING WELL: THE CHOIR WELCOMES GATES";
        return switch (well.kind()) {
            case CORE -> "THE CORE";
            case EMPTY -> "EMPTY WELL";
            case LIVING -> "LIVING WELL: COSTS HOLDOUT AND DRIFTBORN STANDING";
        };
    }

    /** The build menu's line: the fee and the parts. */
    public static String costText() {
        return cost(spaceinc.config.WellRules.get().gate());
    }

    /** "FEE 2,000,000 CR · 60 WGL 80 BEAM ..." */
    static String cost(WellRules.Gate gate) {
        StringBuilder parts = new StringBuilder();
        for (Map.Entry<String, Integer> e : gate.parts().entrySet()) {
            ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(e.getKey());
            parts.append(' ').append(e.getValue()).append(' ').append(spec == null ? e.getKey() : spec.shortCode);
        }
        return String.format(Locale.ROOT, "FEE %,d CR ·%s", gate.fee(), parts);
    }
}
