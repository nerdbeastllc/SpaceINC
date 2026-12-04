package spaceinc.config;

import spaceinc.story.GoalKind;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reads a tour from config/tours/*.yaml and rejects mistakes at startup, including a missing recording. */
final class InductionConfigLoader {
    private InductionConfigLoader() {}

    static InductionRules load(String resource) {
        return read(YamlSection.fromResource(resource).block("tour"));
    }

    static InductionRules read(YamlSection def) {
        String speaker = def.text("speaker");
        if (!CommsRules.get().speakers().containsKey(speaker)) throw def.error("speaker", "is " + speaker + ", which is not a speaker");
        int reserve = def.has("reserveUnits") ? def.wholeNumber("reserveUnits", 0) : 0;
        double nudge = def.positiveNumber("nudgeSeconds");
        return new InductionRules(def.text("id"), panel(def.block("panel")), def.has("offerWhen") ? offer(def.block("offerWhen")) : null,
            nudge, def.optionalNumber("pauseSeconds", 0.0), reserve, homework(def.block("homework")),
            lines(def.block("lines"), speaker, reserve), steps(def, speaker, nudge));
    }

    private static InductionRules.Panel panel(YamlSection def) {
        return new InductionRules.Panel(def.text("name"), def.text("title"), def.text("pitch"), def.text("take"));
    }

    private static InductionRules.Offer offer(YamlSection def) {
        List<List<InductionRules.Goal>> anyOf = new ArrayList<>();
        for (YamlSection choice : def.blocks("anyOf")) {
            List<InductionRules.Goal> allOf = new ArrayList<>();
            for (YamlSection goal : choice.blocks("allOf")) allOf.add(goal(goal));
            if (allOf.isEmpty()) throw choice.error("allOf", "must list at least one goal");
            anyOf.add(List.copyOf(allOf));
        }
        if (anyOf.isEmpty()) throw def.error("anyOf", "must list at least one choice");
        return new InductionRules.Offer(def.text("after"), List.copyOf(anyOf));
    }

    private static InductionRules.Homework homework(YamlSection def) {
        return new InductionRules.Homework(def.text("objective"), goal(def));
    }

    private static InductionRules.Lines lines(YamlSection def, String speaker, int reserve) {
        List<CommsRules.Line> already = new ArrayList<>();
        for (YamlSection line : def.blocks("already")) already.add(CommsConfigLoader.line(speaker, line));
        if (already.isEmpty()) throw def.error("already", "must list at least one line");
        CommsRules.Line airReserve = reserve > 0 ? line(def, "airReserve", speaker) : null;
        return new InductionRules.Lines(line(def, "offer", speaker), line(def, "skip", speaker), line(def, "resume", speaker),
            airReserve, line(def, "graduate", speaker), List.copyOf(already));
    }

    private static List<InductionRules.Step> steps(YamlSection def, String speaker, double nudge) {
        List<InductionRules.Step> steps = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (YamlSection step : def.blocks("steps")) {
            InductionRules.Step read = step(step, speaker, nudge);
            if (!ids.add(read.id())) throw step.error("id", "is " + read.id() + ", which is already a step");
            steps.add(read);
        }
        if (steps.isEmpty()) throw def.error("steps", "must list at least one step");
        return List.copyOf(steps);
    }

    private static InductionRules.Step step(YamlSection def, String speaker, double nudge) {
        double wait = def.has("nudgeSeconds") ? def.positiveNumber("nudgeSeconds") : nudge;
        InductionRules.Goal onlyIf = def.has("onlyIf") ? goal(def.block("onlyIf")) : null;
        InductionRules.StepLines lines = new InductionRules.StepLines(line(def, "start", speaker),
            line(def, "nudge", speaker), line(def, "done", speaker));
        return new InductionRules.Step(def.text("id"), goal(def), def.text("objective"), wait, onlyIf, lines);
    }

    private static InductionRules.Goal goal(YamlSection def) {
        GoalKind kind = kind(def);
        String target = def.has("target") ? def.text("target") : null;
        String problem = kind.problemWith(target);
        if (problem != null) throw def.error("target", problem);
        return new InductionRules.Goal(kind, target, def.optionalNumber("amount", 1.0));
    }

    private static GoalKind kind(YamlSection def) {
        String name = def.text("goal");
        try {
            return GoalKind.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw def.error("goal", "has " + name + ", which is not one of " + java.util.Arrays.toString(GoalKind.values()));
        }
    }

    private static CommsRules.Line line(YamlSection def, String key, String speaker) {
        return CommsConfigLoader.line(speaker, def.block(key));
    }
}
