package spaceinc.config;

import spaceinc.story.StandingBand;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** config/directive.yaml: the relay, what opens the Directive, Rewrite's needs, the three endings, the post-game and the eldest. */
class DirectiveConfigLoaderTest {
    private final DirectiveRules rules = DirectiveRules.get();

    @Test
    void theRelayIsAtTheCrabPulsarAndTheFoundryOpensIt() {
        assertEquals("CRAB", rules.relay().system());
        assertEquals("FOUNDRY", rules.opensAfter());
        assertTrue(rules.relay().near() > rules.relay().radius());
    }

    @Test
    void rewriteNeedsTheHoldoutsTrustAndLittleHarm() {
        assertEquals(StandingBand.FRIENDLY, rules.rewrite().holdouts());
        assertTrue(rules.rewrite().harmAtMost() >= 10, "one living-well gate alone does not rule it out");
        assertTrue(rules.rewrite().gentleResin() >= 1);
    }

    @Test
    void everyEndingHasItsWords() {
        for (DirectiveRules.Ending e : DirectiveRules.Ending.values()) {
            DirectiveRules.EndingText text = rules.ending(e);
            assertNotNull(text, e.name());
            assertFalse(text.name().isBlank());
            assertFalse(text.now().isBlank());
            assertFalse(text.becomes().isBlank());
        }
    }

    @Test
    void theDirectiveAndTheCharterAreWritten() {
        assertFalse(rules.text().isEmpty());
        assertFalse(rules.charter().isEmpty());
    }

    @Test
    void everyEndingHasItsPostGame() {
        for (DirectiveRules.Ending e : DirectiveRules.Ending.values()) assertNotNull(rules.postGame(e), e.name());
    }

    @Test
    void shutDownFavoursTheSyndicateAndLeavesGreatWrecks() {
        DirectiveRules.PostGame shut = rules.postGame(DirectiveRules.Ending.SHUT_DOWN);

        assertEquals("SYNDICATE", shut.favoured());
        assertTrue(shut.favouredShare() > 0.0 && shut.favouredShare() <= 1.0);
        assertTrue(shut.darkSalvage() > 1);
        assertNull(shut.voidAllies());
    }

    @Test
    void takeCommandRunsWorksAndHoldsTheHoldoutsBack() {
        DirectiveRules.PostGame take = rules.postGame(DirectiveRules.Ending.TAKE_COMMAND);

        assertEquals("VOID_CORE", take.works().item());
        assertTrue(take.works().most() > 0 && take.works().everyHours() > 0.0);
        assertTrue(take.holdoutsAtMost() < 20.0, "the Holdouts never come back above neutral");
        assertTrue(take.voidAllies().wing());
    }

    @Test
    void rewriteLetsTheChoirGrazeAndTheVoidPatrol() {
        DirectiveRules.PostGame rewrite = rules.postGame(DirectiveRules.Ending.REWRITE);

        assertTrue(rewrite.choirEverywhere());
        assertFalse(rewrite.voidAllies().wing());
        assertTrue(rewrite.standing().isEmpty());
        assertNull(rewrite.works());
    }

    @Test
    void theEldestWaitsAtWr104() {
        DirectiveRules.Eldest eldest = rules.eldest();

        assertEquals("WR104", eldest.system());
        assertTrue(eldest.near() > eldest.radius());
        assertTrue(eldest.listenSeconds() > 0.0 && eldest.singEverySeconds() > 0.0);
    }
}
