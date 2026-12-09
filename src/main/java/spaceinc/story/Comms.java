package spaceinc.story;

import spaceinc.config.CommsRules;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Picks what characters say when something happens and shows it one message at a time, each
 * for at least the card time and for as long as its voice line plays.
 */
public final class Comms {
    private final CommsRules rules;
    private final CommsLog log;
    private final Random random;
    /** Once pools and intros already said. */
    private final Set<String> said = new HashSet<>();
    /** Play time each pool is quiet until. */
    private final Map<String, Double> quietUntil = new HashMap<>();
    /** The last line each pool said, so the next is a different one. */
    private final Map<String, String> lastLine = new HashMap<>();
    private final Deque<CommsMessage> waiting = new ArrayDeque<>();
    /** Speakers who have left the comms for good; worked out again each frame, never saved. */
    private final Set<String> silent = new HashSet<>();
    private CommsMessage showing;
    private double shownFor;
    private VoiceOut voice = VoiceOut.SILENT;

    public Comms(CommsRules rules, CommsLog log, Random random) {
        this.rules = rules;
        this.log = log;
        this.random = random;
    }

    public void hearOn(VoiceOut voice) {
        this.voice = voice;
    }

    /**
     * Each speaker with a pool that fits says one line from it. A once-a-game line always joins the
     * queue, however full, so it is never lost; others are dropped when the queue is full.
     */
    public void react(StoryEvent event, String subject, double now) {
        Set<String> spoke = new HashSet<>();
        for (CommsRules.Pool pool : rules.pools(event)) {
            if (spoke.contains(pool.speaker()) || silent.contains(pool.speaker()) || !ready(pool, subject, now)) continue;
            spoke.add(pool.speaker());
            if (pool.cooldown() > 0.0) quietUntil.put(pool.id(), now + pool.cooldown());
            if (say(pick(pool), now, pool.once()) && pool.once()) said.add(pool.id());
        }
    }

    private boolean ready(CommsRules.Pool pool, String subject, double now) {
        if (!pool.fits(subject) || (pool.once() && said.contains(pool.id()))) return false;
        return quietUntil.getOrDefault(pool.id(), Double.NEGATIVE_INFINITY) <= now;
    }

    private CommsRules.Line pick(CommsRules.Pool pool) {
        List<CommsRules.Line> lines = pool.lines();
        CommsRules.Line line = lines.get(random.nextInt(lines.size()));
        if (lines.size() > 1 && line.file().equals(lastLine.get(pool.id()))) {
            line = lines.get((lines.indexOf(line) + 1) % lines.size());
        }
        lastLine.put(pool.id(), line.file());
        return line;
    }

    /**
     * Queues a line, after the speaker's introduction if they have not been heard before; one that
     * must be heard is queued even when the queue is full. An introduction counts as said only once
     * it is queued. @return true if the line was queued
     */
    private boolean say(CommsRules.Line line, double now, boolean mustBeHeard) {
        CommsRules.Speaker speaker = rules.speakers().get(line.speaker());
        if (!mustBeHeard && waiting.size() >= rules.waiting()) return false;
        CommsRules.Line intro = speaker.intro();
        if (intro != null && !said.contains(intro.file())) {
            said.add(intro.file());
            waiting.addLast(CommsMessage.of(intro, now));
        }
        waiting.addLast(CommsMessage.of(line, now));
        return true;
    }

    /** Queues a line that must be heard, such as a step of the induction, even when others are waiting. */
    public void insist(CommsRules.Line line, double now) {
        if (!silent.contains(line.speaker())) waiting.addLast(CommsMessage.of(line, now));
    }

    /** Puts a line on the card at once, cutting off the one showing, such as a card of the prologue. */
    public void sayNow(CommsRules.Line line, double now) {
        showing = CommsMessage.of(line, now);
        shownFor = 0.0;
        log.add(showing);
        voice.say(showing.resource());
    }

    /** A speaker leaves the comms for good: nothing more of theirs is queued. */
    public void silence(String speaker) {
        silent.add(speaker);
    }

    /** Moves the card on: the shown message goes once its time is up and its voice has finished. */
    public void update(double dt, double now) {
        if (showing != null) {
            shownFor += dt;
            if (shownFor < rules.cardSeconds() || voice.speaking()) return;
            showing = null;
        }
        CommsMessage next = waiting.pollFirst();
        if (next == null) return;
        showing = new CommsMessage(next.speaker(), next.text(), next.resource(), now);
        shownFor = 0.0;
        log.add(showing);
        voice.say(showing.resource());
    }

    /** A speaker by key, or null. */
    public CommsRules.Speaker speaker(String key) {
        return rules.speakers().get(key);
    }

    /** The message on the comms card, or null. */
    public CommsMessage showing() {
        return showing;
    }

    /** Seconds the shown message has been up. */
    public double shownFor() {
        return shownFor;
    }

    /** True if a once-a-game line under this key, such as a tip, has been said. */
    boolean hasSaid(String key) {
        return said.contains(key);
    }

    /** Remembers that a once-a-game line under this key has been said, so it is saved and never said again. */
    void markSaid(String key) {
        said.add(key);
    }

    /** Forgets every once-a-game line whose key starts with the prefix, so it can be said again. */
    void forget(String prefix) {
        said.removeIf(key -> key.startsWith(prefix));
    }

    /** Once pools and introductions already said, for saving. */
    public Set<String> said() {
        return Set.copyOf(said);
    }

    /** A fresh start, or a saved one: nothing waiting, nothing quiet, and these already said. */
    public void restore(Set<String> alreadySaid) {
        said.clear();
        said.addAll(alreadySaid);
        quietUntil.clear();
        lastLine.clear();
        waiting.clear();
        showing = null;
    }
}
