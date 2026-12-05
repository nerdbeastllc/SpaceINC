package spaceinc.discovery;

import spaceinc.config.DiscoveryRules;
import spaceinc.directive.Directive;
import spaceinc.directive.Eldest;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Archive entries kept for one ending or one decision of the eldest: one of them finishes the chain. */
class ArchiveVariantsTest {
    private final DiscoveryRules.Archive rules = DiscoveryRules.get().archive();

    private static GameState after(String ending, Eldest.Saved eldest) {
        GameState s = TestGames.sol();
        s.directive.restore(new Directive.Saved(ending, 0.0, Map.of(), eldest));
        return s;
    }

    private static List<String> ids(List<DiscoveryRules.Entry> entries) {
        return entries.stream().map(DiscoveryRules.Entry::id).toList();
    }

    @Test
    void aChainOfVariantsNeedsOnlyOne() {
        assertEquals(1, Archive.neededIn(rules.chain("frontier_after")));
        assertEquals(1, Archive.neededIn(rules.chain("the_eldest")));
        DiscoveryRules.Chain directive = rules.chain("the_directive");
        assertEquals(directive.entries().size(), Archive.neededIn(directive));
    }

    @Test
    void beforeAnEndingEveryVariantIsListed() {
        GameState s = TestGames.sol();

        assertEquals(3, s.discoveries.archive.listed(s, rules.chain("frontier_after")).size());
        assertEquals(2, s.discoveries.archive.listed(s, rules.chain("the_eldest")).size());
    }

    @Test
    void afterAnEndingOnlyItsOwnIsListed() {
        GameState s = after("TAKE_COMMAND", Eldest.Saved.NONE);

        assertEquals(List.of("frontier_after_take_command"), ids(s.discoveries.archive.listed(s, rules.chain("frontier_after"))));
        assertEquals(2, s.discoveries.archive.listed(s, rules.chain("the_eldest")).size());
    }

    @Test
    void onceTheEldestDecidesOnlyThatIsListed() {
        GameState s = after("SHUT_DOWN", new Eldest.Saved(1000.0, true, false));

        assertEquals(List.of("eldest_wells_closed"), ids(s.discoveries.archive.listed(s, rules.chain("the_eldest"))));
        assertFalse(Archive.couldBe(s, Eldest.STIR));
        assertTrue(Archive.couldBe(s, Eldest.CLOSED));
    }

    @Test
    void theOneVariantDecryptedFinishesTheChain() {
        GameState s = after("REWRITE", Eldest.Saved.NONE);
        DiscoveryRules.Chain chain = rules.chain("frontier_after");
        assertFalse(s.discoveries.archive.isComplete(chain));

        s.discoveries.archive.unlock(s, "frontier_after_rewrite");

        assertTrue(s.discoveries.archive.isComplete(chain));
    }
}
