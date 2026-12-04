package spaceinc.config;

import spaceinc.story.GoalKind;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TipConfigLoaderTest {
    private static final String TIPS = """
        speaker: LEDGER
        gapMinutes: 4
        list:
          - id: recycler
            when:
              - { goal: CREDITS, amount: 50000 }
            unless: { goal: ITEM_OWNED, target: MOD_ATMOSPHERIC_RECYCLER }
            line: { file: vo_ledger_tip_recycler_01, text: "Buy one." }
          - id: rich
            when:
              - { goal: CREDITS, amount: 90000 }
            line: { file: vo_ledger_tip_second_miner_01, text: "Rich." }
        """;

    private static TipRules read(String text) {
        return TipConfigLoader.read(EconomyYaml.section(text));
    }

    private static String problem(String from, String to) {
        return assertThrows(IllegalStateException.class, () -> read(EconomyYaml.change(TIPS, from, to))).getMessage();
    }

    @Test
    void readsTheTipsInOrder() {
        TipRules rules = read(TIPS);
        assertEquals(4.0, rules.gapMinutes());
        assertEquals("recycler", rules.tips().getFirst().id());
        assertEquals(GoalKind.ITEM_OWNED, rules.tip("recycler").unless().kind());
        assertNull(rules.tip("rich").unless());
        assertNull(rules.tip("nope"));
    }

    @Test
    void mistakesAreRejected() {
        assertTrue(problem("id: rich", "id: recycler").contains("already a tip"));
        assertTrue(problem("speaker: LEDGER", "speaker: NOBODY").contains("not a speaker"));
        assertTrue(problem("goal: CREDITS, amount: 90000", "goal: RICHES").contains("RICHES"));
        assertTrue(problem("target: MOD_ATMOSPHERIC_RECYCLER", "amount: 1").contains("item id"));
        assertTrue(problem("vo_ledger_tip_second_miner_01", "vo_ledger_tip_missing_01").contains("vo_ledger_tip_missing_01"));
    }

    @Test
    void theGamesTipsLoad() {
        assertTrue(TipRules.get().tips().size() >= 2);
        assertTrue(TipRules.get().tip("second_miner").when().stream().anyMatch(g -> g.kind() == GoalKind.DRONES_OWNED));
    }
}
