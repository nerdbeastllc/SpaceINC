package spaceinc.config;

import spaceinc.story.StandingBand;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** config/directive.yaml: the relay, what opens the Directive, Rewrite's needs and the three endings. */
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
}
