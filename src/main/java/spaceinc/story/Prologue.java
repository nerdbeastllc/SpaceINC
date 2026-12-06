package spaceinc.story;

import spaceinc.config.StoryCard;
import spaceinc.config.StoryRules;
import spaceinc.game.GameState;
import spaceinc.ui.story.StoryWindowState;

import java.util.List;

/**
 * The prologue at the start of a STORY game: a few cards in turn, each with a line said at once. The game
 * is paused while it shows. GO ON moves on, START closes it after the last card, and SKIP or ESC closes
 * it at once; it can be seen again from the company window.
 */
public final class Prologue {
    private Prologue() {}

    public static List<StoryCard> cards() {
        return StoryRules.get().prologue();
    }

    /** True if a new game in this mode opens with the prologue. */
    public static boolean plays(GameState s) {
        return s.mode.hasStory() && !cards().isEmpty();
    }

    /** The card showing, or null when the prologue is closed. */
    public static StoryCard showing(GameState s) {
        int card = s.storyWindows.prologueCard;
        return card >= 0 && card < cards().size() ? cards().get(card) : null;
    }

    /** True on the prologue's last card, where GO ON becomes START. */
    public static boolean onLast(GameState s) {
        return s.storyWindows.prologueCard == cards().size() - 1;
    }

    /** A new game's first sight of the prologue: skipping it still has LEDGER greet the player. */
    public static void start(GameState s) {
        show(s, 0);
        s.storyWindows.prologueFirst = true;
    }

    /** Opens the prologue again from the company window. */
    public static void replay(GameState s) {
        show(s, 0);
    }

    /** GO ON: the next card, or closed after the last. */
    public static void next(GameState s) {
        int card = s.storyWindows.prologueCard + 1;
        if (card < cards().size()) show(s, card);
        else close(s);
    }

    /** SKIP or ESC: closed at once. On a first sight, LEDGER's greeting is said, since its card was not reached. */
    public static void skip(GameState s) {
        boolean greet = s.storyWindows.prologueFirst && !onLast(s);
        close(s);
        if (greet) StoryEvents.raise(s, StoryEvent.NEW_GAME);
    }

    private static void close(GameState s) {
        s.storyWindows.prologueCard = -1;
        s.storyWindows.prologueFirst = false;
    }

    private static void show(GameState s, int card) {
        if (card >= cards().size()) return;
        StoryWindowState w = s.storyWindows;
        boolean first = w.prologueFirst;
        w.closeAll();
        w.prologueCard = card;
        w.prologueFirst = first;
        s.story.comms.sayNow(cards().get(card).said(), s.playClock.seconds());
    }
}
