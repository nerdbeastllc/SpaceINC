package spaceinc.combat.allies;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.config.ThreatRules;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.hud.PatrolContractButton;
import spaceinc.ui.hud.ThreatBanner;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FederationPatrolTest {
    private final GameState s = TestGames.sol();
    private final FederationPatrol patrol = s.combat.patrol;
    private final double response = ThreatRules.get().patrol().response().seconds();

    private Hostile raider() {
        Hostile h = HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, new Vector3f(s.ship.position).add(40f, 0f, 0f));
        h.doing = Hostile.Doing.CHASE;
        return h;
    }

    private void runFor(double seconds) {
        for (double t = 0.0; t < seconds; t += 0.1) patrol.update(s, 0.1f);
    }

    @Test
    void raidersInTheCoreCallAPatrol() {
        raider();

        patrol.update(s, 0.1f);

        assertEquals(response, patrol.arrivesIn(), 1e-9);
        assertTrue(s.statusMsg.startsWith("FEDERATION PATROL RESPONDING"), s.statusMsg);
        assertTrue(ThreatBanner.text(s).startsWith("FEDERATION PATROL ETA"));
    }

    @Test
    void thePatrolArrivesAndHuntsTheRaiders() {
        Hostile h = raider();

        runFor(response + 0.5);
        assertEquals(ThreatRules.get().patrol().response().ships(), patrol.ships().size());

        runFor(15.0);
        assertTrue(h.hitpoints.hullDamage() > 0.0);
        assertFalse(h.isProvoked());
    }

    @Test
    void aSightingCallsNoPatrol() {
        HostileBrainTest.hostile(s, 1, Hostile.Mode.SIGHTING, new Vector3f(s.ship.position).add(40f, 0f, 0f));

        runFor(response + 1.0);

        assertTrue(patrol.ships().isEmpty());
        assertTrue(patrol.arrivesIn() < 0.0);
    }

    @Test
    void theFrontierHasNoPatrols() {
        GameState frontier = TestGames.in("VEGA");
        HostileBrainTest.hostile(frontier, 2, Hostile.Mode.RAID, new Vector3f(frontier.ship.position).add(40f, 0f, 0f));

        frontier.combat.patrol.update(frontier, 0.1f);

        assertTrue(frontier.combat.patrol.arrivesIn() < 0.0);
    }

    @Test
    void withNoRaidersLeftThePatrolLeaves() {
        raider();
        runFor(response + 0.2);
        s.combat.hostiles.clear();

        runFor(30.0);

        assertTrue(patrol.ships().isEmpty());
    }

    @Test
    void aContractHalvesTheWaitForAWhile() {
        s.credits = 25_000;

        assertTrue(patrol.buyContract(s));

        assertEquals(5_000, s.credits);
        assertTrue(patrol.hasContract(s));
        assertEquals(response / 2.0, patrol.responseSeconds(s), 1e-9);
        s.playClock.restore(ThreatRules.get().patrol().contract().hours() * 3600.0 + 1.0);
        assertFalse(patrol.hasContract(s));
    }

    @Test
    void aContractMustBePaidFor() {
        s.credits = 100;

        assertFalse(patrol.buyContract(s));

        assertEquals(100, s.credits);
        assertFalse(patrol.hasContract(s));
    }

    @Test
    void theContractButtonSaysWhatItCostsThenWhatIsLeft() {
        assertEquals("PATROLS: 20000 CR", PatrolContractButton.label(s));
        s.credits = 25_000;
        patrol.buyContract(s);

        assertEquals("PATROLS 2X: 120 MIN", PatrolContractButton.label(s));
    }
}
