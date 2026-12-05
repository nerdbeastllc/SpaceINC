package spaceinc.config;

import java.util.Map;

/**
 * The parts builders bring to a jump gate, read from config/wells.yaml without checking the items
 * (WellRules does that), so that the structure types can be set up before the item catalogue.
 */
public final class GateParts {
    private GateParts() {}

    public static Map<String, Integer> read() {
        return WellConfigLoader.parts("/config/wells.yaml");
    }
}
