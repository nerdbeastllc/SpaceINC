package spaceinc.story;

import spaceinc.config.CommsRules;
import spaceinc.config.InductionRules;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.ship.ShipTanks;

import java.util.List;
import java.util.function.Predicate;

/**
 * One of LEDGER's guided tours, such as the induction: it moves on a step at a time, as soon as
 * the player has done what the step asks. The induction is offered at the start of a new game,
 * and each later tour once the one before it is over and the game has reached the point it
 * teaches. A tour can be taken, skipped at any point, or replayed later.
 */
public final class Induction {
    /** Where the tour is. */
    public enum Status {
        /** Never offered: an old save, or a game set up in a test. */
        NONE,
        /** Waiting for the player to take it or skip it. */
        OFFERED,
        RUNNING,
        /** The tour is over, and its last objective stays on the panel until it is done. */
        HOMEWORK,
        DONE,
        SKIPPED
    }

    private final InductionRules rules;
    private Status status = Status.NONE;
    private int step;
    private StepStart start;
    private double stepTime;
    private boolean nudged;
    /** Seconds until the next step begins, after one is done. */
    private double pauseLeft;
    private boolean reserveUsed;
    private int alreadySaid;
    /** The game as it was when the tour before this one was over, while this one waits to be offered. */
    private StepStart waiting;

    public Induction(InductionRules rules) {
        this.rules = rules;
    }

    public Status status() {
        return status;
    }

    /** The step the tour is on, or null when it is not running. */
    public InductionRules.Step current() {
        return status == Status.RUNNING ? rules.steps().get(step) : null;
    }

    /** The step's number, from 1. */
    public int stepNumber() {
        return step + 1;
    }

    public int stepCount() {
        return rules.steps().size();
    }

    public String id() {
        return rules.id();
    }

    public InductionRules.Panel panel() {
        return rules.panel();
    }

    public String homework() {
        return rules.homework().objective();
    }

    /** True once the tour has been taken to the end or skipped. */
    public boolean isOver() {
        return status == Status.HOMEWORK || status == Status.DONE || status == Status.SKIPPED;
    }

    /** True while the tour is on offer or under way. */
    public boolean isActive() {
        return status == Status.OFFERED || status == Status.RUNNING;
    }

    /**
     * True if the tour should be offered now: it has not been, the tour it follows is over, and
     * every goal of one of its choices is met.
     */
    boolean isDue(GameState s, Predicate<String> over) {
        InductionRules.Offer offer = rules.offer();
        if (status != Status.NONE || offer == null || !over.test(offer.after())) return false;
        if (waiting == null) waiting = StepStart.now(s);
        return offer.anyOf().stream().anyMatch(choice -> choice.stream().allMatch(g -> g.kind().met(s, g, waiting)));
    }

    /** LEDGER offers the tour. */
    void offer(GameState s) {
        status = Status.OFFERED;
        say(s, rules.lines().offer());
    }

    /** The player takes the tour, or replays it: it starts again from the first step. */
    public void take(GameState s) {
        status = Status.RUNNING;
        begin(s, 0);
    }

    /** The player skips the tour, or the rest of it. */
    public void skip(GameState s) {
        if (status != Status.OFFERED && status != Status.RUNNING) return;
        status = Status.SKIPPED;
        say(s, rules.lines().skip());
    }

    /** The homework objective is put away, done or not. */
    public void dismiss() {
        if (status == Status.HOMEWORK) status = Status.DONE;
    }

    /** A loaded game picks the tour up again at the step it was on. */
    void resume(GameState s) {
        if (status != Status.RUNNING) return;
        say(s, rules.lines().resume());
        begin(s, step);
    }

    /** An event was raised: steps waiting for one may be done, and so may the homework. */
    void heard(StoryEvent event, String subject) {
        if (start != null) start.hear(event, subject);
        if (waiting != null) waiting.hear(event, subject);
    }

