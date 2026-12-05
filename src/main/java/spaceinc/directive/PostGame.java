package spaceinc.directive;

import spaceinc.combat.threat.ThreatDirector;
import spaceinc.config.DirectiveRules;
import spaceinc.config.DirectiveRules.Ending;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import java.util.List;

/**
 * What the chosen ending does from then on, worked out from the ending each time it is asked, so
 * nothing but the ending needs saving: standing moved once and held, which faction raids the
 * frontier most, what becomes of the Void's outposts and ships, and where the Choir may graze.
 */
public final class PostGame {
    static final String HOLDOUTS = "HOLDOUTS";

    private PostGame() {}

    /** The ending's post-game rules, or null before an ending is chosen. */
    public static DirectiveRules.PostGame rules(GameState s) {
        Directive d = s.directive;
        return d.isSettled() ? d.rules.postGame(d.ending()) : null;
    }

    /** As the ending is chosen: standing moves once. */
    static void begin(GameState s, DirectiveRules.PostGame rules) {
        rules.standing().forEach((faction, by) -> StoryEvents.standing(s, faction, by));
        holdHoldouts(s, rules);
    }

    /** Every frame: Holdout standing stays at or below what the ending allows, and the threads' choices hold. */
    static void update(GameState s) {
        DirectiveRules.PostGame rules = rules(s);
        if (rules == null) return;
        holdHoldouts(s, rules);
        Aftermath.update(s);
    }

    private static void holdHoldouts(GameState s, DirectiveRules.PostGame rules) {
        double over = s.story.reputation.of(HOLDOUTS) - Aftermath.holdoutsAtMost(s, rules.holdoutsAtMost());
        if (over > 0.0) s.story.reputation.adjust(HOLDOUTS, -over);
    }

    /** The ship has come into a system: in the frontier, someone remarks on the frontier the ending made. */
    static void arrive(GameState s) {
        if (rules(s) == null || ThreatDirector.isCore(s)) return;
        StoryEvents.raise(s, StoryEvent.POSTGAME_ARRIVAL, s.directive.ending().name());
    }

    /**
     * What has become of an outpost of this faction here: null if it still stands as a raiders' base,
     * else the ending that took it (only the Void's outposts are taken).
     */
    public static Ending takenOutpost(GameState s, String faction) {
        Directive d = s.directive;
        return d.isSettled() && Directive.VOID.equals(faction) ? d.ending() : null;
    }

    /** Times an outpost's salvage that a Void outpost gone dark leaves. */
    public static int darkSalvage(GameState s) {
        DirectiveRules.PostGame rules = rules(s);
        return rules == null ? 0 : rules.darkSalvage();
    }

    /** The faction the ending favours for a frontier raid this time, if it flies here; else null. */
    public static HostileRules.Faction favoured(GameState s, List<HostileRules.Faction> here) {
        DirectiveRules.PostGame rules = rules(s);
        if (rules == null || rules.favoured() == null || ThreatDirector.isCore(s)) return null;
        HostileRules.Faction f = here.stream().filter(h -> h.key().equals(rules.favoured())).findFirst().orElse(null);
        return f != null && s.combat.random.nextDouble() < rules.favouredShare() ? f : null;
    }

    /** True if herds graze here whatever the odds and whatever gate stands: the frontier, after Rewrite. */
    public static boolean choirEverywhere(GameState s) {
        DirectiveRules.PostGame rules = rules(s);
        return rules != null && rules.choirEverywhere() && !ThreatDirector.isCore(s);
    }

    /** The Void ships on the company's side here, or null for none. */
    public static DirectiveRules.VoidAllies voidAllies(GameState s) {
        DirectiveRules.PostGame rules = rules(s);
        return rules == null || ThreatDirector.isCore(s) ? null : rules.voidAllies();
    }

    /** The Choir was harmed: where the Void now guards it, the Void comes for the ship. */
    public static void choirHarmed(GameState s) {
        if (!choirEverywhere(s)) return;
        boolean voidHere = s.combat.hostiles.all().stream().anyMatch(h -> h.isThreat() && h.faction.key().equals(Directive.VOID));
        if (voidHere) return;
        s.combat.allies.voids.clear();
        s.setStatus(s.combat.threat.avenge(s, Directive.VOID));
        StoryEvents.raise(s, StoryEvent.CHOIR_AVENGED, null);
    }
}
