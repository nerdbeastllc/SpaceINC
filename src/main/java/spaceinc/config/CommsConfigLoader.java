package spaceinc.config;

import spaceinc.story.StoryEvent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads the "comms" block of config/story.yaml, including that every voice line is there. */
final class CommsConfigLoader {
    private CommsConfigLoader() {}

    static CommsRules read(YamlSection def, Set<String> factions) {
        Map<String, CommsRules.Speaker> speakers = new LinkedHashMap<>();
        def.namedBlocks("speakers").forEach((key, s) -> speakers.put(key, speaker(key, s, factions)));
        Map<StoryEvent, List<CommsRules.Pool>> events = new EnumMap<>(StoryEvent.class);
        YamlSection lines = def.block("events");
        for (String name : lines.keys()) {
            events.put(StoryConfigLoader.event(def, "events", name), pools(lines, name, speakers.keySet()));
        }
        float[] rumour = def.numbers("rumourMinutes", 2);
        if (rumour[0] <= 0f || rumour[1] < rumour[0]) throw def.error("rumourMinutes", "must be [shortest, longest] above 0");
        return new CommsRules(def.positiveNumber("cardSeconds"), def.wholeNumber("logSize", 1),
            def.wholeNumber("waiting", 1), def.wholeNumber("bigSaleCredits", 1), new double[] {rumour[0], rumour[1]},
            java.util.Collections.unmodifiableMap(speakers), java.util.Collections.unmodifiableMap(events));
    }

    private static CommsRules.Speaker speaker(String key, YamlSection def, Set<String> factions) {
        String faction = def.has("faction") ? def.text("faction") : null;
        if (faction != null && !factions.contains(faction)) throw def.error("faction", "is " + faction + ", which is not a faction");
        CommsRules.Line intro = def.has("intro") ? line(key, def.block("intro")) : null;
        return new CommsRules.Speaker(key, def.text("name"), def.text("title"), faction, def.numbers("color", 3), intro, def.flag("burst"));
    }

    private static List<CommsRules.Pool> pools(YamlSection events, String name, Set<String> speakers) {
        List<CommsRules.Pool> pools = new ArrayList<>();
        for (YamlSection pool : events.blocks(name)) pools.add(pool(pool, speakers));
        return List.copyOf(pools);
    }

    private static CommsRules.Pool pool(YamlSection def, Set<String> speakers) {
        String speaker = def.text("speaker");
        if (!speakers.contains(speaker)) throw def.error("speaker", "is " + speaker + ", which is not a speaker");
        List<CommsRules.Line> lines = new ArrayList<>();
        for (YamlSection line : def.blocks("lines")) lines.add(line(speaker, line));
        if (lines.isEmpty()) throw def.error("lines", "must list at least one line");
        String subject = def.has("subject") ? def.text("subject") : null;
        double cooldown = def.optionalNumber("cooldownMinutes", 0.0) * 60.0;
        return new CommsRules.Pool(speaker, subject, def.flag("once"), cooldown, List.copyOf(lines));
    }

    /** One line, as { file, text }, checking its recording is there. */
    static CommsRules.Line line(String speaker, YamlSection def) {
        CommsRules.Line line = new CommsRules.Line(speaker, def.text("file"), def.text("text"));
        if (CommsConfigLoader.class.getResource(line.resource()) == null) {
            throw def.error("file", "is " + line.file() + ", which is not at " + line.resource());
        }
        return line;
    }
}
