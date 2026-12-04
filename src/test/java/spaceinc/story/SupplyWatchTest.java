package spaceinc.story;

import spaceinc.config.ItemCatalog;
import spaceinc.config.SurvivalRules;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** LEDGER warns when the oxygen or hydrogen in the hold runs low, once each time. */
class SupplyWatchTest {
    private final GameState s = TestGames.sol();
    private final SupplyWatch watch = s.story.supplies;
    private final SurvivalRules.Warnings marks = ItemCatalog.get().survival.warnings();

    @BeforeEach
    void begin() {
        carry(marks.lowOxygenUnits() + 5, marks.lowHydrogenUnits() + 5);
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.comms.restore(Set.of());
        s.story.log.restore(List.of());
    }

    private void carry(int oxygen, int hydrogen) {
        s.ship.inventory.items.removeIf(i -> i.id.equals("EL_O") || i.id.equals("EL_H"));
        if (oxygen > 0) TestGames.give(s.ship.inventory, "EL_O", oxygen);
        if (hydrogen > 0) TestGames.give(s.ship.inventory, "EL_H", hydrogen);
        watch.notice(s);
    }

    /** What LEDGER said since last asked, by voice file. */
    private final List<String> heard = new ArrayList<>();

    private List<String> said() {
        for (int i = 0; i < 6; i++) s.story.comms.update(20.0, s.playClock.seconds());
        List<String> all = s.story.log.newestFirst().reversed().stream().map(CommsMessage::resource).toList();
        List<String> fresh = all.subList(heard.size(), all.size());
        List<String> result = List.copyOf(fresh);
        heard.addAll(result);
        return result;
    }

    private static boolean says(List<String> files, String line) {
        return files.stream().anyMatch(f -> f.contains(line));
    }

    @Test
    void oxygenIsWarnedLowThenCriticalAndOnlyOnceEach() {
        carry(marks.lowOxygenUnits() - 1, 20);
        List<String> low = said();
        assertEquals(1, low.size());
        assertTrue(says(low, "vo_ledger_oxygen_low_"));

        carry(marks.lowOxygenUnits() - 2, 20);
        assertTrue(said().isEmpty());

        carry(marks.criticalOxygenUnits() - 1, 20);
        assertTrue(says(said(), "vo_ledger_oxygen_critical_"));
    }

    @Test
    void restockingArmsTheWarningAgain() {
        carry(marks.lowOxygenUnits() - 1, 20);
        said();
        carry(marks.lowOxygenUnits(), 20);
        carry(marks.lowOxygenUnits() - 1, 20);

        assertTrue(says(said(), "vo_ledger_oxygen_low_"));
    }

    @Test
    void hydrogenIsWarnedWhenLow() {
        carry(20, marks.lowHydrogenUnits() - 1);

        List<String> files = said();
        assertEquals(1, files.size());
        assertTrue(says(files, "vo_ledger_hydrogen_low_"));
    }

    @Test
    void aGameLoadedWithLittleLeftIsWarnedAtOnce() {
        carry(1, 1);
        said();
        watch.settle();
        watch.notice(s);

        List<String> files = said();
        assertTrue(says(files, "vo_ledger_oxygen_critical_"), files.toString());
        assertTrue(says(files, "vo_ledger_hydrogen_low_"));
    }
}
