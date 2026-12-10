package spaceinc.ship;

import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** CALL FOR TOW: half the credits, the cargo kept, and it has to be asked for twice. */
class TowCallTest {
    private GameState game;

    @BeforeEach
    void farFromAStation() {
        game = TestGames.sol();
        game.credits = 8_000;
        game.ship.position.set(5_000f, 0f, 5_000f);
        game.ship.tanks.setLevel(ShipTanks.Tank.HYDROGEN, 0.2);
        TestGames.give(game.ship.inventory, "ORE_HEMATITE", 30);
    }

    private int hematite() {
        return game.ship.inventory.items.stream().filter(i -> i.id.equals("ORE_HEMATITE")).mapToInt(i -> i.count).sum();
    }

    @Test
    void theFirstClickOnlyAsksAndNamesThePrice() {
        TowCall.ask(game);

        assertEquals("CALL FOR TOW: 4000 CR, CARGO KEPT. CLICK AGAIN TO CONFIRM", game.statusMsg);
        assertEquals(8_000, game.credits);
        assertEquals(5_000f, game.ship.position.x);
    }

    @Test
    void theSecondClickTowsForHalfTheCreditsAndKeepsTheCargo() {
        int before = hematite();
        TowCall.ask(game);
        TowCall.ask(game);

        assertEquals(4_000, game.credits);
        assertEquals(before, hematite());
        assertTrue(game.ship.tanks.isFull(ShipTanks.Tank.HYDROGEN));
        assertNotNull(game.activeStation);
        assertTrue(game.ship.position.distance(game.activeStation.position) < game.activeStation.radius + 20f);
        assertTrue(game.statusMsg.endsWith("YOUR CARGO IS STILL ABOARD"), game.statusMsg);
    }

    @Test
    void aSecondClickTooLateOnlyAsksAgain() {
        TowCall.ask(game);
        game.playClock.restore(game.playClock.seconds() + TowCall.CONFIRM_SECONDS + 1.0);
        TowCall.ask(game);

        assertEquals(8_000, game.credits);
        assertTrue(game.statusMsg.endsWith("CLICK AGAIN TO CONFIRM"), game.statusMsg);
    }

    @Test
    void aShipAlreadyInTroubleCannotCallOne() {
        game.peril = Peril.STRANDED;

        TowCall.ask(game);

        assertEquals("THE SHIP CANNOT CALL A TOW NOW", game.statusMsg);
        assertEquals(8_000, game.credits);
    }
}