    /** One frame of play time: the step is checked, nudged or moved on. */
    void update(GameState s, double dt) {
        if (status == Status.HOMEWORK) checkHomework(s);
        if (status != Status.RUNNING) return;
        if (start == null) {
            begin(s, step);
            return;
        }
        releaseReserveIfShort(s);
        if (pauseLeft > 0.0) {
            pauseLeft -= dt;
            if (pauseLeft <= 0.0) begin(s, step);
            return;
        }
        stepTime += dt;
        InductionRules.Step current = rules.steps().get(step);
        if (current.goal().kind().met(s, current.goal(), start)) finish(s, current);
        else if (!nudged && stepTime >= current.nudgeSeconds()) nudge(s, current);
    }

    /** The homework is done once its goal is met; it is put away without a word. */
    private void checkHomework(GameState s) {
        InductionRules.Goal goal = rules.homework().goal();
        if (start == null) start = StepStart.of(s, goal);
        if (goal.kind().met(s, goal, start)) status = Status.DONE;
    }

    private void nudge(GameState s, InductionRules.Step current) {
        nudged = true;
        say(s, current.nudge());
    }

    /**
     * Starts a step; one whose goal is met already is passed with a word, and one the player is
     * not ready for ends the tour.
     */
    private void begin(GameState s, int index) {
        step = index;
        InductionRules.Step next = rules.steps().get(index);
        start = StepStart.of(s, next.goal());
        stepTime = 0.0;
        nudged = false;
        pauseLeft = 0.0;
        boolean met = next.goal().kind().met(s, next.goal(), start);
        if (!met && notReady(s, next)) {
            graduate(s);
            return;
        }
        if (!met) {
            say(s, next.start());
            return;
        }
        List<CommsRules.Line> already = rules.lines().already();
        say(s, already.get(alreadySaid++ % already.size()));
        moveOn(s);
    }

    private void finish(GameState s, InductionRules.Step current) {
        say(s, current.done());
        moveOn(s);
    }

    private boolean notReady(GameState s, InductionRules.Step next) {
        InductionRules.Goal onlyIf = next.onlyIf();
        return onlyIf != null && !onlyIf.kind().met(s, onlyIf, StepStart.of(s, onlyIf));
    }

    private void moveOn(GameState s) {
        if (step + 1 >= rules.steps().size()) {
            graduate(s);
            return;
        }
        step++;
        pauseLeft = Math.max(rules.pauseSeconds(), 1e-6);
    }

    private void graduate(GameState s) {
        status = Status.HOMEWORK;
        start = StepStart.of(s, rules.homework().goal());
        say(s, rules.lines().graduate());
    }

    /** Once a game, if the air runs low during the tour, LEDGER puts some oxygen in the hold. */
    private void releaseReserveIfShort(GameState s) {
        if (reserveUsed || rules.reserveUnits() <= 0) return;
        ItemCatalog catalog = ItemCatalog.get();
        if (ShipTanks.spareUnits(ShipTanks.Tank.OXYGEN, s.ship.inventory) >= catalog.survival.lowOxygenUnits()) return;
        String oxygen = catalog.survival.fuelItem(ShipTanks.Tank.OXYGEN);
        if (!s.ship.inventory.addOrStack(catalog.items.get(oxygen), rules.reserveUnits())) return;
        reserveUsed = true;
        say(s, rules.lines().airReserve());
    }

    private static void say(GameState s, CommsRules.Line line) {
        s.story.comms.insist(line, s.playClock.seconds());
    }

    /** What a save keeps of the tour. */
    public Saved saved() {
        return new Saved(status, step, reserveUsed);
    }

    /** Puts back a saved tour; a running one carries on when the game begins. */
    public void restore(Saved saved) {
        status = saved.status();
        step = Math.max(0, Math.min(saved.step(), rules.steps().size() - 1));
        reserveUsed = saved.reserveUsed();
        start = null;
        waiting = null;
        pauseLeft = 0.0;
        alreadySaid = 0;
    }

    /** The tour as saved. */
    public record Saved(Status status, int step, boolean reserveUsed) {
        public static final Saved NONE = new Saved(Status.NONE, 0, false);
    }
}
