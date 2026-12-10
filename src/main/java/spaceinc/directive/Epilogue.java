package spaceinc.directive;

import spaceinc.config.StoryCard;
import spaceinc.config.DirectiveRules;
import spaceinc.game.GameState;
import spaceinc.ui.story.StoryWindowState;

import java.util.ArrayList;
import java.util.List;

/**
 * The epilogue shown once an ending is chosen: a few cards in turn, each with a spoken line. GO ON
 * moves to the next and closes after the last; it can be seen again from the company window.
 */
public final class Epilogue {
    private Epilogue() {}

    /** The cards for the ending chosen, or none before one is; then the closing card, once it has been reached. */
    public static List<StoryCard> cards(GameState s) {
        Directive d = s.directive;
        if (!d.isSettled()) return List.of();
        List<StoryCard> cards = d.rules.epilogue(d.ending());
        if (!finaleReached(s)) return cards;
        List<StoryCard> all = new ArrayList<>(cards);
        all.add(d.rules.finale().card());
        return List.copyOf(all);
    }

    /** True once the mission the closing card follows is done. */
    public static boolean finaleReached(GameState s) {
        return s.story.missions.isDone(s.directive.rules.finale().after());
    }

    /** True while the closing card is the one showing. */
    public static boolean showingFinale(GameState s) {
        return finaleReached(s) && showing(s) == s.directive.rules.finale().card();
    }

    /** A story mission is done: if it is the one the closing card follows, the card opens. */
    public static void missionDone(GameState s, String missionId) {
        if (!missionId.equals(s.directive.rules.finale().after()) || !s.directive.isSettled()) return;
        show(s, cards(s).size() - 1);
    }

    /** The card showing, or null when the epilogue is closed. */
    public static StoryCard showing(GameState s) {
        int card = s.storyWindows.epilogueCard;
        List<StoryCard> cards = cards(s);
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
        List<StoryCard> cards = cards(s);
        if (card >= cards.size()) return;
        StoryWindowState w = s.storyWindows;
        w.closeAll();
        w.epilogueCard = card;
        s.story.comms.insist(cards.get(card).said(), s.playClock.seconds());
    }
}
