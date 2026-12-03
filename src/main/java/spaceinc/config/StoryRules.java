package spaceinc.config;

/** Everything in config/story.yaml, read once. */
public record StoryRules(CommsRules comms, ReputationRules reputation) {
    private static final StoryRules INSTANCE = StoryConfigLoader.load("/config/story.yaml");

    public static StoryRules get() {
        return INSTANCE;
    }
}
