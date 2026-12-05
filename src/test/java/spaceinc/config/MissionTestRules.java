package spaceinc.config;

/** Loads a missions file other than the game's, for tests. */
public final class MissionTestRules {
    private MissionTestRules() {}

    public static MissionRules load(String resource) {
        return MissionConfigLoader.load(resource);
    }
}
