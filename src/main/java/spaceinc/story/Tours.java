package spaceinc.story;

import spaceinc.config.InductionRules;
import spaceinc.game.GameState;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * LEDGER's tours in the order they come: the induction, then combat training, then
 * fabrication. Only one is on offer or under way at a time; a later one is offered once the
 * one before it is over and the game has reached what it teaches.
 */
public final class Tours {
    private final List<Induction> all;

    public Tours(List<InductionRules> rules) {
        this.all = rules.stream().map(Induction::new).toList();
    }

    /** The induction, the first tour. */
    public Induction first() {
        return all.getFirst();
    }

    /** The tour with this id, or null. */
    public Induction get(String id) {
        return all.stream().filter(t -> t.id().equals(id)).findFirst().orElse(null);
    }

    /**
     * The tour the objective panel shows: the one on offer or under way, else the one finished
     * most recently whose homework is still open, else null.
     */
    public Induction shown() {
        Induction homework = null;
        for (Induction tour : all) {
            if (tour.isActive()) return tour;
            if (tour.status() == Induction.Status.HOMEWORK) homework = tour;
        }
        return homework;
    }

    /** True while any tour is on offer or under way. */
    boolean anyActive() {
        return all.stream().anyMatch(Induction::isActive);
    }

    void heard(StoryEvent event) {
        heard(event, null);
    }

    void heard(StoryEvent event, String subject) {
        all.forEach(t -> t.heard(event, subject));
    }

    /** A loaded game picks up the tour that was under way, if any. */
    void resume(GameState s) {
        all.forEach(t -> t.resume(s));
    }

    /** One frame: tours move on, and the next one is offered when it is due and nothing else is showing. */
    void update(GameState s, double dt) {
        all.forEach(t -> t.update(s, dt));
        if (anyActive()) return;
        for (Induction tour : all) {
            if (tour.isDue(s, this::isOver)) {
                tour.offer(s);
                return;
            }
        }
    }

    /**
     * Starts a tour at its first step, for play testing: any other tour on offer or under way is
     * put away as skipped, without a word. False if there is no tour with this id.
     */
    public boolean start(GameState s, String id) {
        Induction tour = get(id);
        if (tour == null) return false;
        all.stream().filter(t -> t != tour && t.isActive())
            .forEach(t -> t.restore(new Induction.Saved(Induction.Status.SKIPPED, 0, false)));
        tour.take(s);
        return true;
    }

    private boolean isOver(String id) {
        Induction tour = get(id);
        return tour != null && tour.isOver();
    }

    /** What a save keeps of each tour, by id. */
    public Map<String, Induction.Saved> saved() {
        Map<String, Induction.Saved> saved = new LinkedHashMap<>();
        all.forEach(t -> saved.put(t.id(), t.saved()));
        return saved;
    }

    /** Puts back saved tours; a tour the save does not have was never offered. */
    public void restore(Map<String, Induction.Saved> saved) {
        all.forEach(t -> t.restore(saved.getOrDefault(t.id(), Induction.Saved.NONE)));
    }
}
