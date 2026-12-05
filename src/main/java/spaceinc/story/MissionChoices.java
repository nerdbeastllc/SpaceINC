package spaceinc.story;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** The choices made in story missions, by mission and step, so later missions and the post-game can read them. */
final class MissionChoices {
    private final Map<String, String> made = new LinkedHashMap<>();

    static String key(String missionId, String stepId) {
        return missionId + "." + stepId;
    }

    void made(String missionId, String stepId, String optionId) {
        made.put(key(missionId, stepId), optionId);
    }

    /** The option chosen at a mission's step, or null if none was. */
    String of(String missionId, String stepId) {
        return made.get(key(missionId, stepId));
    }

    Map<String, String> all() {
        return Collections.unmodifiableMap(made);
    }

    void restore(Map<String, String> saved) {
        made.clear();
        made.putAll(saved);
    }
}
