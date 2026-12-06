package spaceinc.directive;

import spaceinc.config.DirectiveRules;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.render.RayPick;

import org.joml.Vector3f;

import java.util.List;

/**
 * The Halcyon command relay at the Crab Pulsar: a dish turning in step with the pulsar, through which
 * FOREMAN listens. It is a target like a well, hailed from close by.
 */
public final class Relay {
    public static final String NAME = "HALCYON COMMAND RELAY";

    private Relay() {}

    private static DirectiveRules.Relay rules() {
        return DirectiveRules.get().relay();
    }

    /** True if the relay is in the system the ship is in. In FREE PLAY there is no relay. */
    public static boolean isHere(GameState s) {
        return s.mode.hasStory() && isIn(s.currentSystemId);
    }

    /** True if the relay is in this system. */
    public static boolean isIn(String systemId) {
        return rules().system().equals(systemId);
    }

    public static Vector3f position() {
        return rules().position();
    }

    public static float radius() {
        return rules().radius();
    }

    /** True if the ship is close enough to hail it. */
    public static boolean isNear(GameState s) {
        return isHere(s) && s.ship.position.distance(position()) <= rules().near();
    }

    /** The dish's turn, in radians, at this many seconds of play: once round per pulsar beat. */
    public static float dishAngle(double seconds) {
        double turn = rules().turnSeconds();
        return (float) ((seconds % turn) / turn * Math.PI * 2.0);
    }

    /** The relay as a target, or null if it is not here. */
    public static TargetInfo target(GameState s) {
        if (!isHere(s)) return null;
        Vector3f at = position();
        TargetInfo info = new TargetInfo(NAME, category(s), List.of(), "HALCYON", radius(), () -> at);
        info.relay = true;
        return info;
    }

    private static String category(GameState s) {
        Directive d = s.directive;
        if (d.isSettled()) return "COMMAND RELAY · " + d.rules.ending(d.ending()).name();
        return d.isOpen(s) ? "COMMAND RELAY · THE DIRECTIVE CAN BE OPENED" : "COMMAND RELAY · LISTENING";
    }

    /** The relay, if the ray passes through it; else null. */
    public static TargetInfo pick(GameState s, Vector3f rayOrigin, Vector3f rayDir) {
        if (!isHere(s)) return null;
        float along = RayPick.distanceAlong(position(), radius() * 1.5f, rayOrigin, rayDir);
        return along == Float.MAX_VALUE ? null : target(s);
    }
}
