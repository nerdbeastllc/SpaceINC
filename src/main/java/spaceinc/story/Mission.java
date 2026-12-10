package spaceinc.story;

import spaceinc.company.StageRun;
import spaceinc.config.CommsRules;
import spaceinc.config.MissionRules;
import spaceinc.directive.Epilogue;
import spaceinc.game.GameState;

import java.util.function.Predicate;

/**
 * One story mission in a game: offered when the story reaches it, then taken now or later, then
 * run a step at a time. A step is a goal, a campaign stage or a choice. Dropping it puts it back
 * with the missions waiting, to be taken again from the start.
 */
public final class Mission {
    /** Where the mission is. */
    public enum Status {
        /** Not offered yet. */
        NONE,
        /** On the objective panel, waiting for TAKE IT or NOT NOW. */
        OFFERED,
        /** Put off, or dropped: waiting in the comms log to be taken. */
        WAITING,
        RUNNING,
        DONE
    }

    /**
     * What a save keeps: the status, the step, a stage's progress and next raid, and the play time it
     * began waiting to be offered (negative for not yet).
     */
    public record Saved(Status status, int step, int progress, double nextRaidAt, double waitingSince) {
        public static final Saved NONE = new Saved(Status.NONE, 0, 0, -1.0, -1.0);

        public Saved(Status status, int step, int progress, double nextRaidAt) {
            this(status, step, progress, nextRaidAt, -1.0);
        }
    }

    private final MissionRules.Mission rules;
    private final MissionChoices choices;
    private Status status = Status.NONE;
    private int step;
    private StepStart start;
    private double stepTime;
    private boolean nudged;
    private StageRun run;
    /** The option of a choice clicked once, waiting for the second click; null for none. */
    private String armed;
    /**
     * The game when the mission it comes after was done, while this one waits to be offered: its
     * MINUTES_PASSED and EVENT goals count from here. It starts when that mission is done, whether
     * or not this one is being looked at, and its time is saved.
     */
    private StepStart waiting;
    /** A stage's progress and next raid from a save, used when its step begins again. */
    private Saved restored = Saved.NONE;

    Mission(MissionRules.Mission rules, MissionChoices choices) {
        this.rules = rules;
        this.choices = choices;
    }

    public String id() {
        return rules.id();
    }

    public MissionRules.Mission rules() {
        return rules;
    }

    public Status status() {
        return status;
    }

    /** The step under way, or null when the mission is not running. */
    public MissionRules.Step current() {
        return status == Status.RUNNING ? rules.steps().get(step) : null;
    }

    /** The step's number, from 1. */
    public int stepNumber() {
        return step + 1;
    }

    /** The option of the choice under way that has been clicked once, or null. */
    public String armed() {
        return armed;
    }

    /** What the objective panel says to do now. */
    public String objective() {
        MissionRules.Step now = current();
        if (now == null) return rules.brief();
        return run == null || !now.objective().isEmpty() && !run.isDelivery() ? now.objective() : run.objective();
    }

    /** True if the step under way is a delivery the ship can hand in now. */
    public boolean canDeliver(GameState s) {
        return run != null && run.canDeliver(s);
    }

    /** True if it should be offered now: never offered, the mission it follows done, and one choice of goals met. */
    boolean isDue(GameState s, Predicate<String> done) {
        if (status != Status.NONE || rules.after() != null && !done.test(rules.after())) return false;
        if (waiting == null) waiting = StepStart.now(s);
        return rules.offerWhen().stream().anyMatch(choice -> choice.stream().allMatch(g -> g.kind().met(s, g, waiting)));
    }

    void offer(GameState s) {
        status = Status.OFFERED;
        say(s, rules.lines().offer());
        StoryEvents.raise(s, StoryEvent.MISSION_OFFERED, id());
    }

    /** TAKE IT on the panel, or in the comms log: it starts from its first step. */
    void take(GameState s) {
        if (status != Status.OFFERED && status != Status.WAITING) return;
        status = Status.RUNNING;
        restored = Saved.NONE;
        say(s, rules.lines().take());
        StoryEvents.raise(s, StoryEvent.MISSION_TAKEN, id());
        begin(s, 0);
    }

    /** Done, quietly: no lines and no reward. */
    void settle() {
        status = Status.DONE;
        start = null;
        run = null;
    }

    /** NOT NOW on the panel: it waits in the comms log. */
    void putOff() {
        if (status == Status.OFFERED) status = Status.WAITING;
    }

    /** DROP on the panel: it waits in the comms log, to be taken again from the start. */
    void drop(GameState s) {
        if (status != Status.RUNNING) return;
        status = Status.WAITING;
        run = null;
        start = null;
        armed = null;
        say(s, rules.lines().drop());
    }

    /** A loaded game picks the mission up at the step it was on. */
    void resume(GameState s) {
        if (status != Status.RUNNING) return;
        say(s, rules.lines().resume());
        begin(s, step);
    }

