package spaceinc.economy;

import spaceinc.config.ItemCatalog;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarketSalesTest {
    private GameState game;
    private ShipInventory hangar;

    @BeforeEach
    void atAStationWithNoCargoAnywhere() {
        game = TestGames.sol();
        game.activeStation = game.starSystem.marketStations.get(0);
        hangar = game.getHangarFor(game.activeStation);
        game.ship.inventory.items.clear();
        game.credits = 100;
    }

    private ShipInventory.CargoItem stored(String id, int count) {
        TestGames.give(hangar, id, count);
        return hangar.items.stream().filter(i -> i.id.equals(id)).findFirst().orElseThrow();
    }

    private void sell(ShipInventory.CargoItem item, int wanted) {
        MarketSales.sell(game, hangar, item, wanted);
    }

    private void deploy(String droneKey, String systemId) {
        game.deployedDrones.add(new Drone(game.nextDroneId++, DroneType.find(droneKey), systemId, new Vector3f()));
    }

    @Test
    void sellingPaysCreditsAndTakesTheUnits() {
        sell(stored("EL_FE", 10), 4);

        int price = new MarketDemand(ItemCatalog.get().economy.demand()).sell("X", "EL_FE", 4);
        assertEquals(100 + price, game.credits);
        assertEquals(6, TestGames.count(hangar, "EL_FE"));
        assertEquals("SOLD 4X IRON FOR " + price + " CR", game.statusMsg);
    }

    @Test
    void noMoreIsSoldThanTheStackHolds() {
        sell(stored("EL_FE", 3), 50);

        assertTrue(hangar.items.isEmpty());
        assertTrue(game.statusMsg.startsWith("SOLD 3X IRON"), game.statusMsg);
    }

    @Test
    void theStationPaysLessAfterwards() {
        sell(stored("EL_IR", 10), 10);

        assertTrue(game.marketDemand.priceShare(game.activeStation.id, "EL_IR") < 1.0);
    }

    @Test
    void theLastMiningDroneCannotBeSold() {
        sell(stored("DRONE_MINING", 1), 1);

        assertEquals(100, game.credits);
        assertEquals(1, TestGames.count(hangar, "DRONE_MINING"));
        assertEquals("CANNOT SELL YOUR LAST MINING DRONE", game.statusMsg);
        assertTrue(game.marketDemand.snapshot().isEmpty());
    }

    @Test
    void sellingEveryMiningDroneKeepsOneBack() {
        sell(stored("DRONE_MINING", 3), 3);

        assertEquals(1, TestGames.count(hangar, "DRONE_MINING"));
        assertTrue(game.statusMsg.startsWith("SOLD 2X MINING DRONE FOR "), game.statusMsg);
        assertTrue(game.statusMsg.endsWith(" CR. KEPT YOUR LAST MINING DRONE"), game.statusMsg);
    }

    /** A second mining drone anywhere the player owns one frees the first to be sold. */
    @ParameterizedTest
    @ValueSource(strings = {"ship", "otherHangar", "structure", "deployedHere", "deployedElsewhere"})
    void aMiningDroneOwnedElsewhereCounts(String where) {
        ShipInventory.CargoItem drone = stored("DRONE_MINING", 1);
        switch (where) {
            case "ship" -> TestGames.give(game.ship.inventory, "DRONE_MINING", 1);
            case "otherHangar" -> TestGames.give(
                game.getHangarFor(game.starSystem.marketStations.get(1)), "DRONE_MINING", 1);
            case "structure" -> addStructureWithDrone();
            case "deployedHere" -> deploy("MINING", "SOL");
            default -> deploy("MINING", "SIRIUS");
        }

        sell(drone, 1);

        assertEquals(List.of(), hangar.items);
        assertTrue(game.credits > 100);
    }

    private void addStructureWithDrone() {
        PlayerStructure depot = new PlayerStructure("P1", "SOL", StructureType.STORAGE_DEPOT, new Vector3f());
        TestGames.give(depot.inventory, "DRONE_MINING", 1);
        game.playerStructures.add(depot);
    }

    @Test
    void dronesThatCannotMineDoNotCountAsMiningDrones() {
        deploy("COMBAT", "SOL");
        TestGames.give(game.ship.inventory, "DRONE_BUILDER", 2);

        sell(stored("DRONE_MINING", 1), 1);

        assertEquals(1, TestGames.count(hangar, "DRONE_MINING"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"DRONE_COMBAT", "DRONE_BUILDER"})
    void otherDronesCanAllBeSold(String drone) {
        sell(stored(drone, 1), 1);

        assertTrue(hangar.items.isEmpty());
        assertTrue(game.credits > 100);
    }
}
