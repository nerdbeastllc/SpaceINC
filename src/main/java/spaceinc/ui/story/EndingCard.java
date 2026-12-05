package spaceinc.ui.story;

import spaceinc.config.DirectiveRules;
import spaceinc.directive.Epilogue;
import spaceinc.game.GameState;
import spaceinc.ui.company.Page;
import spaceinc.ui.hud.HudOverlay;

/** The epilogue once an ending is chosen: one card at a time, each a short scene with a spoken line. */
public final class EndingCard {
    static final float WIDTH = 720f;
    static final float TOP = 140f;
    static final String HINT = "ESC TO CLOSE";
    static final float TEXT = 1.3f;

    private EndingCard() {}

    public static void draw(HudOverlay hud, GameState s) {
        if (Epilogue.showing(s) != null) page(s).draw(hud, title(s), HINT);
    }

    /** A click while a card is open. @return true if it was on the card */
    public static boolean click(GameState s, float x, float y) {
        if (Epilogue.showing(s) == null) return false;
        Page page = page(s);
        if (!page.area().contains(x, y)) return false;
        page.press(s, x, y);
        return true;
    }

    /** "SHUT IT DOWN · 1 / 3": the ending, and how far through its epilogue. */
    static String title(GameState s) {
        String ending = s.directive.rules.ending(s.directive.ending()).name();
        return ending + " · " + (s.storyWindows.epilogueCard + 1) + " / " + Epilogue.cards(s).size();
    }

    /** "MARGIT VANCE: THE FRONTIER IS OPEN FOR BUSINESS...": who speaks on the card, and what they say. */
    static String said(GameState s, DirectiveRules.EpilogueCard card) {
        String who = s.story.comms.speaker(card.said().speaker()).name();
        return (who + ": " + card.said().text()).toUpperCase(java.util.Locale.ROOT);
    }

    static Page page(GameState s) {
        DirectiveRules.EpilogueCard card = Epilogue.showing(s);
        boolean last = s.storyWindows.epilogueCard == Epilogue.cards(s).size() - 1;
        Page page = new Page((s.winWidth - WIDTH) * 0.5f, TOP, WIDTH).gap(34f);
        page.button(0, last ? "CLOSE" : "GO ON", HudOverlay.GREEN, Epilogue::next);
        page.text(card.title(), 1.6f, HudOverlay.GOLD).gap(Page.GAP);
        for (String text : card.text()) {
            for (String line : TextWrap.lines(text, page.chars(TEXT, false))) page.text(line, TEXT, HudOverlay.WHITE);
        }
        page.gap(Page.GAP);
        for (String line : TextWrap.lines(said(s, card), page.chars(TEXT, false))) page.text(line, TEXT, HudOverlay.MUTED);
        if (last) page.gap(Page.GAP).text("THE GAME IS SAVED. PLAY GOES ON.", TEXT, HudOverlay.CYAN);
        return page;
    }
}
