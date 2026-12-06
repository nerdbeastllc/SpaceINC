package spaceinc.structures;

import spaceinc.config.SettlementRules;
import spaceinc.game.GameMode;
import spaceinc.game.GameState;
import spaceinc.story.Mission;
import spaceinc.story.Missions;
import spaceinc.testsupport.TestGames;
import spaceinc.world.Bodies;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Founding a settlement: where it may go, what secures a world, what it costs and the landing. */
class SettlementsTest {
    private final GameState s = SettlementFixture.ready();
    private final Bodies.Body world = SettlementFixture.target(s);

    @Test
    void aSecuredWorldCanBeSettled() {
        assertNull(s.settlements.problem(s, world));
    }

    @Test
    void theCoreIsSettledAlready() {
        GameState sol = TestGames.sol();
        Bodies.Body mars = Bodies.find(sol.starSystem, "MARS");

        assertTrue(sol.settlements.problem(sol, mars).startsWith("THE CORE IS SETTLED ALREADY"));
    }

    @Test
    void theHoldoutsHomeIsNotOffered() {
        Bodies.Body home = Bodies.find(s.starSystem, "TAU CETI E");

        assertEquals("TAU CETI E IS ALREADY THE HOLDOUTS' HOME", s.settlements.problem(s, home));
    }

    @Test
    void aWorldNeedsAWorkingOutpost() {
        Outposts.on(s, "TAU_CETI", SettlementFixture.WORLD, StructureType.SURFACE_MINE).offline = true;

        assertEquals("NEEDS: A WORKING OUTPOST ON TAU CETI F", s.settlements.problem(s, world));
    }

    @Test
    void strangersCannotSettle() {
        SettlementFixture.standing(s, 0.0);

        assertEquals("NEEDS: FRIENDLY STANDING WITH THE HOLDOUTS", s.settlements.problem(s, world));
    }

    @Test
    void foundingNeedsACharterCompany() {
        SettlementFixture.rank(s, 2);

        assertTrue(s.settlements.problem(s, world).startsWith("SETTLEMENTS NEED COMPANY RANK 3"));
    }

    @Test
    void foundingNeedsTheFeeInTheHold() {
        s.credits = 10;

        assertTrue(s.settlements.problem(s, world).startsWith("FOUNDING NEEDS"));
    }

    @Test
    void foundingTakesTheFeeAndSendsColonists() {
        int credits = s.credits;
        int plates = Goods.count(s.ship.inventory, "SUB_HULL_PLATE");

        String said = s.settlements.found(s);

        assertTrue(said.startsWith("SETTLEMENT FOUNDED ON TAU CETI F"), said);
        assertEquals(credits - SettlementRules.get().found().credits(), s.credits);
        assertEquals(plates - SettlementRules.get().found().goods().get("SUB_HULL_PLATE"), Goods.count(s.ship.inventory, "SUB_HULL_PLATE"));
        assertEquals(1, s.settlements.landings().size());
        assertTrue(s.settlements.problem(s, world).startsWith("COLONISTS ARE ALREADY ON THEIR WAY"));
    }

    @Test
    void theColonyConvoySetsOutAfterItsWaitAndLands() {
        s.settlements.found(s);
        s.combat.allies.convoys.update(s, 0.1f);
        assertTrue(s.combat.allies.convoys.running().isEmpty());

        s.playClock.restore(s.playClock.seconds() + SettlementRules.get().found().waitSeconds() + 1.0);
        s.combat.allies.convoys.update(s, 0.1f);
        assertEquals(1, s.combat.allies.convoys.running().size());

        for (int i = 0; i < 400 && !s.combat.allies.convoys.running().isEmpty(); i++) s.combat.allies.convoys.update(s, 1f);

        PlayerStructure settled = Settlements.on(s, "TAU_CETI", SettlementFixture.WORLD);
        assertNotNull(settled);
        assertTrue(s.settlements.landings().isEmpty());
        assertEquals(SettlementRules.Level.SETTLEMENT, settled.settlement.level);
        assertEquals(SettlementRules.get().names().get(0), settled.settlement.name);
    }

    @Test
    void colonistsLostCostStandingAndFoundNothing() {
        s.settlements.found(s);
        double before = s.story.reputation.of(SettlementFixture.HOLDOUTS);

        s.settlements.landed(s, s.settlements.landings().get(0), 0);

        assertNull(Settlements.on(s, "TAU_CETI", SettlementFixture.WORLD));
        assertEquals(before - SettlementRules.get().found().lostStanding(), s.story.reputation.of(SettlementFixture.HOLDOUTS), 1e-6);
    }

    private int rankOnceSettled(GameMode mode, String... done) {
        s.mode = mode;
        Map<String, Mission.Saved> missions = new HashMap<>();
        for (String id : done) missions.put(id, new Mission.Saved(Mission.Status.DONE, 0, 0, -1.0));
        s.story.missions.restore(new Missions.Saved(missions, Map.of()));
        SettlementFixture.settled(s);

        s.company.update(s);
        s.playClock.restore(s.playClock.seconds() + 5.0);
        s.company.update(s);
        return s.company.ranking.rank();
    }

    @Test
    void inFreePlayTheFirstSettlementMakesAFrontierConcern() {
        assertEquals(4, rankOnceSettled(GameMode.FREE_PLAY));
    }

    @Test
    void inStoryTheFirstSettlementWaitsForSitePreparation() {
        assertEquals(3, rankOnceSettled(GameMode.STORY));
        assertTrue(s.company.ranking.ready(s, 4));
    }

    @Test
    void inStoryTheSettlementAndSitePreparationMakeAFrontierConcern() {
        assertEquals(4, rankOnceSettled(GameMode.STORY, "SITE_PREPARATION"));
    }

    @Test
    void aSettledWorldCannotBeSettledAgain() {
        SettlementFixture.settled(s);

        assertEquals("TAU CETI F ALREADY HAS A SETTLEMENT", s.settlements.problem(s, world));
    }
}
