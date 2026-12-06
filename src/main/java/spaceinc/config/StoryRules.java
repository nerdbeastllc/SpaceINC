package spaceinc.config;

import java.util.List;

/** Everything in config/story.yaml, read once; prologue is the cards shown at the start of a STORY game. */
public record StoryRules(CommsRules comms, ReputationRules reputation, List<StoryCard> prologue) {
    private static final StoryRules INSTANCE = StoryConfigLoader.load("/config/story.yaml");

    public static StoryRules get() {
        return INSTANCE;
    }
}
