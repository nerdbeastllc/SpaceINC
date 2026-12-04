package spaceinc.config;

import spaceinc.story.GoalKind;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InductionConfigLoaderTest {
    static final String LINE = "{ file: vo_ledger_induction_offer_01, text: \"Offer.\" }";
    static final String INDUCTION = """
        id: induction
        speaker: LEDGER
        nudgeSeconds: 30
        reserveUnits: 10
        panel: { name: "INDUCTION", title: "LEDGER: INDUCTION", pitch: "A TOUR", take: "TAKE IT" }
        homework: { objective: "BUILD SOMETHING", goal: EVENT, target: STRUCTURE_COMPLETE }
        lines:
          offer: %1$s
          skip: %1$s
          resume: %1$s
          airReserve: %1$s
          graduate: %1$s
          already:
            - %1$s
        steps:
          - id: FLIGHT
            goal: SHIP_MOVED
            amount: 2
            objective: "FLY"
            start: %1$s
            nudge: %1$s
            done: %1$s
          - id: MAP
            goal: WINDOW_OPEN
            target: GALAXY_MAP
            nudgeSeconds: 90
            onlyIf: { goal: CREDITS, amount: 500 }
            objective: "PRESS M"
            start: %1$s
            nudge: %1$s
            done: %1$s
        """.formatted(LINE);
    /** A later tour: offered after the induction, with no oxygen reserve. */
    static final String LATER = INDUCTION.replace("id: induction", "id: later")
        .replace("reserveUnits: 10", """
            offerWhen:
              after: induction
              anyOf:
                - allOf: [ { goal: CREDITS, amount: 1000 }, { goal: FACTORY_FOUND } ]
                - allOf: [ { goal: PROTO_PLACED } ]""")
        .replace("  airReserve: " + LINE + "\n", "");

    static InductionRules read(String text) {
        return InductionConfigLoader.read(EconomyYaml.section(text));
    }

    private static String problem(String from, String to) {
        return assertThrows(IllegalStateException.class, () -> read(EconomyYaml.change(INDUCTION, from, to))).getMessage();
    }

    @Test
    void readsTheStepsInOrder() {
        InductionRules rules = read(INDUCTION);

        assertEquals(2, rules.steps().size());
        assertEquals(new InductionRules.Goal(GoalKind.SHIP_MOVED, null, 2.0), rules.steps().get(0).goal());
        assertEquals(new InductionRules.Goal(GoalKind.WINDOW_OPEN, "GALAXY_MAP", 1.0), rules.steps().get(1).goal());
        assertEquals(30.0, rules.steps().get(0).nudgeSeconds());
        assertEquals(90.0, rules.steps().get(1).nudgeSeconds());
        assertEquals(0.0, rules.pauseSeconds());
        assertEquals("induction", rules.id());
        assertEquals(new InductionRules.Panel("INDUCTION", "LEDGER: INDUCTION", "A TOUR", "TAKE IT"), rules.panel());
        assertEquals(new InductionRules.Homework("BUILD SOMETHING",
            new InductionRules.Goal(GoalKind.EVENT, "STRUCTURE_COMPLETE", 1.0)), rules.homework());
        assertNull(rules.steps().get(0).onlyIf());
        assertEquals(new InductionRules.Goal(GoalKind.CREDITS, null, 500.0), rules.steps().get(1).onlyIf());
        assertNull(rules.offer());
        assertNotNull(rules.lines().airReserve());
    }

    @Test
    void aLaterTourSaysWhenItIsOfferedAndNeedsNoReserve() {
        InductionRules rules = read(LATER);

        assertEquals("induction", rules.offer().after());
        assertEquals(List.of(
            List.of(new InductionRules.Goal(GoalKind.CREDITS, null, 1000.0), new InductionRules.Goal(GoalKind.FACTORY_FOUND, null, 1.0)),
            List.of(new InductionRules.Goal(GoalKind.PROTO_PLACED, null, 1.0))), rules.offer().anyOf());
        assertNull(rules.lines().airReserve());
        assertEquals(0, rules.reserveUnits());
    }

    @Test
    void rejectsMistakes() {
        assertTrue(problem("speaker: LEDGER", "speaker: NOBODY").contains("not a speaker"));
        assertTrue(problem("goal: SHIP_MOVED", "goal: FLY_AROUND").contains("not one of"));
        assertTrue(problem("target: GALAXY_MAP", "target: TRADE").contains("not one of"));
        assertTrue(problem("id: MAP", "id: FLIGHT").contains("already a step"));
        assertTrue(problem("skip: " + LINE, "skip: { file: vo_ledger_missing_01, text: \"Gone.\" }")
            .contains("vo_ledger_missing_01"));
        assertTrue(problem("goal: CREDITS", "goal: RICHES").contains("not one of"));
        assertTrue(problem("panel: { name", "panels: { name").contains("panel"));
    }

    @Test
    void aLaterTourMustListItsChoices() {
        String empty = LATER.replace("""
                - allOf: [ { goal: PROTO_PLACED } ]""", "").replace("""
                - allOf: [ { goal: CREDITS, amount: 1000 }, { goal: FACTORY_FOUND } ]""", "");
        String problem = assertThrows(IllegalStateException.class, () -> read(empty)).getMessage();
        assertTrue(problem.contains("anyOf"), problem);
    }

    @Test
    void theGamesToursComeInOrderAndEachUsesItsOwnRecordings() {
        List<InductionRules> tours = InductionRules.tours();
        assertEquals(List.of("induction", "combat_training", "fabrication", "two_miners"),
            tours.stream().map(InductionRules::id).toList());
        assertEquals(List.of(39, 11, 15, 3), tours.stream().map(t -> t.steps().size()).toList());
        assertEquals("induction", tours.get(1).offer().after());
        assertEquals("combat_training", tours.get(2).offer().after());
        assertEquals("induction", tours.get(3).offer().after());
        Map<String, String> prefixes = Map.of("induction", "vo_ledger_induction_", "combat_training", "vo_ledger_combat_",
            "fabrication", "vo_ledger_fab_", "two_miners", "vo_ledger_two_miners_");
        for (InductionRules tour : tours) {
            List<String> files = tour.allLines().stream().map(CommsRules.Line::file).toList();
            assertEquals(files.size(), new HashSet<>(files).size(), tour.id());
            assertTrue(files.stream().allMatch(f -> f.startsWith(prefixes.get(tour.id()))), tour.id());
        }
    }
}
