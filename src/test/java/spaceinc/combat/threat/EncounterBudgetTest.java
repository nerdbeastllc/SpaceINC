package spaceinc.combat.threat;

import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.config.HostileRules;
import spaceinc.config.ThreatRules;
import spaceinc.game.Difficulty;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EncounterBudgetTest {
    private static final ThreatRules.TierThreat TIER_ONE = ThreatRules.get().tier(1);
    private static final EncounterBudget.Pressure QUIET = new EncounterBudget.Pressure(0.0, 0.0, 1.0);

    @Test
    void theRampIsFlatInTheCalmAndFullAfterItsHours() {
        assertEquals(0.0, EncounterBudget.ramp(30.0, 40.0, 6.0));
        assertEquals(0.5, EncounterBudget.ramp(40.0 + 180.0, 40.0, 6.0), 1e-9);
        assertEquals(1.0, EncounterBudget.ramp(40.0 + 360.0, 40.0, 6.0));
        assertEquals(1.0, EncounterBudget.ramp(5000.0, 40.0, 6.0));
    }

    @Test
    void anEarlyQuietEncounterIsSmall() {
        assertEquals(12.0, EncounterBudget.budget(TIER_ONE, QUIET, Difficulty.STANDARD), 1e-9);
    }

    @Test
    void timeHeatAndWealthEachMakeItBiggerUpToTheCap() {
        double quiet = EncounterBudget.budget(TIER_ONE, QUIET, Difficulty.STANDARD);
        assertTrue(EncounterBudget.budget(TIER_ONE, new EncounterBudget.Pressure(1.0, 0.0, 1.0), Difficulty.STANDARD) > quiet);
        assertTrue(EncounterBudget.budget(TIER_ONE, new EncounterBudget.Pressure(0.0, 50.0, 1.0), Difficulty.STANDARD) > quiet);
        assertTrue(EncounterBudget.budget(TIER_ONE, new EncounterBudget.Pressure(0.0, 0.0, 1.2), Difficulty.STANDARD) > quiet);

        EncounterBudget.Pressure most = new EncounterBudget.Pressure(1.0, 100.0, 1.5);
        assertEquals(TIER_ONE.cap(), EncounterBudget.budget(TIER_ONE, most, Difficulty.BRUTAL));
    }

    @Test
    void difficultyScalesTheBudget() {
        assertEquals(0.0, EncounterBudget.budget(TIER_ONE, QUIET, Difficulty.PEACEFUL));
        assertEquals(6.0, EncounterBudget.budget(TIER_ONE, QUIET, Difficulty.RELAXED), 1e-9);
    }

    @Test
    void aTierOneBudgetBuysOnlySkiffs() {
        HostileRules.Squad size = HostileRules.get().profile(1).squad();
        for (int i = 0; i < 20; i++) {
            List<String> squad = EncounterBudget.squad(TIER_ONE.cap(), size, new Random(i));
            assertTrue(squad.stream().allMatch(HostileSpawner.SKIFF::equals), squad.toString());
            assertTrue(squad.size() <= 4, squad.toString());
        }
    }

    @Test
    void aSmallBudgetStillBringsTheTiersLeast() {
        HostileRules.Squad size = new HostileRules.Squad(2, 6, 1);

        assertEquals(List.of(HostileSpawner.SKIFF, HostileSpawner.SKIFF), EncounterBudget.squad(5.0, size, new Random(1)));
    }

    @Test
    void aSquadSpendsNoMoreThanItsBudgetAndKeepsToItsRaiders() {
        HostileRules.Squad size = HostileRules.get().profile(3).squad();
        ThreatRules rules = ThreatRules.get();
        for (int i = 0; i < 20; i++) {
            List<String> squad = EncounterBudget.squad(120.0, size, new Random(i));
            int spent = squad.stream().mapToInt(h -> rules.hull(h).cost()).sum();
            assertTrue(spent <= 120 || squad.size() <= size.min(), squad.toString());
            assertTrue(Collections.frequency(squad, HostileSpawner.RAIDER) <= size.raiders(), squad.toString());
            assertTrue(squad.size() <= size.max());
        }
    }

    @Test
    void aRicherPlayerDrawsSomewhatBiggerEncounters() {
        GameState s = TestGames.sol();
        s.credits = 0;
        s.ship.inventory.items.clear();
        assertEquals(1.0, NetWorth.factor(s), 1e-3);

        s.credits = 9_000_000;
        assertEquals(1.25, NetWorth.factor(s), 0.01);

        s.credits = Integer.MAX_VALUE;
        assertEquals(ThreatRules.get().pacing().wealth().max(), NetWorth.factor(s), 1e-9);
    }
}
