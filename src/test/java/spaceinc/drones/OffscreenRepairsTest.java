package spaceinc.drones;

import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.AutomationKit;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Repair drones keep mending what is damaged in a system the player has jumped out of. */
class OffscreenRepairsTest {
    private static final String AWAY = "ALDEBARAN";

    private GameState game;
    private Drone repairer;

    @BeforeEach
    void newGame() {
        game = AutomationKit.game();
        repairer = AutomationKit.drone(game, "REPAIR");
    }

    private void jump(String systemId) {
        game.jumpToSystem(game.galaxyMap.findById(systemId));
    }

    private boolean secondsUntil(int limit, BooleanSupplier done) {
        for (int i = 0; i < limit && !done.getAsBoolean(); i++) game.offscreenDrones.update(game, 1f);
        return done.getAsBoolean();
    }

    private Drone damagedMiner(String systemId) {
        Drone d = new Drone(game.nextDroneId++, DroneType.find("MINING"), systemId,
            new Vector3f(game.ship.position).add(20f, 0f, 0f));
        d.hitpoints.restore(0.0, 100.0);
        game.deployedDrones.add(d);
        return d;
    }

    @Test
    void anAwayRepairDroneMendsADamagedDroneInItsSystem() {
        Drone miner = damagedMiner("SOL");
        jump(AWAY);

        boolean mended = secondsUntil(600, () -> miner.hitpoints.hullDamage() <= 0.0);

        assertTrue(mended);
    }

    @Test
    void itMendsAnOfflineStructureBackOnline() {
        PlayerStructure ps = AutomationKit.structure(game, StructureType.STORAGE_DEPOT, 30f);
        ps.proto = false;
        ps.offline = true;
        ps.hitpoints.restore(0.0, 200.0);
        jump(AWAY);

        boolean online = secondsUntil(3600, () -> !ps.offline);

        assertTrue(online);
        assertEquals(0.0, ps.hitpoints.hullDamage());
    }

    @Test
    void itLeavesDronesInOtherSystemsAlone() {
        Drone elsewhere = damagedMiner("VEGA");
        jump(AWAY);

        secondsUntil(60, () -> false);

        assertEquals(100.0, elsewhere.hitpoints.hullDamage());
    }

    @Test
    void withNothingLeftToMendItWaits() {
        damagedMiner("SOL");
        jump(AWAY);
        secondsUntil(600, () -> repairer.state == Drone.State.REPAIRING);

        secondsUntil(600, () -> repairer.state == Drone.State.FOLLOW_SHIP);

        assertEquals(Drone.State.FOLLOW_SHIP, repairer.state);
        assertNotNull(repairer.offscreen);
    }

    @Test
    void aRecallingRepairDroneStaysPut() {
        repairer.state = Drone.State.RECALLING;
        jump(AWAY);

        assertNull(repairer.offscreen);
    }

    @Test
    void comingBackLeavesTheRepairDroneWhereItWas() {
        Vector3f was = new Vector3f(repairer.position);
        jump(AWAY);

        jump("SOL");

        assertNull(repairer.offscreen);
        assertEquals(was, repairer.position);
        assertFalse(repairer.isKnockedOut());
    }
}
