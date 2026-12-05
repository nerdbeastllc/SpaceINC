package spaceinc.config;

import spaceinc.world.StarSystemConfig;

import org.joml.Vector3f;

import java.util.List;
import java.util.Map;

/** Wells, well-glass and player-built jump gates, as config/wells.yaml sets them out. */
public record WellRules(Gate gate, Glass glass, List<Well> wells) {
    private static final WellRules INSTANCE = WellConfigLoader.load("/config/wells.yaml");

    public static WellRules get() {
        return INSTANCE;
    }

    /** CORE: the core's one well, under its gates. EMPTY: no life in it. LIVING: the Choir uses it. */
    public enum Kind {
        CORE, EMPTY, LIVING
    }

    /**
     * What a jump gate costs.
     *
     * @param coreGates player gates that may reach the core well
     * @param living    what building on a living well costs, in standing and choir harm
     */
    public record Gate(int rank, int fee, Map<String, Integer> parts, int coreGates, Living living) {}

    public record Living(Map<String, Double> standing, int harm) {}

    /**
     * The well-glass fields.
     *
     * @param units  well-glass in a full field, by kind of well
     * @param offset km from the well to the middle of its field
     */
    public record Glass(Map<Kind, Integer> units, double regrowSeconds, int purity, double offset) {}

    /**
     * One well.
     *
     * @param angle    degrees round from +x
     * @param distance km from the star, before the distance scale
     */
    public record Well(String system, Kind kind, double angle, double distance) {
        public boolean isLiving() {
            return kind == Kind.LIVING;
        }

        /** Where it is in its system. */
        public Vector3f position() {
            double a = Math.toRadians(angle);
            float r = (float) distance * StarSystemConfig.distanceScale();
            return new Vector3f((float) Math.cos(a) * r, 0f, (float) Math.sin(a) * r);
        }
    }

    /** The well in a system, or null if it has none. */
    public Well in(String systemId) {
        for (Well w : wells) {
            if (w.system().equals(systemId)) return w;
        }
        return null;
    }
}
