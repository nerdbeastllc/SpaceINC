package spaceinc.combat;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainingHulkTest {
    private final GameState sol = TestGames.sol();
    private final TrainingHulk hulk = sol.combat.hulk;

    private void destroy() {
        hulk.hitpoints().restore(TrainingHulk.CAPACITY.shield(), TrainingHulk.CAPACITY.hull());
    }

    @Test
    void theHulkDriftsBesideTheSolExchange() {
        hulk.update(sol, 0.1f);
        StarSystem.MarketStation station = TrainingHulk.station(sol);

        assertNotNull(station);
        assertTrue(hulk.isPresent(sol));
        float gap = hulk.position().distance(station.position);
        assertTrue(gap > TrainingHulk.STATION_GAP - TrainingHulk.DRIFT_RADIUS - 1f, "gap " + gap);
    }

    @Test
    void itIsOnlyInSol() {
        GameState elsewhere = TestGames.in("CENTAURI");

        assertFalse(elsewhere.combat.hulk.isPresent(elsewhere));
    }

    @Test
    void itMovesAndKnowsItsSpeed() {
        hulk.update(sol, 0.1f);
        hulk.update(sol, 0.1f);

        assertTrue(hulk.velocity().length() > 0f);
    }

    @Test
    void itsDestructionIsReportedOnce() {
        hulk.update(sol, 0.1f);
        destroy();

        assertTrue(hulk.takeDestruction());
        assertFalse(hulk.takeDestruction());
        assertFalse(hulk.isPresent(sol));
    }

    @Test
    void aNewHulkComesAfterTheWait() {
        hulk.update(sol, 0.1f);
        destroy();
        hulk.takeDestruction();

        hulk.update(sol, (float) TrainingHulk.RESPAWN_SECONDS + 1f);

        assertTrue(hulk.isPresent(sol));
        assertEquals(0.0, hulk.hitpoints().hullDamage());
    }

    @Test
    void aHulkNotYetWreckedWaitsForItsWreck() {
        hulk.update(sol, 0.1f);
        destroy();

        hulk.update(sol, (float) TrainingHulk.RESPAWN_SECONDS + 1f);

        assertTrue(hulk.takeDestruction());
    }

    @Test
    void itsShieldRecharges() {
        hulk.update(sol, 0.1f);
        hulk.hitpoints().restore(100.0, 0.0);

        hulk.update(sol, 10f);

        assertTrue(hulk.hitpoints().shieldDamage() < 100.0);
    }
}
