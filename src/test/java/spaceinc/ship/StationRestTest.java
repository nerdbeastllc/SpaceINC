package spaceinc.ship;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The oxygen tank does not drain while the player trades at a station they are close to. */
class StationRestTest {
    private GameState game;
    private StarSystem.MarketStation station;

    @BeforeEach
    void beside() {
        game = TestGames.sol();
        station = game.starSystem.marketStations.get(0);
        game.ship.position.set(station.position);
        game.activeStation = station;
        game.ship.tanks.setLevel(ShipTanks.Tank.OXYGEN, 0.5);
    }

    private double oxygenAfter(float seconds) {
        SurvivalController.update(game, seconds);
        return game.ship.tanks.level(ShipTanks.Tank.OXYGEN);
    }

    @Test
    void theMarketOpenNearbyHoldsTheOxygen() {
        game.marketMode = "BUY";

        assertTrue(StationRest.isResting(game));
        assertEquals(0.5, oxygenAfter(20f));
    }

    @Test
    void theRefineryAndTheHangarCountToo() {
        game.refineryOpen = true;
        assertTrue(StationRest.isResting(game));

        game.refineryOpen = false;
        game.stationHangarOpen = true;
        assertTrue(StationRest.isResting(game));
    }

    @Test
    void withNoStationWindowOpenTheOxygenDrains() {
        assertFalse(StationRest.isResting(game));
        assertTrue(oxygenAfter(20f) < 0.5);
    }

    @Test
    void aWindowLeftOpenOutOfRangeDoesNotHoldIt() {
        game.marketMode = "SELL";
        game.ship.position.add(500f, 0f, 0f);

        assertFalse(StationRest.isResting(game));
        assertTrue(oxygenAfter(20f) < 0.5);
    }
}
