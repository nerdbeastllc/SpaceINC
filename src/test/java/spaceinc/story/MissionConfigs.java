package spaceinc.story;

import spaceinc.config.MissionRules;

/** The test missions in src/test/resources/config/missions-test.yaml. */
final class MissionConfigs {
    private MissionConfigs() {}

    static MissionRules test() {
        return spaceinc.config.MissionTestRules.load("/config/missions-test.yaml");
    }
}
