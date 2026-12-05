package spaceinc.directive;

import spaceinc.combat.threat.ThreatDirector;
import spaceinc.config.DirectiveRules;
import spaceinc.config.DirectiveRules.Ending;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.ui.story.StoryWindowState;
import spaceinc.world.GalaxyMap;

import java.util.Locale;

/**
 * FOREMAN's directive and the one order the company may give in its place. It opens once the Foundry
 * falls: hailing the relay then opens the DIRECTIVE window, where an ending is clicked once to arm it
 * and again to confirm. The choice is final for the save.
 */
public final class Directive {
    /** The faction FOREMAN commands. */
    static final String VOID = "VOID";

    public final DirectiveRules rules = DirectiveRules.get();
    private Ending ending;
    private double chosenAt;
    /** The system the ship was last seen in, to notice arriving at the relay. */
    private String lastSystem;

    /** What a save keeps: the ending's name, or empty for none yet, and when it was chosen. */
    public record Saved(String ending, double chosenAt) {
        public static final Saved NONE = new Saved("", 0.0);
    }

    public Saved saved() {
        return new Saved(ending == null ? "" : ending.name(), chosenAt);
    }

    public void restore(Saved saved) {
        ending = parse(saved.ending());
        chosenAt = ending == null ? 0.0 : saved.chosenAt();
        lastSystem = null;
    }

    private static Ending parse(String name) {
        for (Ending e : Ending.values()) {
            if (e.name().equals(name)) return e;
        }
        return null;
    }

    /** The ending chosen, or null if none has been. */
    public Ending ending() {
        return ending;
    }

    /** Seconds of play when the ending was chosen. */
    public double chosenAt() {
        return chosenAt;
    }

    public boolean isSettled() {
        return ending != null;
    }

    /** True once the campaign that opens it has been won. */
    public boolean isOpen(GameState s) {
        return s.company.campaigns.hasWon(rules.opensAfter());
    }

    /** True if Rewrite the directive can be chosen now. */
    public boolean canRewrite(GameState s) {
        return RewriteConditions.allMet(s, rules.rewrite());
    }

    /** Every frame: arriving where the relay is, LEDGER points it out. */
    public void update(GameState s) {
        if (s.currentSystemId.equals(lastSystem)) return;
        lastSystem = s.currentSystemId;
        if (Relay.isHere(s)) StoryEvents.raise(s, StoryEvent.RELAY_FOUND, null);
    }

    /** HAIL on the relay's card. @return what the status line says */
    public String hail(GameState s) {
        if (isSettled()) return "THE DIRECTIVE IS SETTLED: " + rules.ending(ending).name();
        if (!Relay.isNear(s)) return String.format(Locale.ROOT, "COME WITHIN %.0f KM TO HAIL THE RELAY", rules.relay().near());
        if (!isOpen(s)) {
            StoryEvents.raise(s, StoryEvent.RELAY_DENIED, null);
            return "ACCESS DENIED: UNSANCTIONED PERSONNEL";
        }
        StoryWindowState w = s.storyWindows;
        w.closeAll();
        w.directiveOpen = true;
        StoryEvents.raise(s, StoryEvent.DIRECTIVE_OPENED, null);
        return "THE DIRECTIVE IS OPEN";
    }

    /**
     * An ending's button in the DIRECTIVE window: the first click arms it, the second chooses it.
     *
     * @return what the status line says
     */
    public String press(GameState s, Ending pressed) {
        if (isSettled()) return "THE DIRECTIVE IS SETTLED";
        if (pressed == Ending.REWRITE && !canRewrite(s)) return "REWRITE NEEDS EVERY CONDITION MET";
        StoryWindowState w = s.storyWindows;
        if (!pressed.name().equals(w.directiveArmed)) {
            w.directiveArmed = pressed.name();
            StoryEvents.raise(s, StoryEvent.DIRECTIVE_ARMED, pressed.name());
            return rules.ending(pressed).name() + ": SURE? CLICK AGAIN TO CONFIRM. IT CANNOT BE UNDONE";
        }
        choose(s, pressed);
        return "THE DIRECTIVE IS SETTLED: " + rules.ending(pressed).name();
    }

    /** The order is given: FOREMAN's Void stops raiding, and the ending card shows. */
    void choose(GameState s, Ending chosen) {
        ending = chosen;
        chosenAt = s.playClock.seconds();
        for (GalaxyMap.SystemNode node : s.galaxyMap.systems) {
            s.combat.threat.tributeUntil.put(ThreatDirector.tributeKey(node.id, VOID), Double.POSITIVE_INFINITY);
        }
        StoryWindowState w = s.storyWindows;
        w.closeAll();
        w.endingCardOpen = true;
        StoryEvents.raise(s, StoryEvent.DIRECTIVE_CHOSEN, chosen.name());
    }
}
