package spaceinc.company;

import spaceinc.combat.allies.AlliedShip;
import spaceinc.combat.allies.Convoy;
import spaceinc.config.CompanyRules;
import spaceinc.game.GameState;
import spaceinc.story.CommsMessage;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Taking, delivering, building toward, hunting for and failing contracts. */
class ContractsTest {
    private static final String SOL_MARKET = "SOL_MARKET";
    private final GameState s = TestGames.sol();
    private final Contracts contracts = s.company.contracts;

    @BeforeEach
    void begin() {
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
    }

    private void dock() {
        StarSystem.MarketStation ms = ContractStations.here(s, SOL_MARKET);
        s.ship.position.set(ms.position).add(5f, 0f, 0f);
    }

    static ContractTerms terms(int id, String poster, CompanyRules.Type type, String target, int amount, String systemId) {
        return new ContractTerms(id, "test", poster, type, CompanyRules.Size.SMALL, target, amount, systemId + "_MARKET",
            systemId, 10_000, 3.0, 30.0, "A test.");
    }

    private Contract hold(ContractTerms terms) {
        Contract c = new Contract(terms, s.playClock.seconds() + terms.minutes() * 60.0, 0, false);
        contracts.restore(List.of(c), contracts.completed(), 100);
        return c;
    }

    private double federation() {
        return s.story.reputation.of("FEDERATION");
    }

    private List<String> files() {
        for (int i = 0; i < 12; i++) StoryEvents.update(s, 20f, false);
        return s.story.log.newestFirst().stream().map(CommsMessage::resource).toList();
    }

    @Test
    void solsBoardIsAFederationBoardFullOfOffers() {
        ContractBoard board = contracts.board(s, SOL_MARKET);

        assertTrue(board.isCore());
        int[] size = s.company.rules.contracts().boardSize();
        assertTrue(board.offers().size() >= size[0] && board.offers().size() <= size[1]);
        board.offers().forEach(t -> assertEquals("FEDERATION", t.poster()));
    }

    @Test
    void anOfferIsTakenOnlyWithinTradingRange() {
        ContractBoard board = contracts.board(s, SOL_MARKET);
        ContractTerms offer = board.offers().get(0);
        s.ship.position.set(ContractStations.here(s, SOL_MARKET).position).add(500f, 0f, 0f);

        assertTrue(contracts.accept(s, board, offer).startsWith("APPROACH"));
        assertTrue(contracts.held().isEmpty());

        dock();
        assertTrue(contracts.accept(s, board, offer).startsWith("CONTRACT ACCEPTED"));
        assertEquals(1, contracts.held().size());
        assertFalse(board.offers().contains(offer));
        assertTrue(contracts.accept(s, board, offer).contains("NO LONGER ON OFFER"));
    }

    @Test
    void theCompanyHoldsAtMostThreeContracts() {
        dock();
        ContractBoard board = contracts.board(s, SOL_MARKET);
        for (int i = 0; i < 3; i++) board.offers.add(terms(200 + i, "FEDERATION", CompanyRules.Type.BOUNTY, "X", 1, "SOL"));
        board.offers.add(terms(210, "FEDERATION", CompanyRules.Type.BOUNTY, "X", 1, "SOL"));
        for (int i = 0; i < 3; i++) contracts.accept(s, board, board.offers().get(board.offers().size() - 1));

        String status = contracts.accept(s, board, board.offers().get(0));

        assertEquals(3, contracts.held().size());
        assertTrue(status.contains("HOLDS 3 CONTRACTS"), status);
    }

    @Test
    void aDeliveryIsHandedOverInPartsAndPaidWhenDone() {
        dock();
        Contract c = hold(terms(1, "FEDERATION", CompanyRules.Type.DELIVERY, "EL_FE", 30, "SOL"));
        long credits = (long) s.credits;
        double standing = federation();
        TestGames.give(s.ship.inventory, "EL_FE", 20);

        String first = contracts.deliver(s, c);
        assertEquals(20, c.progress());
        assertTrue(first.endsWith("10 TO GO"), first);
        assertEquals(0, TestGames.count(s.ship.inventory, "EL_FE"));
        assertTrue(contracts.deliver(s, c).startsWith("NO "));

        TestGames.give(s.ship.inventory, "EL_FE", 15);
        assertTrue(contracts.deliver(s, c).startsWith("CONTRACT COMPLETE"));
        assertEquals(5, TestGames.count(s.ship.inventory, "EL_FE"));
        assertEquals(credits + 10_000, (long) s.credits);
        assertEquals(standing + 3.0, federation(), 1e-9);
        assertEquals(1, contracts.completed());
        assertTrue(contracts.held().isEmpty());
    }

