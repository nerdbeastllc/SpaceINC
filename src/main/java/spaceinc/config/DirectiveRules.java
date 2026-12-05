package spaceinc.config;

import spaceinc.story.StandingBand;
import spaceinc.world.StarSystemConfig;

import org.joml.Vector3f;

import java.util.List;
import java.util.Map;

/** The command relay at the Crab Pulsar and the Directive's endings, as config/directive.yaml sets them out. */
public record DirectiveRules(Relay relay, String opensAfter, List<String> text, List<String> charter, Rewrite rewrite,
                             Map<Ending, EndingText> endings) {
    private static final DirectiveRules INSTANCE = DirectiveConfigLoader.load("/config/directive.yaml");

    public static DirectiveRules get() {
        return INSTANCE;
    }

    /** The three orders that can replace FOREMAN's directive. */
    public enum Ending { SHUT_DOWN, TAKE_COMMAND, REWRITE }

    /**
     * The relay: where it is, how near the ship must come to hail it, and how fast its dish turns.
     *
     * @param angle    degrees round from +x
     * @param distance km from the star, before the distance scale
     */
    public record Relay(String system, double angle, double distance, float radius, double near, double turnSeconds) {
        public Vector3f position() {
            double a = Math.toRadians(angle);
            float r = (float) distance * StarSystemConfig.distanceScale();
            return new Vector3f((float) Math.cos(a) * r, 0f, (float) Math.sin(a) * r);
        }
    }

    /** What Rewrite the directive needs: Holdout standing, little harm to the Choir, and the Choir met gently. */
    public record Rewrite(StandingBand holdouts, int harmAtMost, int gentleResin) {}

    /** An ending's name, what happens at once, and what the frontier becomes. */
    public record EndingText(String name, String now, String becomes) {}

    public EndingText ending(Ending ending) {
        return endings.get(ending);
    }
}
