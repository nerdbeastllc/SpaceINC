package spaceinc.story;

import spaceinc.config.CommsRules;
import spaceinc.config.InductionRules;
import spaceinc.config.MissionRules;
import spaceinc.config.StoryRules;
import spaceinc.config.TipRules;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** The story's state in a game: comms, the comms log, reputation, LEDGER's tours, and where the ship has been. */
public final class Story {
    public final CommsLog log;
    public final Comms comms;
    public final Reputation reputation;
    public final Tours tours;
    /** The induction, the first of the tours. */
    public final Induction induction;
    /** The story missions; saved apart from the rest of the story. */
    public final Missions missions = new Missions(MissionRules.get());
    final Set<String> visited = new LinkedHashSet<>();
    /** Fabrication yards the ship has found, by station id. */
    final Set<String> found = new LinkedHashSet<>();
    final StoryWatch watch = new StoryWatch();
    final IdleDrones idleDrones = new IdleDrones();
    final SupplyWatch supplies = new SupplyWatch();
    final RewriteWatch rewrite = new RewriteWatch();
    /** LEDGER's tips, said once a game each. */
    public final Tips tips = new Tips(TipRules.get());
    final Random random;
    /** Play time of the next rumour; 0 until one is planned. */
    double nextRumourAt;
    /** While true, events change nothing and nobody speaks: no game has begun, or one is being set up. */
    boolean muted = true;

    public Story() {
        this(StoryRules.get(), InductionRules.tours(), new Random());
    }

    public Story(StoryRules rules, List<InductionRules> tours, Random random) {
        this.random = random;
        this.tours = new Tours(tours);
        this.induction = this.tours.first();
        this.log = new CommsLog(rules.comms().logSize());
        this.comms = new Comms(rules.comms(), log, random);
        this.reputation = new Reputation(rules.reputation());
    }

    /** Everything back to a new game's start. */
    public void reset() {
        restore(Saved.NEW_GAME);
    }

    /** Puts back a saved story. */
    public void restore(Saved saved) {
        log.restore(saved.log());
        comms.restore(saved.said());
        reputation.restore(saved.standing(), saved.met());
        visited.clear();
        visited.addAll(saved.visited());
        found.clear();
        found.addAll(saved.found());
        tours.restore(saved.tours());
        missions.restore(Missions.Saved.NONE);
        nextRumourAt = 0.0;
    }

    /** What a save keeps of the story. */
    public Saved saved() {
        return new Saved(log.newestFirst(), comms.said(), reputation.standings(), reputation.met(),
            new Places(Set.copyOf(visited), Set.copyOf(found)), tours.saved());
    }

    /**
     * A story as saved: the log newest first, lines said once, standing by faction, factions met,
     * where the ship has been, and how far each tour has got, by id.
     */
    public record Saved(List<CommsMessage> log, Set<String> said, Map<String, Double> standing,
                        Set<String> met, Places places, Map<String, Induction.Saved> tours) {
        /** A new game's story: nothing said, every faction at its start, no tour yet. */
        public static final Saved NEW_GAME = new Saved(List.of(), Set.of(), Map.of(), Set.of(), Places.NONE, Map.of());

        public Set<String> visited() {
            return places.visited();
        }

        public Set<String> found() {
            return places.found();
        }
    }

    /** Systems the ship has been to, and fabrication yards it has found, by id. */
    public record Places(Set<String> visited, Set<String> found) {
        public static final Places NONE = new Places(Set.of(), Set.of());
    }

    /** The wait before the next rumour, at random between the shortest and longest. */
    double rumourWait() {
        double[] minutes = CommsRules.get().rumourMinutes();
        return (minutes[0] + random.nextDouble() * (minutes[1] - minutes[0])) * 60.0;
    }
}
