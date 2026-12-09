package spaceinc.story;

import spaceinc.config.InductionRules;
import spaceinc.game.GameState;

import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

/**
 * The game as it was when a step began, so a goal can ask what has changed since: how far the
 * ship has flown, whether the camera has moved, how much has been made or come in, how long
 * it has been, and which events have been raised.
 *
 * @param count what the goal counts, such as units of its cargo target in the hold, or 0 if it counts nothing
 * @param at    play time, in seconds
 * @param heard events raised since, by name, and by name and subject as "EVENT:SUBJECT"
 */
public record StepStart(Vector3f shipAt, float yaw, float zoom, int count, double at, Set<String> heard) {
    public static StepStart of(GameState s, InductionRules.Goal goal) {
        return new StepStart(new Vector3f(s.ship.position), s.camera.getYaw(), s.camera.getZoom(),
            goal.kind().count(s, goal), s.playClock.seconds(), new HashSet<>());
    }

    /** The game now, for goals that count nothing. */
    static StepStart now(GameState s) {
        return new StepStart(new Vector3f(s.ship.position), s.camera.getYaw(), s.camera.getZoom(), 0,
            s.playClock.seconds(), new HashSet<>());
    }

    /** A start at this play time, from a save, that has heard nothing yet. */
    static StepStart since(double at) {
        return new StepStart(new Vector3f(), 0f, 0f, 0, at, new HashSet<>());
    }

    /** Notes an event, by its name and, if it has one, by its name and subject. */
    void hear(StoryEvent event, String subject) {
        heard.add(event.name());
        if (subject != null) heard.add(event.name() + ":" + subject);
    }
}
