package spaceinc.story;

import spaceinc.config.InductionRules;
import spaceinc.game.GameState;

import org.joml.Vector3f;

import java.util.EnumSet;
import java.util.Set;

/**
 * The game as it was when a step began, so a goal can ask what has changed since: how far the
 * ship has flown, whether the camera has moved, how much has been made or come in, how long
 * it has been, and which events have been raised.
 *
 * @param count what the goal counts, such as units of its cargo target in the hold, or 0 if it counts nothing
 * @param at    play time, in seconds
 */
public record StepStart(Vector3f shipAt, float yaw, float zoom, int count, double at, Set<StoryEvent> heard) {
    public static StepStart of(GameState s, InductionRules.Goal goal) {
        return new StepStart(new Vector3f(s.ship.position), s.camera.getYaw(), s.camera.getZoom(),
            goal.kind().count(s, goal), s.playClock.seconds(), EnumSet.noneOf(StoryEvent.class));
    }

    /** The game now, for goals that count nothing. */
    static StepStart now(GameState s) {
        return new StepStart(new Vector3f(s.ship.position), s.camera.getYaw(), s.camera.getZoom(), 0,
            s.playClock.seconds(), EnumSet.noneOf(StoryEvent.class));
    }
}
