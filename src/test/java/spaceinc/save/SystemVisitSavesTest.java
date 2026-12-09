package spaceinc.save;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;
import spaceinc.proto.CombatState;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SystemVisitSavesTest {
    @Test
    void visitsGoIntoTheSaveAndBack() {
        GameState s = TestGames.sol();
        s.combat.threat.visits.note("VEGA", 500.0);
        CombatState saved = HostileSaves.addTo(CombatState.newBuilder(), s.combat).build();

        GameState loaded = TestGames.sol();
        HostileSaves.restore(loaded, saved);

        assertEquals(500.0, loaded.combat.threat.visits.all().get("VEGA"), 1e-6);
    }

    @Test
    void anOlderSaveHasNoVisits() {
        GameState loaded = TestGames.sol();
        loaded.combat.threat.visits.note("SOL", 100.0);

        HostileSaves.restore(loaded, CombatState.newBuilder().setThreat(spaceinc.proto.ThreatState.getDefaultInstance()).build());

        assertTrue(loaded.combat.threat.visits.all().isEmpty());
    }
}
