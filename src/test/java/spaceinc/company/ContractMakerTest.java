package spaceinc.company;

import spaceinc.config.CompanyRules;
import spaceinc.config.HostileRules;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The contracts a board posts, from config/company.yaml. */
class ContractMakerTest {
    private final CompanyRules.Contracts rules = CompanyRules.get().contracts();
    private final ContractMaker maker = new ContractMaker(rules, new Random(7));
    private final List<HostileRules.Faction> raiders = HostileRules.get().factionsIn(3);

    private ContractMaker.Place place(boolean core, boolean outpost, List<HostileRules.Faction> raiding) {
        return new ContractMaker.Place("X_MARKET", "X", core, List.of("X", "Y"), raiding, outpost);
    }

    private CompanyRules.Template template(String id) {
        return rules.templates().stream().filter(t -> t.id().equals(id)).findFirst().orElseThrow();
    }

    @Test
    void theCorePostsOnlyFederationWorkAndTheFrontierOnlyBrokers() {
        maker.templatesFor(place(true, true, raiders), 6).forEach(t -> assertEquals("FEDERATION", t.poster()));
        maker.templatesFor(place(false, true, raiders), 6).forEach(t -> assertEquals("INDEPENDENT", t.poster()));
    }

    @Test
    void biggerContractsWaitForRank() {
        List<CompanyRules.Template> first = maker.templatesFor(place(true, false, raiders), 1);
        List<CompanyRules.Template> second = maker.templatesFor(place(true, false, raiders), 2);

        assertTrue(first.stream().allMatch(t -> t.size() == CompanyRules.Size.SMALL));
        assertTrue(second.stream().anyMatch(t -> t.size() == CompanyRules.Size.LARGE));
        assertFalse(maker.templatesFor(place(false, true, raiders), 2).contains(template("ind_outpost")));
        assertTrue(maker.templatesFor(place(false, true, raiders), 3).contains(template("ind_outpost")));
    }

    @Test
    void noRaidersNoBounties() {
        assertTrue(maker.templatesFor(place(true, false, List.of()), 6).stream()
            .noneMatch(t -> t.type() == CompanyRules.Type.BOUNTY));
    }

    @Test
    void brokersPayMoreAndOfferNoStanding() {
        ContractMaker.Place frontier = place(false, false, raiders);
        ContractTerms t = new ContractMaker(rules, new Random(1)).make(template("ind_bounty_small"), frontier, 1, "ACME");
        ContractTerms fed = new ContractMaker(rules, new Random(1)).make(template("fed_bounty_small"), frontier, 2, "ACME");

        assertEquals(0.0, t.standing());
        assertEquals(3.0, fed.standing());
        assertEquals(0, t.pay() % 100);
        assertTrue(t.pay() > 0);
    }

    @Test
    void aDeliveryAsksForWholeUnitsOfAPickedItemAtANearbyExchange() {
        CompanyRules.Template d = template("fed_delivery_small");
        for (int i = 0; i < 20; i++) {
            ContractTerms t = maker.make(d, place(true, false, raiders), i, "ACME");
            assertTrue(d.picks().contains(t.target()));
            assertTrue(t.amount() >= 1);
            assertTrue(List.of("X_MARKET", "Y_MARKET").contains(t.stationId()));
            assertTrue(t.minutes() >= d.minutes()[0] && t.minutes() <= d.minutes()[1]);
            assertFalse(t.brief().contains("{"), t.brief());
        }
    }

    @Test
    void anOutpostIsPaidItsFee() {
        CompanyRules.Template o = template("ind_outpost");
        ContractTerms t = maker.make(o, place(false, true, raiders), 1, "ACME");

        assertEquals(Math.round(o.fee() * rules.poster("INDEPENDENT").payShare() / 100.0) * 100, t.pay());
    }

    @Test
    void aSurveyAsksForNoMoreSignalsThanANearbySystemHolds() {
        ContractMaker.Place p = new ContractMaker.Place("X_MARKET", "X", true, List.of("X"), List.of(), false,
            java.util.Map.of("VEGA", 1), false, List.of());
        CompanyRules.Template survey = template("fed_survey_small");

        assertTrue(maker.templatesFor(p, 1).contains(survey));
        assertFalse(maker.templatesFor(p, 1).contains(template("fed_salvage_small")));
        for (int i = 0; i < 10; i++) {
            ContractTerms t = maker.make(survey, p, i, "ACME");
            assertEquals("VEGA", t.target());
            assertEquals(1, t.amount());
            assertTrue(t.brief().contains("VEGA"), t.brief());
        }
    }

    @Test
    void aSalvageWantsDataCoresOnlyWhileASiteStillHoldsThem() {
        ContractMaker.Place p = new ContractMaker.Place("X_MARKET", "X", false, List.of("X"), List.of(), false,
            java.util.Map.of(), true, List.of());

        assertTrue(maker.templatesFor(p, 1).contains(template("ind_salvage_small")));
        assertEquals("DATA_CORE", maker.make(template("ind_salvage_small"), p, 1, "ACME").target());
        assertTrue(maker.templatesFor(place(false, false, List.of()), 6).stream()
            .noneMatch(t -> t.type() == CompanyRules.Type.SALVAGE || t.type() == CompanyRules.Type.SURVEY));
    }

    @Test
    void nothingFitsNothingIsMade() {
        assertNull(maker.make(place(true, false, List.of()), 0, 1, "ACME"));
    }

    @Test
    void solsPlaceIsCoreWithItsNeighboursForDeliveries() {
        ContractMaker.Place sol = ContractPlaces.of(TestGames.sol(), "SOL_MARKET");

        assertTrue(sol.core());
        assertEquals("SOL", sol.destinations().get(0));
        assertTrue(sol.destinations().size() > 1);
    }
}
