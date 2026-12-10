package spaceinc.economy;

import spaceinc.game.GameState;
import spaceinc.ship.ShipTanks;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A finished base station sells oxygen, hydrogen and xenon in packs at core prices. */
class StationSuppliesTest {
    private GameState game;
    private PlayerStructure base;

    @BeforeEach
    void build() {
        TestSandbox.empty();
        game = TestGames.sol();
        base = ScreenScenes.structure(game, StructureType.PLAYER_STATION, true);
        game.credits = 10_000;
    }

    @Test
    void aPackCostsTheCoreListPrice() {
        assertEquals(10, StationSupplies.packUnits(ShipTanks.Tank.OXYGEN));
        assertEquals(MarketCatalog.findById("EL_O").buyPrice * 10, StationSupplies.packPrice(ShipTanks.Tank.OXYGEN));
    }

    @Test
    void buyingLoadsThePackIntoTheHold() {
        int before = TestGames.count(game.ship.inventory, "EL_XE");
        int price = StationSupplies.packPrice(ShipTanks.Tank.XENON);

        StationSupplies.buy(game, base, ShipTanks.Tank.XENON);

        assertEquals(before + 2, TestGames.count(game.ship.inventory, "EL_XE"));
        assertEquals(10_000 - price, game.credits);
        assertTrue(game.statusMsg.startsWith("BOUGHT 2X"), game.statusMsg);
    }

    @Test
    void tooFarAwayNothingIsSold() {
        game.ship.position.set(ScreenScenes.EMPTY_SPACE);

        StationSupplies.buy(game, base, ShipTanks.Tank.OXYGEN);

        assertEquals(10_000, game.credits);
        assertEquals("APPROACH <= 22 KM TO LOAD SUPPLIES", game.statusMsg);
    }

    @Test
    void anOfflineStationSellsNothing() {
        base.offline = true;

        StationSupplies.buy(game, base, ShipTanks.Tank.OXYGEN);

        assertEquals(10_000, game.credits);
        assertEquals("PLAYER BASE STATION IS NOT WORKING", game.statusMsg);
    }

    @Test
    void withoutTheCreditsNothingIsSold() {
        game.credits = 1;

        StationSupplies.buy(game, base, ShipTanks.Tank.HYDROGEN);

        assertEquals(1, game.credits);
        assertTrue(game.statusMsg.startsWith("INSUFFICIENT CREDITS"), game.statusMsg);
    }

    @Test
    void onlyAFinishedBaseStationSells() {
        assertTrue(StationSupplies.sells(base));
        assertFalse(StationSupplies.sells(ScreenScenes.structure(game, StructureType.STORAGE_DEPOT, true)));
        assertFalse(StationSupplies.sells(ScreenScenes.structure(game, StructureType.PLAYER_STATION, false)));
    }
}
