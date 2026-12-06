package spaceinc.config;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reads config/missions.yaml and rejects mistakes at startup, including a missing recording. */
final class MissionConfigLoader {
    private MissionConfigLoader() {}

    static MissionRules load(String resource) {
        return read(YamlSection.fromResource(resource).block("missions"));
    }

    static MissionRules read(YamlSection def) {
        List<MissionRules.Mission> missions = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (YamlSection m : def.has("list") ? def.blocks("list") : List.<YamlSection>of()) {
            MissionRules.Mission read = mission(m);
            if (!ids.add(read.id())) throw m.error("id", "is " + read.id() + ", which is already a mission");
            missions.add(read);
        }
        for (int i = 0; i < missions.size(); i++) checkNames(def.blocks("list").get(i), missions.get(i), ids);
        return new MissionRules(List.copyOf(missions));
    }

    /** Every mission named by "after" or MISSION_DONE is one of those read. */
    private static void checkNames(YamlSection def, MissionRules.Mission m, Set<String> ids) {
        if (m.after() != null && !ids.contains(m.after())) throw def.error("after", "is " + m.after() + ", which is not a mission");
        m.offerWhen().stream().flatMap(List::stream)
            .filter(g -> g.kind() == spaceinc.story.GoalKind.MISSION_DONE && !ids.contains(g.target()))
            .findFirst().ifPresent(g -> {
                throw def.error("offerWhen", "waits for " + g.target() + ", which is not a mission");
            });
    }

    private static MissionRules.Mission mission(YamlSection def) {
        String poster = speaker(def, "poster", def.text("poster"));
        String after = def.has("after") ? def.text("after") : null;
        return new MissionRules.Mission(def.text("id"), def.text("name"), poster, def.text("brief"), after,
            offerWhen(def), lines(def.block("lines"), poster), reward(def), steps(def, poster));
    }

    private static List<List<InductionRules.Goal>> offerWhen(YamlSection def) {
        if (!def.has("offerWhen")) return List.of(List.of());
        List<List<InductionRules.Goal>> anyOf = new ArrayList<>();
        for (YamlSection choice : def.block("offerWhen").blocks("anyOf")) {
            List<InductionRules.Goal> allOf = new ArrayList<>();
            for (YamlSection goal : choice.blocks("allOf")) allOf.add(InductionConfigLoader.goal(goal));
            anyOf.add(List.copyOf(allOf));
        }
        if (anyOf.isEmpty()) throw def.error("offerWhen", "must list at least one choice under anyOf");
        return List.copyOf(anyOf);
    }

    private static MissionRules.Lines lines(YamlSection def, String poster) {
        return new MissionRules.Lines(line(def, "offer", poster), optionalLine(def, "take", poster),
            optionalLine(def, "drop", poster), optionalLine(def, "resume", poster), line(def, "done", poster));
    }

    private static MissionRules.Reward reward(YamlSection def) {
        if (!def.has("reward")) return new MissionRules.Reward(0, java.util.Map.of(), null, null, 0);
        YamlSection r = def.block("reward");
        String archive = r.has("archive") ? archiveEntry(r) : null;
        String blueprint = r.has("blueprint") ? item(r, "blueprint") : null;
        return new MissionRules.Reward((int) r.optionalNumber("credits", 0), CampaignConfigLoader.standing(r), archive, blueprint,
            (int) r.optionalNumber("rank", 0));
    }

    private static String archiveEntry(YamlSection r) {
        String id = r.text("archive");
        if (DiscoveryRules.get().archive().chainOf(id) == null) throw r.error("archive", "is " + id + ", which is not an Archive entry");
        return id;
    }

    private static String item(YamlSection def, String key) {
        String id = def.text(key);
        if (!ItemCatalog.get().items.containsKey(id)) throw def.error(key, "is " + id + ", which is not an item");
        return id;
    }

    private static List<MissionRules.Step> steps(YamlSection def, String poster) {
        List<MissionRules.Step> steps = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (YamlSection step : def.blocks("steps")) {
            MissionRules.Step read = step(step, poster);
            if (!ids.add(read.id())) throw step.error("id", "is " + read.id() + ", which is already a step");
            checkOnlyIf(step, read, steps);
            steps.add(read);
        }
        if (steps.isEmpty()) throw def.error("steps", "must list at least one step");
        return List.copyOf(steps);
    }

