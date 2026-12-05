package spaceinc.config;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** config/company.yaml, as the game reads it. */
class CompanyConfigLoaderTest {
    private final CompanyRules rules = CompanyRules.get();

    @Test
    void theFederationPaysInStandingAndTheBrokersInCredits() {
        CompanyRules.Poster fed = rules.contracts().poster("FEDERATION");
        CompanyRules.Poster ind = rules.contracts().poster("INDEPENDENT");

        assertTrue(fed.core());
        assertEquals("FEDERATION", fed.faction());
        assertEquals(6.0, fed.standingFor(CompanyRules.Size.LARGE));
        assertFalse(ind.core());
        assertEquals(1.3, ind.payShare(), 1e-9);
        assertEquals(0.0, ind.standingFor(CompanyRules.Size.LARGE));
    }

    @Test
    void everyTemplateHasAUniqueIdAndABrief() {
        Set<String> ids = new HashSet<>();
        for (CompanyRules.Template t : rules.contracts().templates()) {
            assertTrue(ids.add(t.id()), t.id());
            assertFalse(t.briefs().isEmpty(), t.id());
        }
        assertTrue(ids.contains("ind_outpost"));
    }

    /** Raiders come every 20 to 60 minutes, so a bounty must leave time to meet enough of them. */
    @Test
    void everyBountyAllowsAtLeastEightHours() {
        List<CompanyRules.Template> bounties = rules.contracts().templates().stream()
            .filter(t -> t.type() == CompanyRules.Type.BOUNTY).toList();

        assertFalse(bounties.isEmpty());
        for (CompanyRules.Template t : bounties) assertTrue(t.minutes()[0] >= 480.0, t.id());
    }

    @Test
    void sixRanksTheFirstFiveEarnable() {
        assertEquals(6, rules.ranks().size());
        assertEquals("SOLE TRADER", rules.ranks().get(0).name());
        assertTrue(rules.ranks().get(1).earnable());
        assertTrue(rules.ranks().get(2).earnable());
        assertTrue(rules.ranks().get(3).earnable());
        assertEquals(1, rules.ranks().get(3).needs().get(0).settlements());
        assertTrue(rules.ranks().get(4).earnable());
        assertEquals(1, rules.ranks().get(4).needs().get(0).campaigns());
        assertFalse(rules.ranks().get(5).earnable());
    }

    @Test
    void eightLiveriesChosenAtRankTwo() {
        assertEquals(8, rules.livery().liveries().size());
        assertEquals(2, rules.livery().liveryRank());
        assertEquals("SPACEINC", rules.livery().defaultName());
        rules.livery().liveries().forEach(c -> assertEquals(3, c.primary().length));
    }
}
