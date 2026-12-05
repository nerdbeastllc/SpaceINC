package spaceinc.ui.story;

import spaceinc.config.DirectiveRules;
import spaceinc.directive.Directive;
import spaceinc.game.GameState;
import spaceinc.ui.company.Page;
import spaceinc.ui.hud.HudOverlay;

/** The card shown once an ending is chosen: what happened at once, and what the frontier becomes. */
public final class EndingCard {
    static final float WIDTH = 720f;
    static final float TOP = 140f;
    static final String TITLE = "THE DIRECTIVE IS SETTLED";
    static final String HINT = "ESC TO CLOSE";
    static final float TEXT = 1.3f;

    private EndingCard() {}

    public static void draw(HudOverlay hud, GameState s) {
        if (s.storyWindows.endingCardOpen && s.directive.isSettled()) page(s).draw(hud, TITLE, HINT);
    }

    /** A click while the card is open. @return true if it was on the card */
    public static boolean click(GameState s, float x, float y) {
        if (!s.storyWindows.endingCardOpen) return false;
        Page page = page(s);
        if (!page.area().contains(x, y)) return false;
        page.press(s, x, y);
        return true;
    }

    static Page page(GameState s) {
        Directive d = s.directive;
        DirectiveRules.EndingText text = d.rules.ending(d.ending());
        Page page = new Page((s.winWidth - WIDTH) * 0.5f, TOP, WIDTH).gap(34f);
        page.button(0, "GO ON", HudOverlay.GREEN, w -> w.storyWindows.closeAll());
        page.text(text.name(), 1.6f, HudOverlay.GOLD).gap(Page.GAP);
        for (String line : TextWrap.lines(text.now(), page.chars(TEXT, false))) page.text(line, TEXT, HudOverlay.WHITE);
        page.gap(Page.GAP);
        page.text("WHAT THE FRONTIER BECOMES", TEXT, HudOverlay.CYAN);
        for (String line : TextWrap.lines(text.becomes(), page.chars(TEXT, false))) page.text(line, TEXT, HudOverlay.MUTED);
        page.gap(Page.GAP);
        page.text("THE GAME IS SAVED. PLAY GOES ON.", TEXT, HudOverlay.MUTED);
        return page;
    }
}
