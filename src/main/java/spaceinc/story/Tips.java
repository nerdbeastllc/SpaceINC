package spaceinc.story;

import spaceinc.config.InductionRules;
import spaceinc.config.TipRules;
import spaceinc.game.GameState;

/**
 * LEDGER's tips: short advice, each said once a game, when the player could do something
 * useful they may not know about. A tip is said only when the game is calm: the induction is
 * over, no tour is on offer or under way, nothing is hostile here, the ship is not warping, no
 * menu or map is open, and the last tip was at least the gap ago. Which tips have been said
 * is kept with the lines said once, so it is saved with them.
 */
public final class Tips {
    /** How often, in seconds of play, the tips are looked at. */
    static final double CHECK_SECONDS = 1.0;
    /** What a tip's key starts with among the lines said once. */
    static final String KEY = "tip:";

    private final TipRules rules;
    private double nextCheck;
    private double quietUntil;

    public Tips(TipRules rules) {
        this.rules = rules;
    }

    /** A new game or a loaded one: tips may come as soon as the game is calm. */
    void settle() {
        nextCheck = 0.0;
        quietUntil = 0.0;
    }

    /** Looks at the tips once a second, and says the first that is due if the game is calm. */
    void notice(GameState s) {
        double now = s.playClock.seconds();
        if (now < nextCheck) return;
        nextCheck = now + CHECK_SECONDS;
        if (now < quietUntil || !s.settings.ledgerTips() || !isCalm(s)) return;
        for (TipRules.Tip tip : rules.tips()) {
            if (isDue(s, tip)) {
                say(s, tip, now);
                return;
            }
        }
    }

    /** Says a tip now, whatever the game is doing, for play testing. False if there is no tip with this id. */
    public boolean sayNow(GameState s, String id) {
        TipRules.Tip tip = rules.tip(id);
        if (tip == null) return false;
        say(s, tip, s.playClock.seconds());
        return true;
    }

    /** Forgets which tips have been said, for play testing, so each can come again. */
    public void forgetAll(GameState s) {
        s.story.comms.forget(KEY);
        quietUntil = 0.0;
    }

    /** True if the tip with this id has been said in this game. */
    public boolean said(GameState s, String id) {
        return s.story.comms.hasSaid(KEY + id);
    }

    private void say(GameState s, TipRules.Tip tip, double now) {
        s.story.comms.markSaid(KEY + tip.id());
        s.story.comms.insist(tip.line(), now);
        quietUntil = now + rules.gapMinutes() * 60.0;
    }

    private boolean isDue(GameState s, TipRules.Tip tip) {
        if (said(s, tip.id())) return false;
        if (tip.unless() != null && met(s, tip.unless())) return false;
        return tip.when().stream().allMatch(goal -> met(s, goal));
    }

    private static boolean met(GameState s, InductionRules.Goal goal) {
        return goal.kind().met(s, goal, StepStart.of(s, goal));
    }

    /** True if nothing more pressing is going on: no tour, no danger, no menu. */
    static boolean isCalm(GameState s) {
        Tours tours = s.story.tours;
        if (!tours.first().isOver() || tours.anyActive()) return false;
        if (s.isPaused() || s.galaxyMapOpen || s.ship.isWarping()) return false;
        return s.combat.hostiles.isEmpty();
    }
}
