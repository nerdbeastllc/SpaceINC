package spaceinc.directive;

import spaceinc.config.DirectiveRules;
import spaceinc.game.GameState;
import spaceinc.ui.story.StoryWindowState;

import java.util.List;

/**
 * The epilogue shown once an ending is chosen: a few cards in turn, each with a spoken line. GO ON
 * moves to the next and closes after the last; it can be seen again from the company window.
 */
public final class Epilogue {
    private Epilogue() {}

    /** The cards for the ending chosen, or none before one is. */
    public static List<DirectiveRules.EpilogueCard> cards(GameState s) {
        Directive d = s.directive;
        return d.isSettled() ? d.rules.epilogue(d.ending()) : List.of();
    }

    /** The card showing, or null when the epilogue is closed. */
    public static DirectiveRules.EpilogueCard showing(GameState s) {
        int card = s.storyWindows.epilogueCard;
        List<DirectiveRules.EpilogueCard> cards = cards(s);
        return card >= 0 && card < cards.size() ? cards.get(card) : null;
    }

    /** Opens the epilogue at its first card. */
    public static void replay(GameState s) {
        show(s, 0);
    }

    /** GO ON: the next card, or closed after the last. */
    public static void next(GameState s) {
        int card = s.storyWindows.epilogueCard + 1;
        if (card < cards(s).size()) show(s, card);
        else s.storyWindows.closeAll();
    }

    static void show(GameState s, int card) {
        List<DirectiveRules.EpilogueCard> cards = cards(s);
        if (card >= cards.size()) return;
        StoryWindowState w = s.storyWindows;
        w.closeAll();
        w.epilogueCard = card;
        s.story.comms.insist(cards.get(card).said(), s.playClock.seconds());
    }
}
