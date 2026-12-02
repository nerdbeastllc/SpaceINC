package spaceinc.combat.hostiles;

import spaceinc.combat.threat.EncounterBudget;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HostileSquadsTest {
    private final GameState s = TestGames.sol();
    private final HostileRules.Faction voidFaction = HostileRules.get().faction("VOID");

    private int squadOf(int tier, double budget) {
        HostileSpawner.Party party = new HostileSpawner.Party(voidFaction, List.of("GUNBOAT", "GUNBOAT"), Hostile.Mode.RAID, budget);
        int id = s.combat.hostiles.squads.open(party, tier);
        HostileSpawner.join(s, party, FrontierTestShips.fromShip(s, 100f), id);
        return id;
    }

    @Test
    void aLawlessSquadThatLosesHalfCallsOneMoreWave() {
        int id = squadOf(HostileSquads.REINFORCING_TIER, 200.0);

        s.combat.hostiles.squads.reinforce(s, Map.of(id, 1));
        int afterHelp = s.combat.hostiles.all().size();
        s.combat.hostiles.squads.reinforce(s, Map.of(id, 1));

        assertTrue(afterHelp > 2, "reinforcements should come: " + afterHelp);
        assertEquals(afterHelp, s.combat.hostiles.all().size());
        assertTrue(s.combat.hostiles.squads.get(id).helped);
        assertTrue(s.statusMsg.contains("REINFORCEMENTS"), s.statusMsg);
        assertTrue(s.combat.hostiles.all().stream().allMatch(h -> h.squad == id && h.faction == voidFaction));
    }

    @Test
    void aSquadThatHasLostLittleCallsNoHelp() {
        int id = squadOf(HostileSquads.REINFORCING_TIER, 200.0);

        s.combat.hostiles.squads.reinforce(s, Map.of(id, 2));

        assertEquals(2, s.combat.hostiles.all().size());
        assertFalse(s.combat.hostiles.squads.get(id).helped);
    }

    @Test
    void squadsBelowTheLawlessTierCallNoHelp() {
        int id = squadOf(HostileSquads.REINFORCING_TIER - 1, 200.0);

        s.combat.hostiles.squads.reinforce(s, Map.of(id, 1));

        assertEquals(2, s.combat.hostiles.all().size());
        assertFalse(s.combat.hostiles.squads.get(id).callsHelp);
    }

    @Test
    void theLeaderIsTheFirstShipStillFighting() {
        int id = squadOf(1, 0.0);
        Hostile first = s.combat.hostiles.all().get(0);
        Hostile second = s.combat.hostiles.all().get(1);

        assertEquals(first, s.combat.hostiles.leader(id));
        first.doing = Hostile.Doing.FLEE;
        assertEquals(second, s.combat.hostiles.leader(id));
        assertEquals(null, s.combat.hostiles.leader(id + 1));
    }

    @Test
    void aFactionSquadIsBoughtFromItsOwnHulls() {
        HostileRules.Squad size = HostileRules.get().profile(5).squad();
        for (int seed = 0; seed < 30; seed++) {
            List<String> squad = EncounterBudget.squad(500.0, size, voidFaction, new java.util.Random(seed));

            assertTrue(squad.size() >= size.min() && squad.size() <= size.max(), squad.toString());
            assertTrue(voidFaction.hulls().containsAll(squad), squad.toString());
            assertTrue(squad.stream().allMatch(h -> HostileRules.get().hull(h).role().isBought()), squad.toString());
        }
    }

    @Test
    void theScavengersBuyAsBefore() {
        HostileRules.Squad size = HostileRules.get().profile(2).squad();
        HostileRules.Faction scavengers = HostileRules.get().firstFaction();
        for (int seed = 0; seed < 30; seed++) {
            assertEquals(EncounterBudget.squad(90.0, size, new java.util.Random(seed)),
                EncounterBudget.squad(90.0, size, scavengers, new java.util.Random(seed)));
        }
    }
}
