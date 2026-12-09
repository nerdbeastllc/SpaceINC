package spaceinc.drones;

import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Builder drones keep building in a system the player has jumped out of. */
class OffscreenBuildingTest {
    private static final String AWAY = "ALDEBARAN";
    private static final String BEAM = "SUB_STRUCTURAL_BEAM";

    private GameState game;
    private PlayerStructure depot;
    private StarSystem.MarketStation station;
    private Drone builder;

    @BeforeEach
    void newGame() {
        game = AutomationKit.game();
        AutomationKit.roomy(game.ship.inventory);
        depot = AutomationKit.structure(game, StructureType.STORAGE_DEPOT, 30f);
        station = AutomationKit.market(game);
        builder = AutomationKit.drone(game, "BUILDER");
    }

    private void jump(String systemId) {
        game.jumpToSystem(game.galaxyMap.findById(systemId));
    }

    private boolean secondsUntil(int limit, BooleanSupplier done) {
        for (int i = 0; i < limit && !done.getAsBoolean(); i++) game.offscreenDrones.update(game, 1f);
        return done.getAsBoolean();
    }

    /** Delivers all of the depot's cost except this many beams, which the builder carries. */
    private void builderCarriesTheLast(int beams) {
        depot.type.cost.forEach((id, n) -> depot.deliver(id, id.equals(BEAM) ? n - beams : n));
        builder.itemCargo.put(BEAM, beams);
        BuilderDroneController.assignBuildTarget(game, depot);
    }

    /** Puts every part the depot still needs into the station's hangar. */
    private void stockTheStation() {
        depot.type.cost.keySet().forEach(id -> TestGames.give(game.getHangarFor(station), id, depot.remainingFor(id)));
    }

    @Test
    void aBuilderCarryingTheLastPartsFinishesTheStructure() {
        builderCarriesTheLast(2);
        jump(AWAY);

        boolean built = secondsUntil(600, () -> !depot.proto);

        assertTrue(built);
        assertEquals(Drone.State.FOLLOW_SHIP, builder.state);
        assertNull(builder.offscreen);
        assertEquals(depot.type.displayName + " CONSTRUCTION COMPLETE!", game.statusMsg);
    }

    @Test
    void aBuilderFetchesPartsFromAStationInItsSystem() {
        stockTheStation();
        BuilderDroneController.assignBuildTarget(game, depot);
        jump(AWAY);

        boolean built = secondsUntil(36_000, () -> !depot.proto);

        assertTrue(built);
        assertEquals(0, TestGames.count(game.getHangarFor(station), BEAM));
    }

    @Test
    void withNoPartsToFetchItWaitsAtTheStation() {
        BuilderDroneController.assignBuildTarget(game, depot);
        jump(AWAY);

        secondsUntil(600, () -> false);

        assertEquals(Drone.State.TRANSIT_TO_SUPPLY, builder.state);
        assertTrue(depot.proto);
        assertNotNull(builder.offscreen);
    }

    @Test
    void aBuilderWhoseStructureIsGoneStopsWork() {
        builderCarriesTheLast(2);
        jump(AWAY);
        game.playerStructures.remove(depot);

        game.offscreenDrones.update(game, 1f);

        assertFalse(builder.hasJob());
        assertNull(builder.offscreen);
    }

    @Test
    void comingBackPutsABuildingDroneBesideItsStructure() {
        builderCarriesTheLast(3);
        jump(AWAY);
        secondsUntil(600, () -> builder.state == Drone.State.ORBIT_BUILDING);

        jump("SOL");

        assertNull(builder.offscreen);
        assertEquals(BuilderDroneController.arriveRadius(depot), builder.position.distance(depot.position), 0.01f);
    }

    @Test
    void aBuilderComingBackFromTheStationIsPartWayThere() {
        stockTheStation();
        BuilderDroneController.assignBuildTarget(game, depot);
        jump(AWAY);
        secondsUntil(36_000, () -> builder.state == Drone.State.TRANSIT_TO_TARGET);
        game.offscreenDrones.update(game, 1f);

        jump("SOL");

        float trip = depot.position.distance(AutomationKit.market(game).position);
        assertTrue(builder.position.distance(depot.position) < trip);
        assertTrue(builder.position.distance(AutomationKit.market(game).position) < trip);
    }
}
