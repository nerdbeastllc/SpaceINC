package spaceinc.story;

import spaceinc.config.MissionRules;
import spaceinc.config.DirectiveRules.Ending;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The whole STORY arc, from a new game to the eldest, played once for each ending on the game's own
 * offer, rank and campaign logic. If a mission is never offered, or a step can never be met, the arc
 * stops and the test says where.
 */
class StoryArcTest {
    /** The missions each ending's play never sees: the other endings' threads, and the other side of CLAIMS. */
    private static final Map<Ending, List<String>> OTHER_PATHS = Map.of(
        Ending.SHUT_DOWN, List.of("THE_TOLL_RETURNS_HOLDOUTS", "WORKS_ORDER", "HOLDOUT_QUESTION", "THE_MIGRATION", "THE_LONG_WAY_ROUND"),
        Ending.TAKE_COMMAND, List.of("CLAIMS", "THE_TOLL_RETURNS_KV", "THE_TOLL_RETURNS_HOLDOUTS", "THE_MIGRATION", "THE_LONG_WAY_ROUND"),
        Ending.REWRITE, List.of("CLAIMS", "THE_TOLL_RETURNS_KV", "THE_TOLL_RETURNS_HOLDOUTS", "WORKS_ORDER", "HOLDOUT_QUESTION"));

    @ParameterizedTest
    @EnumSource(Ending.class)
    void aNewStoryGameCanBePlayedToTheEldest(Ending ending) {
        ArcPlayer player = new ArcPlayer(ending, Map.of());
        List<String> onThisPath = MissionRules.get().missions().stream().map(MissionRules.Mission::id)
            .filter(id -> !OTHER_PATHS.get(ending).contains(id)).toList();

        player.playUntilDone(onThisPath);

        System.out.println("STORY ARC " + ending + ": " + player.log.size() + " moves\n  " + String.join("\n  ", player.log));
        assertEquals(ending, player.s.directive.ending());
        assertTrue(player.s.directive.eldest.hasDecided());
        List<String> notDone = MissionRules.get().missions().stream().map(MissionRules.Mission::id)
            .filter(id -> !player.s.story.missions.isDone(id)).toList();
        assertEquals(OTHER_PATHS.get(ending), notDone, "every mission on this path is done");
    }
}
