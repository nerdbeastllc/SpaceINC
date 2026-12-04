package spaceinc.config;

import spaceinc.story.GoalKind;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * One of LEDGER's guided tours, as config/tours/*.yaml set it out: the induction, combat
 * training and fabrication, each taught one step at a time.
 *
 * @param id            the tour's key in a save, and what another tour's offer can wait for
 * @param panel         what the objective panel calls the tour
 * @param offer         when the tour is offered, or null for the induction, offered at a new game
 * @param nudgeSeconds  how long a step waits before LEDGER nudges the player, once, unless the step says otherwise
 * @param pauseSeconds  the pause between one step being done and the next beginning
 * @param reserveUnits  oxygen LEDGER releases, once a game, if the air runs low during the tour; 0 for none
 * @param homework      the objective left on the panel when the tour is over
 */
public record InductionRules(String id, Panel panel, Offer offer, double nudgeSeconds, double pauseSeconds,
                             int reserveUnits, Homework homework, Lines lines, List<Step> steps) {
    /** The tours, in the order they are offered. */
    public static final List<String> FILES = List.of("/config/tours/induction.yaml", "/config/tours/combat_training.yaml",
        "/config/tours/fabrication.yaml", "/config/tours/two_miners.yaml");
    private static final List<InductionRules> TOURS = FILES.stream().map(InductionConfigLoader::load).toList();

    /** The induction, the first tour. */
    public static InductionRules get() {
        return TOURS.getFirst();
    }

    /** Every tour, in the order they are offered. */
    public static List<InductionRules> tours() {
        return TOURS;
    }

    /**
     * What the objective panel calls the tour.
     *
     * @param name      the title while it runs and once it is complete, such as INDUCTION
     * @param title     the title while it is on offer
     * @param pitch     what the offer says the tour covers
     * @param takeLabel the button that starts it
     */
    public record Panel(String name, String title, String pitch, String takeLabel) {}

    /**
     * When a tour is offered: once the tour it follows is over, and then as soon as every goal
     * of any one of the choices is met.
     */
    public record Offer(String after, List<List<Goal>> anyOf) {}

    /** The objective left once the tour is over, and the goal that completes it. */
    public record Homework(String objective, Goal goal) {}

    /** The lines that are not part of any one step; airReserve is null in a tour with no reserve. */
    public record Lines(CommsRules.Line offer, CommsRules.Line skip, CommsRules.Line resume, CommsRules.Line airReserve,
                        CommsRules.Line graduate, List<CommsRules.Line> already) {}

    /**
     * One step of the tour.
     *
     * @param objective what the panel tells the player to do, with the keys and buttons
     * @param nudgeSeconds how long this step waits before LEDGER nudges the player
     * @param onlyIf    if not null, and neither it nor the step's goal is met when the step
     *                  begins, the tour ends there and the rest is left to the homework
     * @param lines     what LEDGER says when the step begins, as a nudge, and when it is done
     */
    public record Step(String id, Goal goal, String objective, double nudgeSeconds, Goal onlyIf, StepLines lines) {
        public CommsRules.Line start() {
            return lines.start();
        }

        public CommsRules.Line nudge() {
            return lines.nudge();
        }

        public CommsRules.Line done() {
            return lines.done();
        }
    }

    /** Said when a step begins, once if the player has not done it after a while, and when it is done. */
    public record StepLines(CommsRules.Line start, CommsRules.Line nudge, CommsRules.Line done) {}

    /**
     * What the player has to do for a step to be done.
     *
     * @param target what the goal is about, such as a window or an item, or null
     * @param amount how much, such as a distance or a number of units
     */
    public record Goal(GoalKind kind, String target, double amount) {}

    /** Every line the tour can say, for checking that each recording is used. */
    public List<CommsRules.Line> allLines() {
        List<CommsRules.Line> all = new ArrayList<>(List.of(lines.offer(), lines.skip(), lines.resume(), lines.graduate()));
        if (lines.airReserve() != null) all.add(lines.airReserve());
        all.addAll(lines.already());
        for (Step step : steps) all.addAll(List.of(step.start(), step.nudge(), step.done()));
        return all.stream().filter(Objects::nonNull).toList();
    }
}
