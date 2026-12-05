package spaceinc.ui.story;

import spaceinc.config.DirectiveRules;
import spaceinc.config.DirectiveRules.Ending;
import spaceinc.directive.Directive;
import spaceinc.directive.RewriteConditions;
import spaceinc.game.GameState;
import spaceinc.ui.company.Page;
import spaceinc.ui.hud.HudOverlay;

/**
 * The DIRECTIVE window, opened by hailing the relay once the Foundry has fallen: FOREMAN's directive,
 * LEDGER's offer, and the three endings, each clicked once to arm and again to choose. Rewrite shows
 * what it needs, met or not, and cannot be armed until all are.
 */
public final class DirectiveWindow {
    static final float WIDTH = 860f;
    static final float TOP = 60f;
    static final String TITLE = "THE DIRECTIVE";
    static final String HINT = "ESC TO CLOSE";
    static final float TEXT = 1.25f;
    static final HudOverlay.Rgba HALCYON = new HudOverlay.Rgba(0.70f, 0.72f, 0.76f, 1.0f);

    private DirectiveWindow() {}

    public static void draw(HudOverlay hud, GameState s) {
        if (s.storyWindows.directiveOpen) page(s).draw(hud, TITLE, HINT);
    }

    /** A click while the window is open. @return true if it was on the window */
    public static boolean click(GameState s, float x, float y) {
        if (!s.storyWindows.directiveOpen) return false;
        Page page = page(s);
        if (!page.area().contains(x, y)) return false;
        page.press(s, x, y);
        return true;
    }

    static Page page(GameState s) {
        DirectiveRules rules = s.directive.rules;
        Page page = new Page((s.winWidth - WIDTH) * 0.5f, TOP, WIDTH).gap(34f);
        for (String line : rules.text()) page.text(line, TEXT, HALCYON);
        page.gap(Page.GAP);
        for (String line : rules.charter()) page.text(line, TEXT, HudOverlay.GOLD);
        page.gap(Page.GAP * 2f);
        for (Ending ending : Ending.values()) ending(page, s, ending);
        return page;
    }

    private static void ending(Page page, GameState s, Ending ending) {
        Directive d = s.directive;
        DirectiveRules.EndingText text = d.rules.ending(ending);
        boolean armed = ending.name().equals(s.storyWindows.directiveArmed);
        boolean allowed = ending != Ending.REWRITE || d.canRewrite(s);
        page.button(0, label(armed, allowed), edge(armed, allowed), w -> choose(w, ending));
        page.text(text.name(), 1.45f, HudOverlay.CYAN);
        wrapped(page, "AT ONCE: " + text.now(), HudOverlay.WHITE);
        wrapped(page, "THEN: " + text.becomes(), HudOverlay.MUTED);
        if (ending == Ending.REWRITE) {
            for (RewriteConditions.Condition c : RewriteConditions.of(s, d.rules.rewrite())) {
                page.text((c.met() ? "MET      " : "NOT MET  ") + c.label(), TEXT, c.met() ? HudOverlay.GREEN : HudOverlay.GOLD);
            }
        }
        page.gap(Page.GAP * 2f);
    }

    static String label(boolean armed, boolean allowed) {
        if (armed) return "SURE? CLICK AGAIN";
        return allowed ? "CHOOSE" : "NOT YET";
    }

    private static HudOverlay.Rgba edge(boolean armed, boolean allowed) {
        if (armed) return HudOverlay.GOLD;
        return allowed ? HudOverlay.GREEN : HudOverlay.MUTED;
    }

    private static void wrapped(Page page, String text, HudOverlay.Rgba color) {
        for (String line : TextWrap.lines(text, page.chars(TEXT, true))) page.text(line, TEXT, color);
    }

    /** Arms or chooses an ending; once chosen, the game is saved at once. */
    private static void choose(GameState s, Ending ending) {
        s.setStatus(s.directive.press(s, ending));
        if (s.directive.isSettled()) s.autosave.now(s);
    }
}
