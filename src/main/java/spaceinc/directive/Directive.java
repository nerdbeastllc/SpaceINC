package spaceinc.directive;

import spaceinc.combat.threat.ThreatDirector;
import spaceinc.config.DirectiveRules;
import spaceinc.config.DirectiveRules.Ending;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.ui.story.StoryWindowState;
import spaceinc.world.GalaxyMap;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * FOREMAN's directive and the one order the company may give in its place. It opens once the Foundry
 * falls: hailing the relay then opens the DIRECTIVE window, where an ending is clicked once to arm it
 * and again to confirm. The choice is final for the save. In STORY an ending can be chosen only once
 * THE CODES is done: that mission's last step is to hail the relay and read the directive, which
 * the ending would otherwise leave waiting for ever. Choosing gives the company its top rank.
 */
public final class Directive {
    /** The faction FOREMAN commands. */
    static final String VOID = "VOID";
    /** The mission that leads to the relay; it must be done before an ending is chosen. */
    static final String THE_CODES = "THE_CODES";
    /** The missions before the choice, which an ending already chosen leaves no reason to offer. */
    static final List<String> BEFORE_THE_CHOICE = List.of(THE_CODES, "CASE_FOR_THE_DARK", "CASE_FOR_THE_CHOIR", "LOT_7");

    public final DirectiveRules rules = DirectiveRules.get();
    public final Eldest eldest = new Eldest(rules.eldest());
    private final VoidWorks works = new VoidWorks();
    private Ending ending;
    private double chosenAt;
    /** The system the ship was last seen in, to notice arriving at the relay. */
    private String lastSystem;

    /**
     * What a save keeps: the ending's name, or empty for none yet, and when it was chosen; when each
     * Void works last handed over its goods; and the eldest. The rest of the post-game is worked out
     * from the ending.
     */
    public record Saved(String ending, double chosenAt, Map<String, Double> worksCollected, Eldest.Saved eldest) {
        public static final Saved NONE = new Saved("", 0.0, Map.of(), Eldest.Saved.NONE);

        public Saved(String ending, double chosenAt) {
            this(ending, chosenAt, Map.of(), Eldest.Saved.NONE);
        }
    }

    public Saved saved() {
        if (ending == null) return Saved.NONE;
        return new Saved(ending.name(), chosenAt, Map.copyOf(works.collected), eldest.saved());
    }

    public void restore(Saved saved) {
        ending = parse(saved.ending());
        boolean settled = ending != null;
        chosenAt = settled ? saved.chosenAt() : 0.0;
        works.collected.clear();
        if (settled) works.collected.putAll(saved.worksCollected());
        eldest.restore(settled ? saved.eldest() : Eldest.Saved.NONE);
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
        return s.mode.hasStory() && s.company.campaigns.hasWon(rules.opensAfter());
    }

    /** True if Rewrite the directive can be chosen now. */
    public boolean canRewrite(GameState s) {
        return RewriteConditions.allMet(s, rules.rewrite());
    }

    /**
     * Every frame: arriving where the relay is, LEDGER points it out; arriving anywhere after the
     * ending, the post-game greets the ship and a Void works hands over its goods. The eldest listens.
     */
    public void update(GameState s, double dt) {
        PostGame.update(s);
        eldest.update(s, dt);
        if (s.currentSystemId.equals(lastSystem)) return;
        lastSystem = s.currentSystemId;
        if (Relay.isHere(s)) StoryEvents.raise(s, StoryEvent.RELAY_FOUND, null);
        if (!isSettled()) return;
        PostGame.arrive(s);
        if (ending == Ending.TAKE_COMMAND && VOID.equals(s.combat.outposts.heldBy(s))) {
            String took = works.collect(s, chosenAt);
            if (took != null) s.setStatus(took);
        }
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
        if (!codesRead(s)) return "FINISH OKAFOR'S MISSION THE CODES BEFORE YOU CHOOSE";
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

    /** True once THE CODES is done, or in a mode without the story. */
    static boolean codesRead(GameState s) {
        return !s.mode.hasStory() || s.story.missions.isDone(THE_CODES);
    }

    /**
     * After a load: a save whose ending was chosen before THE CODES had to be done settles the missions
     * before the choice, so they stop holding the post-game back, and has the top rank.
     */
    public void settleLoaded(GameState s) {
        if (!isSettled()) return;
        BEFORE_THE_CHOICE.stream().filter(id -> !s.story.missions.isDone(id)).forEach(s.story.missions::settle);
        reachTopRank(s);
    }

    private static void reachTopRank(GameState s) {
        s.company.ranking.reach(s, s.company.ranking.ranks().size());
    }

    /** The order is given: FOREMAN's Void stops raiding, the company reaches its top rank, and the epilogue begins. */
    void choose(GameState s, Ending chosen) {
        ending = chosen;
        chosenAt = s.playClock.seconds();
        reachTopRank(s);
        PostGame.begin(s, rules.postGame(chosen));
        for (GalaxyMap.SystemNode node : s.galaxyMap.systems) {
            s.combat.threat.tributeUntil.put(ThreatDirector.tributeKey(node.id, VOID), Double.POSITIVE_INFINITY);
        }
        StoryEvents.raise(s, StoryEvent.DIRECTIVE_CHOSEN, chosen.name());
        Epilogue.show(s, 0);
    }
}
