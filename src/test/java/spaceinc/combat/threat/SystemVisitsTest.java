package spaceinc.combat.threat;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.game.Difficulty;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SystemVisitsTest {
    private static GameState game(String systemId) {
        GameState s = TestGames.in(systemId);
        s.settings.setDifficulty(Difficulty.STANDARD);
        return s;
    }

    @Test
    void arrivingInSolSoonAfterAVisitWaitsOutSolsShortestWait() {
        GameState s = game("SOL");
        s.combat.threat.visits.note("SOL", 1000.0);
        s.playClock.restore(1100.0);

        s.combat.threat.arrive(s);

        assertEquals(1000.0 + 20.0 * 60.0, s.combat.threat.nextEncounterAt, 1e-6);
    }

    @Test
    void anOldVisitLeavesTheUsualArrivalWait() {
        GameState s = game("SOL");
        s.combat.threat.visits.note("SOL", 1000.0);
        s.playClock.restore(5000.0);

        s.combat.threat.arrive(s);

        assertEquals(5000.0 + ThreatDirector.ARRIVAL_SECONDS, s.combat.threat.nextEncounterAt, 1e-6);
    }

    @Test
    void aVisitElsewhereDoesNotDelayThisSystem() {
        GameState s = game("SOL");
        s.combat.threat.visits.note("CENTAURI", 1000.0);
        s.playClock.restore(1100.0);

        s.combat.threat.arrive(s);

        assertEquals(1100.0 + ThreatDirector.ARRIVAL_SECONDS, s.combat.threat.nextEncounterAt, 1e-6);
    }

    @Test
    void theEndOfAFightCountsAsAVisit() {
        GameState s = game("SOL");
        s.playClock.restore(600.0);
        HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, new Vector3f());
        s.combat.threat.update(s, 0.1);

        s.combat.hostiles.clear();
        s.combat.threat.update(s, 0.1);

        assertEquals(600.0, s.combat.threat.visits.all().get("SOL"), 1e-6);
    }

    @Test
    void aLaterVisitIsKeptOverAnEarlierOne() {
        SystemVisits visits = new SystemVisits();

        visits.note("SOL", 900.0);
        visits.note("SOL", 300.0);

        assertEquals(900.0, visits.all().get("SOL"), 1e-6);
    }
}
