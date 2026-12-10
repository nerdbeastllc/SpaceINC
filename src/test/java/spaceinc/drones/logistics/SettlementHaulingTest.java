package spaceinc.drones.logistics;

import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.Settlement;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Logistics drones keep a settlement's upkeep in store, and empty outposts into a depot. */
class SettlementHaulingTest {
    private static final double LIMIT = 120.0;
    private static final String PLATES = "SUB_HULL_PLATE";
    private static final String ICES = "VOLATILE_ICES";
    private static final String IRON = LogisticsKit.IRON;

    private GameState game;

    @BeforeEach
    void newGame() {
        game = AutomationKit.game();
        AutomationKit.roomy(game.ship.inventory);
    }

    private PlayerStructure finished(StructureType type, float distance) {
        PlayerStructure ps = AutomationKit.structure(game, type, distance);
        ps.proto = false;
        return ps;
    }

    private PlayerStructure settlement() {
        PlayerStructure ps = finished(StructureType.SETTLEMENT, 20f);
        ps.settlement = new Settlement("HOLDFAST", false);
        return ps;
    }

    private Drone haulerFor(PlayerStructure ps) {
        Drone d = AutomationKit.drone(game, "LOGISTICS");
        game.fleet.select(List.of(d.id));
        LogisticsDroneController.assign(game, LogisticsKit.site(game, ps));
        game.fleet.clearSelection();
        return d;
    }

    @Test
    void settlementsAndDepotsCanBeServedButNotOutposts() {
        settlement();
        finished(StructureType.STORAGE_DEPOT, 40f);
        finished(StructureType.SURFACE_MINE, 60f);

        List<SupplySite.Role> served = SupplySites.served(game).stream().map(SupplySite::role).toList();

        assertTrue(served.containsAll(List.of(SupplySite.Role.SETTLEMENT, SupplySite.Role.DEPOT)));
        assertTrue(!served.contains(SupplySite.Role.OUTPOST));
    }

    @Test
    void aSettlementAsksForOneOfEachNeed() {
        PlayerStructure ps = settlement();

        List<String> wanted = game.logistics.requests(game, LogisticsKit.site(game, ps)).stream()
            .map(r -> r.itemId() + " " + r.target()).sorted().toList();

        assertEquals(List.of(PLATES + " 10", ICES + " 20"), wanted);
    }

    @Test
    void theUpkeepIsFetchedFromADepot() {
        PlayerStructure ps = settlement();
        PlayerStructure depot = finished(StructureType.STORAGE_DEPOT, 40f);
        TestGames.give(depot.inventory, PLATES, 30);
        TestGames.give(depot.inventory, ICES, 40);
        haulerFor(ps);

        assertTrue(AutomationKit.flyUntil(game, LIMIT,
            () -> TestGames.count(ps.inventory, PLATES) == 10 && TestGames.count(ps.inventory, ICES) == 20));
        assertEquals(20, TestGames.count(depot.inventory, PLATES));
    }

    @Test
    void aDepotEmptiesOutpostsButLeavesOtherStores() {
        PlayerStructure depot = finished(StructureType.STORAGE_DEPOT, 20f);
        PlayerStructure mine = finished(StructureType.SURFACE_MINE, 40f);
        PlayerStructure other = LogisticsKit.depot(game, 60f, 50, 0);
        TestGames.give(mine.inventory, IRON, 12);
        haulerFor(depot);

        assertTrue(AutomationKit.flyUntil(game, LIMIT, () -> TestGames.count(depot.inventory, IRON) == 12));
        assertAll(
            () -> assertEquals(0, TestGames.count(mine.inventory, IRON)),
            () -> assertEquals(50, TestGames.count(other.inventory, IRON)));
    }
}
