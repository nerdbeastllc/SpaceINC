package spaceinc.config;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reads config/tips.yaml and rejects mistakes at startup, including a missing recording. */
final class TipConfigLoader {
    private TipConfigLoader() {}

    static TipRules load(String resource) {
        return read(YamlSection.fromResource(resource).block("tips"));
    }

    static TipRules read(YamlSection def) {
        String speaker = def.text("speaker");
        if (!CommsRules.get().speakers().containsKey(speaker)) throw def.error("speaker", "is " + speaker + ", which is not a speaker");
        List<TipRules.Tip> tips = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (YamlSection tip : def.blocks("list")) {
            TipRules.Tip read = tip(tip, speaker);
            if (!ids.add(read.id())) throw tip.error("id", "is " + read.id() + ", which is already a tip");
            tips.add(read);
        }
        return new TipRules(def.positiveNumber("gapMinutes"), List.copyOf(tips));
    }

    private static TipRules.Tip tip(YamlSection def, String speaker) {
        List<InductionRules.Goal> when = new ArrayList<>();
        for (YamlSection goal : def.blocks("when")) when.add(InductionConfigLoader.goal(goal));
        if (when.isEmpty()) throw def.error("when", "must list at least one goal");
        InductionRules.Goal unless = def.has("unless") ? InductionConfigLoader.goal(def.block("unless")) : null;
        return new TipRules.Tip(def.text("id"), List.copyOf(when), unless, CommsConfigLoader.line(speaker, def.block("line")));
    }
}
