package spaceinc.story;

import spaceinc.config.InductionRules;
import spaceinc.config.MissionRules;
import spaceinc.config.DirectiveRules.Ending;
import spaceinc.game.GameState;

import java.util.List;

/** Which mission the story could offer next on this play's path, and what it is waiting for. */
final class ArcOffers {
    private ArcOffers() {}

    /**
     * The goals of the first way this mission can be offered on this path, or null if it cannot be
     * offered now: offered already, its mission before it not done, or every way needing another path.
     */
    static List<InductionRules.Goal> reachable(GameState s, Ending ending, MissionRules.Mission m) {
        if (s.story.missions.get(m.id()).status() != Mission.Status.NONE) return null;
        if (m.after() != null && !s.story.missions.isDone(m.after())) return null;
        for (List<InductionRules.Goal> way : m.offerWhen()) {
            if (way.stream().allMatch(g -> onThisPath(s, ending, g))) return way;
        }
        return null;
    }

    /** False for a goal another path meets: another ending, another option, or a mission not done yet. */
    private static boolean onThisPath(GameState s, Ending ending, InductionRules.Goal g) {
        return switch (g.kind()) {
            case ENDING -> "ANY".equals(g.target()) || ending.name().equals(g.target());
            case CHOSEN -> chosen(s, g.target());
            case MISSION_DONE -> s.story.missions.isDone(g.target());
            default -> true;
        };
    }

    /** MISSION.step.OPTION was the option chosen. */
    private static boolean chosen(GameState s, String target) {
        String[] parts = target.split("\\.", 3);
        return parts[2].equals(s.story.missions.choice(parts[0], parts[1]));
    }
}
