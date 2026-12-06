package spaceinc.ui.story;

import spaceinc.config.StoryCard;
import spaceinc.game.GameState;
import spaceinc.ui.company.Page;
import spaceinc.ui.hud.HudOverlay;

import java.util.Locale;

/** The page a story card is drawn on, for the prologue and the epilogue: its title, text and spoken line. */
final class StoryCardPage {
    static final float WIDTH = 720f;
    static final float TOP = 140f;
    static final float TEXT = 1.3f;

    private StoryCardPage() {}

    /** An empty card in the middle of the screen; buttons added next sit on its top line. */
    static Page open(GameState s) {
        return new Page((s.winWidth - WIDTH) * 0.5f, TOP, WIDTH).gap(34f);
    }

    /** Writes the card's title, text and line onto the page. */
    static Page fill(Page page, GameState s, StoryCard card) {
        page.text(card.title(), 1.6f, HudOverlay.GOLD).gap(Page.GAP);
        for (String text : card.text()) lines(page, text, HudOverlay.WHITE);
        page.gap(Page.GAP);
        lines(page, said(s, card), HudOverlay.MUTED);
        return page;
    }

    /** "OFFICER OKAFOR: LOT 7. ONE SURVEY SHIP...": who speaks on the card, and what they say. */
    static String said(GameState s, StoryCard card) {
        String who = s.story.comms.speaker(card.said().speaker()).name();
        return (who + ": " + card.said().text()).toUpperCase(Locale.ROOT);
    }

    private static void lines(Page page, String text, HudOverlay.Rgba color) {
        for (String line : TextWrap.lines(text, page.chars(TEXT, false))) page.text(line, TEXT, color);
    }
}
