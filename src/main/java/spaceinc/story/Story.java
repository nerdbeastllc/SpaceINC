package spaceinc.story;

import spaceinc.config.CommsRules;
import spaceinc.config.StoryRules;

import java.util.LinkedHashSet;
import java.util.Random;
import java.util.Set;

/** The story's state in a game: comms, the comms log, reputation and the systems visited. */
public final class Story {
    public final CommsLog log;
    public final Comms comms;
    public final Reputation reputation;
    final Set<String> visited = new LinkedHashSet<>();
    final StoryWatch watch = new StoryWatch();
    final Random random;
    /** Play time of the next rumour; 0 until one is planned. */
    double nextRumourAt;
    /** While true, events change nothing and nobody speaks: no game has begun, or one is being set up. */
    boolean muted = true;

    public Story() {
        this(StoryRules.get(), new Random());
    }

    public Story(StoryRules rules, Random random) {
        this.random = random;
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
        nextRumourAt = 0.0;
    }

    /** What a save keeps of the story. */
    public Saved saved() {
        return new Saved(log.newestFirst(), comms.said(), reputation.standings(), reputation.met(), Set.copyOf(visited));
    }

    /** A story as saved: the log newest first, lines said once, standing by faction, factions met, systems visited. */
    public record Saved(java.util.List<CommsMessage> log, Set<String> said, java.util.Map<String, Double> standing,
                        Set<String> met, Set<String> visited) {
        /** A new game's story: nothing said, every faction at its start. */
        public static final Saved NEW_GAME = new Saved(java.util.List.of(), Set.of(), java.util.Map.of(), Set.of(), Set.of());
    }

    /** The wait before the next rumour, at random between the shortest and longest. */
    double rumourWait() {
        double[] minutes = CommsRules.get().rumourMinutes();
        return (minutes[0] + random.nextDouble() * (minutes[1] - minutes[0])) * 60.0;
    }
}
