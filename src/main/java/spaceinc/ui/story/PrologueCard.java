package spaceinc.ui.story;

import spaceinc.game.GameState;
import spaceinc.story.Prologue;
import spaceinc.ui.WindowRect;
import spaceinc.ui.company.Page;
import spaceinc.ui.hud.HudOverlay;

/**
 * The prologue at the start of a STORY game, over a dimmed screen while the game is paused. While it shows
 * it takes every click and key: GO ON or START moves on, SKIP or ESC closes it.
 */
public final class PrologueCard {
    static final String HINT = "ESC TO SKIP";
    static final HudOverlay.Rgba DIM = new HudOverlay.Rgba(0f, 0f, 0f, 0.7f);

    private PrologueCard() {}

    public static boolean isOpen(GameState s) {
        return Prologue.showing(s) != null;
    }

    public static void draw(HudOverlay hud, GameState s) {
        if (!isOpen(s)) return;
        hud.drawRect(0f, 0f, s.winWidth, s.winHeight, DIM);
        page(s).draw(hud, title(s), HINT);
    }

    /** A click while the prologue shows, on a button or not: it is always taken. */
    public static void click(GameState s, float x, float y) {
        page(s).press(s, x, y);
    }

    /** Where a button of the card showing is, such as SKIP, or null if it has none. */
    public static WindowRect button(GameState s, String label) {
        return page(s).buttonRect(label);
    }

    /** "PROLOGUE · 1 / 2". */
    static String title(GameState s) {
        return "PROLOGUE · " + (s.storyWindows.prologueCard + 1) + " / " + Prologue.cards().size();
    }

    static Page page(GameState s) {
        Page page = StoryCardPage.open(s);
        page.button(0, Prologue.onLast(s) ? "START" : "GO ON", HudOverlay.GREEN, Prologue::next);
        if (s.storyWindows.prologueCard == 0) page.button(1, "SKIP", HudOverlay.MUTED, Prologue::skip);
        return StoryCardPage.fill(page, s, Prologue.showing(s));
    }
}
