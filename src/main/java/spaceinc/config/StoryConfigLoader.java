package spaceinc.config;

import spaceinc.story.StoryEvent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reads config/story.yaml and rejects mistakes at startup. */
final class StoryConfigLoader {
    private StoryConfigLoader() {}

    static StoryRules load(String resource) {
        return read(YamlSection.fromResource(resource));
    }

    static StoryRules read(YamlSection root) {
        ReputationRules reputation = ReputationConfigLoader.read(root.block("reputation"));
        CommsRules comms = CommsConfigLoader.read(root.block("comms"), reputation.factions().keySet());
        return new StoryRules(comms, reputation, prologue(root, comms));
    }

    private static List<StoryCard> prologue(YamlSection root, CommsRules comms) {
        if (!root.has("prologue")) return List.of();
        return root.blocks("prologue").stream().map(card -> StoryCard.read(card, comms.speakers().keySet())).toList();
    }

    /** The named numbers under a key, such as { FEDERATION: 1, SCAVENGERS: -3 }. */
    static Map<String, Double> numbers(YamlSection def, String key) {
        YamlSection block = def.block(key);
        Map<String, Double> result = new LinkedHashMap<>();
        for (String name : block.keys()) {
            double value = block.optionalNumber(name, Double.NaN);
            if (Double.isNaN(value)) throw block.error(name, "must be a number");
            result.put(name, value);
        }
        return result;
    }

    static StoryEvent event(YamlSection def, String key, String name) {
        try {
            return StoryEvent.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw def.error(key, "has " + name + ", which is not one of " + java.util.Arrays.toString(StoryEvent.values()));
        }
    }
}
