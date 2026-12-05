package spaceinc.config;

import spaceinc.story.StandingBand;
import spaceinc.world.GalaxyMap;

import java.util.EnumMap;
import java.util.Map;

/** Reads config/directive.yaml, and rejects mistakes at startup. */
final class DirectiveConfigLoader {
    private DirectiveConfigLoader() {}

    static DirectiveRules load(String resource) {
        return read(YamlSection.fromResource(resource).block("directive"));
    }

    static DirectiveRules read(YamlSection def) {
        String opensAfter = def.text("opensAfter");
        if (CampaignRules.get().campaign(opensAfter) == null) throw def.error("opensAfter", "names " + opensAfter + ", which is not a campaign");
        return new DirectiveRules(relay(def.block("relay")), opensAfter, def.texts("text"), def.texts("charter"),
            rewrite(def.block("rewrite")), endings(def.block("endings")));
    }

    private static DirectiveRules.Relay relay(YamlSection def) {
        String system = def.text("system");
        if (new GalaxyMap().findById(system) == null) throw def.error("system", "names " + system + ", which is not a system");
        return new DirectiveRules.Relay(system, def.optionalNumber("angle", 0), def.positiveNumber("distance"),
            (float) def.positiveNumber("radius"), def.positiveNumber("near"), def.positiveNumber("turnSeconds"));
    }

    private static DirectiveRules.Rewrite rewrite(YamlSection def) {
        String band = def.text("holdouts");
        StandingBand holdouts;
        try {
            holdouts = StandingBand.valueOf(band);
        } catch (IllegalArgumentException e) {
            throw def.error("holdouts", "names " + band + ", which is not a standing band");
        }
        return new DirectiveRules.Rewrite(holdouts, def.wholeNumber("harmAtMost", 0), def.wholeNumber("gentleResin", 0));
    }

    private static Map<DirectiveRules.Ending, DirectiveRules.EndingText> endings(YamlSection def) {
        Map<DirectiveRules.Ending, DirectiveRules.EndingText> endings = new EnumMap<>(DirectiveRules.Ending.class);
        for (DirectiveRules.Ending ending : DirectiveRules.Ending.values()) {
            YamlSection e = def.block(ending.name());
            endings.put(ending, new DirectiveRules.EndingText(e.text("name"), e.text("now"), e.text("becomes")));
        }
        return Map.copyOf(endings);
    }
}