    @Test
    void aDeliveryIsHandedOverOnlyAtItsStation() {
        Contract c = hold(terms(1, "FEDERATION", CompanyRules.Type.DELIVERY, "EL_FE", 5, "SOL"));
        s.ship.position.set(ContractStations.here(s, SOL_MARKET).position).add(500f, 0f, 0f);
        TestGames.give(s.ship.inventory, "EL_FE", 5);

        assertTrue(contracts.deliver(s, c).startsWith("APPROACH"));
        assertEquals(0, c.progress());
    }

    @Test
    void killsCountOnlyForTheRightFactionInTheContractsSystem() {
        Contract c = hold(terms(1, "FEDERATION", CompanyRules.Type.BOUNTY, "SCAVENGERS", 2, "SOL"));

        StoryEvents.raise(s, StoryEvent.HOSTILE_KILLED, "SCAVENGERS");
        StoryEvents.raise(s, StoryEvent.HOSTILE_KILLED, "SOMEONE_ELSE");
        assertEquals(1, c.progress());

        s.jumpToSystem(s.galaxyMap.findById("CENTAURI"));
        StoryEvents.raise(s, StoryEvent.HOSTILE_KILLED, "SCAVENGERS");
        assertEquals(1, c.progress());

        s.jumpToSystem(s.galaxyMap.findById("SOL"));
        StoryEvents.raise(s, StoryEvent.HOSTILE_KILLED, "SCAVENGERS");
        assertEquals(1, contracts.completed());
    }

    @Test
    void aSurveyCountsSitesIdentifiedInItsTargetSystem() {
        Contract c = hold(terms(1, "FEDERATION", CompanyRules.Type.SURVEY, "VEGA", 2, "SOL"));

        StoryEvents.raise(s, StoryEvent.SITE_FOUND, "WRECK");
        assertEquals(0, c.progress());

        s.jumpToSystem(s.galaxyMap.findById("VEGA"));
        StoryEvents.raise(s, StoryEvent.SITE_FOUND, "DEAD_STATION");
        StoryEvents.raise(s, StoryEvent.SITE_SALVAGED, "DEAD_STATION");
        assertEquals(1, c.progress());

        StoryEvents.raise(s, StoryEvent.SITE_FOUND, "ANOMALY");
        assertEquals(1, contracts.completed());
    }

    @Test
    void aSurveyAlsoCountsPlanetsAndMoonsSurveyed() {
        Contract c = hold(terms(1, "FEDERATION", CompanyRules.Type.SURVEY, "VEGA", 2, "SOL"));
        s.jumpToSystem(s.galaxyMap.findById("VEGA"));

        StoryEvents.raise(s, StoryEvent.BODY_SURVEYED, "MARGINAL");
        assertEquals(1, c.progress());

        StoryEvents.raise(s, StoryEvent.SITE_FOUND, "WRECK");
        assertEquals(1, contracts.completed());
    }

    @Test
    void aSalvageIsMetByHandingOverDataCores() {
        dock();
        Contract c = hold(terms(1, "INDEPENDENT", CompanyRules.Type.SALVAGE, "DATA_CORE", 2, "SOL"));
        TestGames.give(s.ship.inventory, "DATA_CORE", 2);

        assertTrue(contracts.deliver(s, c).startsWith("CONTRACT COMPLETE"));
        assertEquals(0, TestGames.count(s.ship.inventory, "DATA_CORE"));
        assertEquals(1, contracts.completed());
    }

    @Test
    void aDestroyedOutpostMeetsAnOutpostContract() {
        hold(terms(1, "INDEPENDENT", CompanyRules.Type.OUTPOST, "", 1, "SOL"));

        StoryEvents.raise(s, StoryEvent.OUTPOST_DESTROYED, "ANY");

        assertEquals(1, contracts.completed());
    }

    @Test
    void aFinishedStructureOfTheRightTypeInTheRightSystemMeetsAConstruction() {
        hold(terms(1, "FEDERATION", CompanyRules.Type.CONSTRUCTION, "STORAGE_DEPOT", 1, "SOL"));

        contracts.built(s, new PlayerStructure("a", "CENTAURI", StructureType.STORAGE_DEPOT, new Vector3f()));
        contracts.built(s, new PlayerStructure("b", "SOL", StructureType.ORBITAL_FACTORY, new Vector3f()));
        assertEquals(0, contracts.completed());

        contracts.built(s, new PlayerStructure("c", "SOL", StructureType.STORAGE_DEPOT, new Vector3f()));
        assertEquals(1, contracts.completed());
    }

