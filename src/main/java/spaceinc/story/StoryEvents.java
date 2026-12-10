package spaceinc.story;

import spaceinc.game.GameState;
import spaceinc.structures.Settlements;
import spaceinc.world.GalaxyMap;

import java.util.EnumSet;
import java.util.Set;

/**
 * Where the game tells the story what happened. Reputation moves first, so a line about a
 * change of standing follows the line about what changed it.
 */
public final class StoryEvents {
    /**
     * Events remembered for the whole game, with their subject, so a goal can ask whether one was
     * ever raised (EVER_RAISED) and not only since it began listening.
     */
    static final Set<StoryEvent> LASTING = EnumSet.of(StoryEvent.TRIBUTE_DEMANDED, StoryEvent.RAW_ORE_SOLD);
    /** How a lasting event is kept with the lines said once, so it is saved. */
    static final String RAISED_KEY = "raised:";

    private StoryEvents() {}

    /** True if this event, or "EVENT:SUBJECT", has ever been raised in this game; only for lasting events. */
    static boolean everRaised(GameState s, String eventAndSubject) {
        return s.story.comms.hasSaid(RAISED_KEY + eventAndSubject);
    }

    private static void remember(Story story, StoryEvent event, String subject) {
        if (!LASTING.contains(event)) return;
        story.comms.markSaid(RAISED_KEY + event.name());
        if (subject != null) story.comms.markSaid(RAISED_KEY + event.name() + ":" + subject);
    }

    public static void raise(GameState s, StoryEvent event) {
        raise(s, event, null);
    }

    public static void raise(GameState s, StoryEvent event, String subject) {
        Story story = s.story;
        if (story.muted) return;
        remember(story, event, subject);
        story.tours.heard(event, subject);
        story.missions.heard(s, event, subject);
        s.company.contracts.heard(s, event, subject);
        s.company.campaigns.heard(s, event, subject);
        if (subject != null) story.reputation.meet(subject);
        double now = s.playClock.seconds();
        story.comms.react(event, subject, now);
        for (String band : story.reputation.apply(event, subject)) story.comms.react(StoryEvent.STANDING_CHANGED, band, now);
    }

    /** Moves one faction's standing, as a kill or a sale does, and speaks about any change of band. */
    public static void standing(GameState s, String faction, double by) {
        if (s.story.muted) return;
        String band = s.story.reputation.adjust(faction, by);
        if (band != null) s.story.comms.react(StoryEvent.STANDING_CHANGED, band, s.playClock.seconds());
    }

    /** The ship has arrived in a system: the first time it is a first visit. */
    public static void arrive(GameState s, GalaxyMap.SystemNode node) {
        s.discoveries.arrive(s);
        if (s.story.visited.add(node.id)) raise(s, StoryEvent.FIRST_VISIT, StoryEvent.place(node.isCoreFederation));
        Foreman.arrive(s, node);
    }

    /** A game is being set up: until {@link #begin}, events change nothing and nobody speaks. */
    public static void mute(GameState s) {
        s.story.muted = true;
    }

    /**
     * The game set up by {@link #mute} begins, with LEDGER greeting the player: a new game is
     * offered the induction, and a loaded one carries on with the tour that was under way.
     */
    public static void begin(GameState s, StoryEvent greeting) {
        begin(s, greeting, true);
    }

    /** As {@link #begin(GameState, StoryEvent)}, but with no greeting said when greet is false, as when the prologue says it. */
    public static void begin(GameState s, StoryEvent greeting, boolean greet) {
        Story story = s.story;
        story.muted = false;
        story.watch.settle(s);
        story.idleDrones.settle();
        story.supplies.settle();
        story.rewrite.settle();
        story.tips.settle();
        s.company.settle(s);
        if (greet) raise(s, greeting);
        if (greeting == StoryEvent.NEW_GAME) story.induction.offer(s);
        else {
            story.tours.resume(s);
            story.missions.resume(s);
        }
    }

    /** One frame: what changed is noticed, standing drifts, rumours come round and the comms card moves on. */
    public static void update(GameState s, float dt, boolean paused) {
        Story story = s.story;
        if (story.muted) return;
        FreePlay.quiet(s);
        story.watch.notice(s);
        story.idleDrones.notice(s);
        story.supplies.notice(s);
        story.rewrite.notice(s);
        double now = s.playClock.seconds();
        if (!paused) {
            story.reputation.drift(dt, Settlements.steadyFactions(s));
            rumours(s, now);
            story.tours.update(s, dt);
            story.missions.update(s, dt, story.tours.anyActive());
            story.tips.notice(s);
            s.company.update(s);
        }
        CommsMessage before = story.comms.showing();
        story.comms.update(paused ? 0.0 : dt, now);
        Foreman.burst(s, before, story.comms.showing());
    }

    private static void rumours(GameState s, double now) {
        Story story = s.story;
        if (story.nextRumourAt > 0.0 && now < story.nextRumourAt) return;
        boolean due = story.nextRumourAt > 0.0;
        story.nextRumourAt = now + story.rumourWait();
        if (due && story.reputation.band("SCAVENGERS").atLeast(StandingBand.NEUTRAL)) raise(s, StoryEvent.RUMOUR);
    }
}
