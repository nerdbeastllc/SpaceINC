package spaceinc.ui.story;

import spaceinc.directive.Epilogue;
import spaceinc.game.GameState;
import spaceinc.ui.company.Page;
import spaceinc.ui.hud.HudOverlay;

/** The epilogue once an ending is chosen: one card at a time, each a short scene with a spoken line. */
public final class EndingCard {
    static final String HINT = "ESC TO CLOSE";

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

    static Page page(GameState s) {
        boolean last = s.storyWindows.epilogueCard == Epilogue.cards(s).size() - 1;
        Page page = StoryCardPage.open(s);
        page.button(0, last ? "CLOSE" : "GO ON", HudOverlay.GREEN, Epilogue::next);
        StoryCardPage.fill(page, s, Epilogue.showing(s));
        if (last) page.gap(Page.GAP).text("THE GAME IS SAVED. PLAY GOES ON.", StoryCardPage.TEXT, HudOverlay.CYAN);
        return page;
    }
}