    @Test
    void ledgerWarnsOnceAndTheContractFailsWhenTimeRunsOut() {
        Contract c = hold(terms(1, "FEDERATION", CompanyRules.Type.BOUNTY, "X", 3, "SOL"));
        double standing = federation();

        s.playClock.restore(c.deadline() - 5 * 60.0);
        contracts.update(s);
        assertTrue(c.warned());
        assertTrue(files().stream().anyMatch(f -> f.contains("vo_ledger_contract_expiring_")));

        s.playClock.restore(c.deadline());
        contracts.update(s);
        assertTrue(contracts.held().isEmpty());
        assertEquals(standing - s.company.rules.contracts().failStanding(), federation(), 1e-9);
        assertTrue(s.statusMsg.startsWith("CONTRACT FAILED"), s.statusMsg);
    }

    @Test
    void abandoningIsFailing() {
        Contract c = hold(terms(1, "FEDERATION", CompanyRules.Type.BOUNTY, "X", 3, "SOL"));
        double standing = federation();

        contracts.abandon(s, c);

        assertTrue(contracts.held().isEmpty());
        assertEquals(standing - s.company.rules.contracts().failStanding(), federation(), 1e-9);
        assertTrue(files().stream().anyMatch(f -> f.contains("vo_okafor_contract_failed_")));
    }

    @Test
    void anIndependentContractMovesNoStanding() {
        Contract c = hold(terms(1, "INDEPENDENT", CompanyRules.Type.BOUNTY, "X", 3, "SOL"));
        double standing = federation();

        contracts.abandon(s, c);

        assertEquals(standing, federation(), 1e-9);
    }

    @Test
    void oneOfferIsReplacedEachRefresh() {
        ContractBoard board = contracts.board(s, SOL_MARKET);
        List<ContractTerms> before = List.copyOf(board.offers());

        s.playClock.restore(s.company.rules.contracts().refreshMinutes() * 60.0 + 1.0);
        contracts.board(s, SOL_MARKET);

        assertFalse(board.offers().contains(before.get(0)));
        assertTrue(board.offers().containsAll(before.subList(1, before.size())));
    }

    private ContractTerms escortTerms() {
        String gate = Contract.GATE + s.starSystem.jumpGates.get(0).targetSystemId;
        return terms(7, "FEDERATION", CompanyRules.Type.ESCORT, gate, 2, "SOL");
    }

    @Test
    void anEscortContractsConvoySetsOutWhenTheShipIsAtItsStart() {
        hold(escortTerms());
        dock();

        s.combat.allies.convoys.update(s, 0.1f);

        assertEquals(1, s.combat.allies.convoys.running().size());
        Convoy convoy = s.combat.allies.convoys.running().get(0);
        assertEquals(7, convoy.contractId);
        assertEquals(2, convoy.freighters().size());
    }

    @Test
    void aConvoyThatArrivesPaysTheContract() {
        hold(escortTerms());
        dock();
        s.combat.allies.convoys.update(s, 0.1f);
        Convoy convoy = s.combat.allies.convoys.running().get(0);
        int before = s.credits;

        for (AlliedShip ship : convoy.freighters()) ship.position.set(convoy.to.position().get());
        s.combat.allies.convoys.update(s, 0.1f);

        assertTrue(contracts.held().isEmpty());
        assertEquals(1, contracts.completed());
        assertEquals(before + 10_000, s.credits);
    }

    @Test
    void halfAConvoyEarnsHalfThePay() {
        hold(escortTerms());
        int before = s.credits;

        contracts.escorted(s, 7, 1);

        assertEquals(before + 5_000, s.credits);
    }

    @Test
    void aConvoyLostEntirelyFailsTheContract() {
        hold(escortTerms());
        double standing = federation();

        contracts.escorted(s, 7, 0);

        assertTrue(contracts.held().isEmpty());
        assertEquals(0, contracts.completed());
        assertTrue(federation() < standing);
    }

    @Test
    void anEscortContractNamesItsGate() {
        String goal = Contract.goal(escortTerms());

        assertTrue(goal.startsWith("ESCORT 2 FREIGHTERS FROM "), goal);
        assertTrue(goal.endsWith(" GATE"), goal);
    }
}
