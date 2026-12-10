package spaceinc.story;

import spaceinc.combat.Hitpoints;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** LEDGER warns of low xenon where there is no gate, and of a hull under 30%. */
class SafetyAlertsTest {
    private final GameState s = TestGames.sol();

    @BeforeEach
    void begin() {
        TestGames.give(s.ship.inventory, "EL_O", 20);
        TestGames.give(s.ship.inventory, "EL_H", 20);
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.comms.restore(Set.of());
        s.story.log.restore(List.of());
    }

    private List<String> said() {
        s.story.supplies.notice(s);
        for (int i = 0; i < 6; i++) s.story.comms.update(20.0, s.playClock.seconds());
        return s.story.log.newestFirst().stream().map(CommsMessage::resource).toList();
    }

    private boolean heard(String line) {
        return said().stream().anyMatch(f -> f.contains(line));
    }

    private void hullAt(double share) {
        Hitpoints.Capacity max = s.ship.capacity();
        s.ship.hitpoints.restore(0.0, max.hull() * (1.0 - share));
    }

    @Test
    void aHullUnderThirtyPercentIsWarnedOnce() {
        hullAt(0.25);
        assertTrue(heard("vo_ledger_hull_low_01"));

        hullAt(0.2);
        assertEquals(1, said().stream().filter(f -> f.contains("vo_ledger_hull_low_01")).count());
    }

    @Test
    void aHullAboveThirtyPercentIsNotWarned() {
        hullAt(0.5);

        assertFalse(heard("vo_ledger_hull_low_01"));
    }

    @Test
    void lowXenonIsNotWarnedWhereThereIsAGate() {
        assertFalse(s.starSystem.jumpGates.isEmpty());

        assertFalse(heard("vo_ledger_xenon_low_01"));
    }

    @Test
    void lowXenonIsWarnedInASystemWithNoGate() {
        s.ship.inventory.items.removeIf(i -> i.id.equals("EL_XE"));
        s.starSystem.jumpGates.clear();

        assertTrue(heard("vo_ledger_xenon_low_01"));
    }
}
