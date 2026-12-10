package spaceinc.drones.logistics;

import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A logistics drone keeps emptying outposts into its depot while the player is in another system. */
class OffscreenHaulingTest {
    private static final String AWAY = "ALDEBARAN";
    private static final String IRON = LogisticsKit.IRON;

    private GameState game;
    private PlayerStructure depot;
    private PlayerStructure mine;
    private Drone hauler;

    @BeforeEach
    void aDepotAndAMine() {
        game = AutomationKit.game();
        depot = finished(StructureType.STORAGE_DEPOT, 20f);
        mine = finished(StructureType.SURFACE_MINE, 60f);
        hauler = AutomationKit.drone(game, "LOGISTICS");
        game.fleet.select(List.of(hauler.id));
        LogisticsDroneController.assign(game, LogisticsKit.site(game, depot));
        game.fleet.clearSelection();
    }

    private PlayerStructure finished(StructureType type, float distance) {
        PlayerStructure ps = AutomationKit.structure(game, type, distance);
        ps.proto = false;
        return ps;
    }

    private void jump(String systemId) {
        game.jumpToSystem(game.galaxyMap.findById(systemId));
    }

    private boolean secondsUntil(int limit, BooleanSupplier done) {
        for (int i = 0; i < limit && !done.getAsBoolean(); i++) game.offscreenDrones.update(game, 1f);
        return done.getAsBoolean();
    }

    @Test
    void aHaulerLeftBehindStartsARound() {
        jump(AWAY);

        assertNotNull(hauler.offscreen);
    }

    @Test
    void itEmptiesTheMineIntoTheDepotWhileAway() {
        String home = hauler.systemId;
        jump(AWAY);
        TestGames.give(mine.inventory, IRON, 15);

        assertTrue(secondsUntil(120, () -> TestGames.count(depot.inventory, IRON) == 15));
        assertEquals(0, TestGames.count(mine.inventory, IRON));
        assertEquals(home, hauler.systemId);
    }

    @Test
    void itRejoinsBesideTheDepotOnReturn() {
        String home = hauler.systemId;
        jump(AWAY);
        secondsUntil(5, () -> false);

        jump(home);

        assertNull(hauler.offscreen);
        assertTrue(hauler.position.distance(depot.position) < 10f);
    }
}