    /** An event was raised: goals waiting for one may be met, and a stage may count it. */
    void heard(GameState s, StoryEvent event, String subject) {
        if (startsWaiting(event, subject)) waiting = StepStart.now(s);
        if (waiting != null) waiting.hear(event, subject);
        if (start != null) start.hear(event, subject);
        if (run != null && run.heard(s, event, subject)) s.setStatus("MISSION: " + objective());
    }

    /** True when the mission this one comes after is done, and this one is not yet waiting. */
    private boolean startsWaiting(StoryEvent event, String subject) {
        return status == Status.NONE && waiting == null && event == StoryEvent.MISSION_DONE
            && subject != null && subject.equals(rules.after());
    }

    /** One frame of play time: the step is checked, nudged or moved on. */
    void update(GameState s, double dt) {
        if (status != Status.RUNNING) return;
        if (start == null) begin(s, step);
        MissionRules.Step now = current();
        stepTime += dt;
        if (run != null) run.update(s);
        if (stepDone(s, now)) finish(s, now);
        else if (!nudged && stepTime >= now.nudgeSeconds()) {
            nudged = true;
            say(s, now.lines().nudge());
        }
    }

    private boolean stepDone(GameState s, MissionRules.Step now) {
        return switch (now.kind()) {
            case GOAL -> now.goal().kind().met(s, now.goal(), start);
            case STAGE -> run.isDone();
            case CHOICE -> false;
        };
    }

    /** DELIVER on the panel. @return what the status line says */
    String deliver(GameState s) {
        if (run == null) return "NOTHING TO DELIVER";
        String said = run.deliver(s);
        if (run.isDone()) finish(s, current());
        return said;
    }

    /**
     * An option of the choice under way: the first click arms it, the second chooses it.
     *
     * @return what the status line says
     */
    String press(GameState s, String optionId) {
        MissionRules.Step now = current();
        MissionRules.Option option = now == null || now.choice() == null ? null : now.choice().option(optionId);
        if (option == null) return "THERE IS NOTHING TO CHOOSE";
        if (!optionId.equals(armed)) {
            armed = optionId;
            return option.label() + ": SURE? CLICK AGAIN TO CONFIRM";
        }
        String said = MissionOutcome.choose(s, option);
        choices.made(id(), now.id(), optionId);
        say(s, option.said());
        StoryEvents.raise(s, StoryEvent.MISSION_CHOICE, id() + "." + optionId);
        finish(s, now);
        return said;
    }

    private void begin(GameState s, int index) {
        step = index;
        MissionRules.Step next = rules.steps().get(index);
        start = next.goal() != null ? StepStart.of(s, next.goal()) : StepStart.now(s);
        stepTime = 0.0;
        nudged = false;
        armed = null;
        run = next.stage() == null ? null : new StageRun(next.stage(), restored.progress(), restored.nextRaidAt());
        restored = Saved.NONE;
        say(s, next.lines().start());
    }

    private void finish(GameState s, MissionRules.Step done) {
        if (run != null) s.credits += run.pay();
        say(s, done.lines().done());
        int next = nextStep(step + 1);
        if (next < rules.steps().size()) {
            begin(s, next);
            return;
        }
        status = Status.DONE;
        run = null;
        start = null;
        s.setStatus(MissionOutcome.reward(s, rules));
        say(s, rules.lines().done());
        StoryEvents.raise(s, StoryEvent.MISSION_DONE, id());
        Epilogue.missionDone(s, id());
    }

    /** The first step from this one that runs: one with no "onlyIf", or whose option was chosen. */
    private int nextStep(int from) {
        int i = from;
        while (i < rules.steps().size() && !runs(rules.steps().get(i))) i++;
        return i;
    }

    private boolean runs(MissionRules.Step step) {
        return step.onlyIf() == null || step.onlyIfOption().equals(choices.of(id(), step.onlyIfStep()));
    }

    private static void say(GameState s, CommsRules.Line line) {
        if (line != null) s.story.comms.insist(line, s.playClock.seconds());
    }

    public Saved saved() {
        double since = status == Status.NONE && waiting != null ? waiting.at() : -1.0;
        if (run != null) return new Saved(status, step, run.progress(), run.nextRaidAt(), since);
        return new Saved(status, step, restored.progress(), restored.nextRaidAt(), since);
    }

    /** Puts back a saved mission; a running one carries on at its step when the game begins. */
    void restore(Saved saved) {
        status = saved.status();
        step = Math.max(0, Math.min(saved.step(), rules.steps().size() - 1));
        restored = status == Status.RUNNING ? saved : Saved.NONE;
        start = null;
        run = null;
        armed = null;
        waiting = status == Status.NONE && saved.waitingSince() >= 0.0 ? StepStart.since(saved.waitingSince()) : null;
    }
}
