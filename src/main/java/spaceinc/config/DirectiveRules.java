package spaceinc.config;

import spaceinc.story.StandingBand;
import spaceinc.world.StarSystemConfig;

import org.joml.Vector3f;

import java.util.List;
import java.util.Map;

/** The command relay at the Crab Pulsar and the Directive's endings, as config/directive.yaml sets them out. */
public record DirectiveRules(Relay relay, String opensAfter, List<String> text, List<String> charter, Rewrite rewrite,
                             Map<Ending, EndingText> endings, Map<Ending, List<EpilogueCard>> epilogues,
                             Map<Ending, PostGame> postGames, Eldest eldest) {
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

    /** One card of the epilogue shown once an ending is chosen: a title, a few lines, and one spoken line. */
    public record EpilogueCard(String title, List<String> text, CommsRules.Line said) {}

    /** The epilogue's cards for an ending, in the order they are shown. */
    public List<EpilogueCard> epilogue(Ending ending) {
        return epilogues.get(ending);
    }

    public PostGame postGame(Ending ending) {
        return postGames.get(ending);
    }

    /**
     * What an ending does from then on: a one-off change of standing, then whichever of the rest it
     * sets. Holdout standing is held at or below holdoutsAtMost; works, voidAllies and favoured may be
     * null when the ending has none.
     */
    public record PostGame(Map<String, Double> standing, int darkSalvage, String favoured, double favouredShare,
                           double holdoutsAtMost, Works works, VoidAllies voidAllies, boolean choirEverywhere) {}

    /** A Void works makes one of item every everyHours of play, keeping at most most until collected. */
    public record Works(String item, double everyHours, int most) {}

    /** Void ships on the company's side in the frontier: a wing near the ship, or patrols. */
    public record VoidAllies(boolean wing, int ships, double seconds) {}

    /** The eldest at the WR-104 well: where it lies, how near to stay and for how long, and what it weighs. */
    /** @param stirEntry the Archive entry decrypted if it decides the wells stir; closedEntry if they stay closed */
    public record Eldest(String system, double out, float radius, double near, double listenSeconds, double singEverySeconds,
                         int harmAtMost, String stirEntry, String closedEntry) {}
}
