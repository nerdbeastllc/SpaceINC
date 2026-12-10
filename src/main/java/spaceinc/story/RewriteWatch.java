package spaceinc.story;

import spaceinc.game.GameState;

/**
 * Notices the Holdouts' standing falling below what Rewrite needs, between THE CODES and the
 * ending, so LEDGER can say so: once each time it falls, and again only after it has come back.
 */
final class RewriteWatch {
    static final String FACTION = "HOLDOUTS";
    static final String CODES = "THE_CODES";

    /** The band last seen, or null until the game has been looked at once. */
    private StandingBand last;

    /** A game begins with nothing seen, so a game loaded below the band is not told off for it. */
    void settle() {
        last = null;
    }

    void notice(GameState s) {
        StandingBand needs = s.directive.rules.rewrite().holdouts();
        StandingBand now = s.story.reputation.band(FACTION);
        boolean slipped = last != null && last.atLeast(needs) && !now.atLeast(needs);
        last = now;
        if (slipped && open(s)) StoryEvents.raise(s, StoryEvent.REWRITE_SLIPPING, FACTION);
    }

    /** True while the ending can still be chosen: THE CODES done, and no ending yet. */
    static boolean open(GameState s) {
        return s.story.missions.isDone(CODES) && !s.directive.isSettled();
    }
}