    /** A step run only after a choice names an earlier choice step of the mission, and one of its options. */
    private static void checkOnlyIf(YamlSection def, MissionRules.Step step, List<MissionRules.Step> earlier) {
        if (step.onlyIf() == null) return;
        if (!step.onlyIf().matches("[^.]+\\.[^.]+")) throw def.error("onlyIf", "must be step.OPTION, such as terms.WAR");
        MissionRules.Choice choice = earlierChoice(def, step.onlyIfStep(), earlier);
        if (choice.option(step.onlyIfOption()) == null) {
            throw def.error("onlyIf", "names " + step.onlyIfOption() + ", which is not an option of " + step.onlyIfStep());
        }
    }

    private static MissionRules.Choice earlierChoice(YamlSection def, String stepId, List<MissionRules.Step> earlier) {
        return earlier.stream().filter(e -> e.id().equals(stepId) && e.choice() != null).map(MissionRules.Step::choice)
            .findFirst().orElseThrow(() -> def.error("onlyIf", "names " + stepId + ", which is not an earlier choice"));
    }

    private static MissionRules.Step step(YamlSection def, String poster) {
        InductionRules.StepLines lines = new InductionRules.StepLines(optionalLine(def, "start", poster),
            optionalLine(def, "nudge", poster), optionalLine(def, "done", poster));
        double nudge = def.optionalNumber("nudgeSeconds", 300.0);
        String onlyIf = optionalText(def, "onlyIf", null);
        checkOneKind(def);
        if (def.has("stage")) {
            CampaignRules.Stage stage = CampaignConfigLoader.stage(def.block("stage"));
            return new MissionRules.Step(def.text("id"), optionalText(def, "objective", ""), null, stage, null, nudge, lines, onlyIf);
        }
        if (def.has("choice")) {
            return new MissionRules.Step(def.text("id"), def.text("objective"), null, null, choice(def, poster), nudge, lines, onlyIf);
        }
        return new MissionRules.Step(def.text("id"), def.text("objective"), InductionConfigLoader.goal(def), null, null, nudge, lines, onlyIf);
    }

    private static void checkOneKind(YamlSection def) {
        long kinds = java.util.stream.Stream.of("goal", "stage", "choice").filter(def::has).count();
        if (kinds != 1) throw def.error("goal", "a step needs exactly one of goal, stage and choice");
    }

    private static String optionalText(YamlSection def, String key, String fallback) {
        return def.has(key) ? def.text(key) : fallback;
    }

    private static MissionRules.Choice choice(YamlSection def, String poster) {
        List<MissionRules.Option> options = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (YamlSection o : def.blocks("choice")) {
            MissionRules.Option read = new MissionRules.Option(o.text("id"), o.text("label"), o.text("text"),
                (int) o.optionalNumber("credits", 0), CampaignConfigLoader.outcome(o), optionalLine(o, "said", poster),
                o.has("blueprint") ? item(o, "blueprint") : null);
            if (!ids.add(read.id())) throw o.error("id", "is " + read.id() + ", which is already an option");
            options.add(read);
        }
        if (options.isEmpty()) throw def.error("choice", "must list at least one option");
        return new MissionRules.Choice(List.copyOf(options));
    }

    private static CommsRules.Line optionalLine(YamlSection def, String key, String poster) {
        return def.has(key) ? line(def, key, poster) : null;
    }

    /** A line; its speaker is the one it names, or else the mission's poster. */
    private static CommsRules.Line line(YamlSection def, String key, String poster) {
        YamlSection l = def.block(key);
        String speaker = l.has("speaker") ? speaker(l, "speaker", l.text("speaker")) : poster;
        return CommsConfigLoader.line(speaker, l);
    }

    private static String speaker(YamlSection def, String key, String speaker) {
        if (!CommsRules.get().speakers().containsKey(speaker)) throw def.error(key, "is " + speaker + ", which is not a speaker");
        return speaker;
    }
}
