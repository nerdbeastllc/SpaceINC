package spaceinc.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The story missions, as config/missions.yaml sets them out: hand-written chains of steps, offered
 * by the story when the game reaches them, told by whoever the lines name.
 */
public record MissionRules(List<Mission> missions) {
    public static final String FILE = "/config/missions.yaml";
    private static final MissionRules RULES = MissionConfigLoader.load(FILE);

    public static MissionRules get() {
        return RULES;
    }

    /** The mission with this id, or null. */
    public Mission mission(String id) {
        return missions.stream().filter(m -> m.id().equals(id)).findFirst().orElse(null);
    }

    /**
     * A story mission.
     *
     * @param poster  the speaker who offers it, and says any line that names no speaker
     * @param brief   what the objective panel says while it is on offer
     * @param after   a mission that must be done before this one is considered, or null
     * @param offerWhen when it is offered: as soon as every goal of any one choice is met
     */
    public record Mission(String id, String name, String poster, String brief, String after,
                          List<List<InductionRules.Goal>> offerWhen, Lines lines, Reward reward, List<Step> steps) {
        /** Every line it can say, for checking that each recording is used. */
        public List<CommsRules.Line> allLines() {
            List<CommsRules.Line> all = new ArrayList<>(lines.all());
            for (Step step : steps) all.addAll(step.allLines());
            return all.stream().filter(Objects::nonNull).toList();
        }
    }

    /** Said when it is offered, taken, dropped, picked up after a load, and done; all but offer and done may be null. */
    public record Lines(CommsRules.Line offer, CommsRules.Line take, CommsRules.Line drop, CommsRules.Line resume,
                        CommsRules.Line done) {
        List<CommsRules.Line> all() {
            return java.util.Arrays.asList(offer, take, drop, resume, done);
        }
    }

    /** What finishing it gives: credits, standing, an Archive entry and a blueprint; archive and blueprint may be null. */
    /** What a mission pays when done; rank is a company rank given outright, or 0 for none. */
    public record Reward(int credits, Map<String, Double> standing, String archive, String blueprint, int rank) {}

    /** What a step asks: a goal from the tour library, a campaign stage, or a choice. */
    public enum StepKind { GOAL, STAGE, CHOICE }

    /**
     * One step: exactly one of goal, stage and choice is set.
     *
     * @param objective what the panel says to do; for a stage, its own text is used if this is empty
     * @param lines     said when the step begins, once as a nudge, and when it is done; any may be null
     * @param onlyIf    "step.OPTION": the step is run only if that option was chosen at an earlier step
     *                  of the mission, else skipped; null to always run it
     */
    public record Step(String id, String objective, InductionRules.Goal goal, CampaignRules.Stage stage, Choice choice,
                       double nudgeSeconds, InductionRules.StepLines lines, String onlyIf) {
        /** The step whose choice decides whether this one runs, or null. */
        public String onlyIfStep() {
            return onlyIf == null ? null : onlyIf.split("\\.", 2)[0];
        }

        /** The option that must have been chosen for this one to run, or null. */
        public String onlyIfOption() {
            return onlyIf == null ? null : onlyIf.split("\\.", 2)[1];
        }

        public StepKind kind() {
            if (goal != null) return StepKind.GOAL;
            return stage != null ? StepKind.STAGE : StepKind.CHOICE;
        }

        List<CommsRules.Line> allLines() {
            List<CommsRules.Line> all = new ArrayList<>(java.util.Arrays.asList(lines.start(), lines.nudge(), lines.done()));
            if (choice != null) choice.options().forEach(o -> all.add(o.said()));
            return all;
        }
    }

    /** Two or more ways to go on, one button each. */
    public record Choice(List<Option> options) {
        public Option option(String id) {
            return options.stream().filter(o -> o.id().equals(id)).findFirst().orElse(null);
        }
    }

    /**
     * One button of a choice.
     *
     * @param text    what it does, shown under the buttons
     * @param credits credits paid (positive) or charged (negative) when it is chosen
     * @param outcome standing moved, and raids withdrawn for good, as a campaign's ending does
     * @param said    said when it is chosen, or null
     */
    public record Option(String id, String label, String text, int credits, CampaignRules.Outcome outcome,
                         CommsRules.Line said, String blueprint) {}
}
