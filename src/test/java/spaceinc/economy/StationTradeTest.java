package spaceinc.economy;

import spaceinc.config.ItemCatalog;
import spaceinc.config.StationRules;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Stations' owners and leanings: who refuses to trade, what pays more, what sells cheaper. */
class StationTradeTest {
    private static final StationRules RULES = StationRules.get();

    private static StarSystem.MarketStation station(GameState s, String id) {
        return s.starSystem.marketStations.stream().filter(st -> st.id.equals(id)).findFirst()
            .orElseThrow(() -> new AssertionError("No station " + id));
    }

    private static ShipInventory.ItemSpec item(String id) {
        return ItemCatalog.get().items.get(id);
    }

    @Test
    void aStationPaysMoreForWhatItWants() {
        double base = MarketCatalog.sellPriceFor("HOLDOUT_PRESERVES");

        assertTrue(RULES.wants("SOL_MARKET", item("HOLDOUT_PRESERVES")));
        assertEquals(base * RULES.leaning().wants(), MarketDemand.listed("SOL_MARKET", "HOLDOUT_PRESERVES"), 1e-9);
        assertEquals(base, MarketDemand.listed("CENTAURI_MARKET", "HOLDOUT_PRESERVES"), 1e-9);
    }

    @Test
    void aStationSellsWhatItHasCheaper() {
        GameState s = TestGames.sol();
        List<MarketCatalog.MarketListing> sol = MarketCatalog.listingsFor(station(s, "SOL_MARKET"));
        MarketCatalog.MarketListing weapon = sol.stream()
            .filter(m -> RULES.buyFactor("SOL_MARKET", m.item) < 1.0).findFirst().orElseThrow();

        MarketCatalog.MarketListing usual = MarketCatalog.findById(weapon.item.id);

        assertEquals(Math.round(usual.buyPrice * RULES.leaning().has()), weapon.buyPrice);
    }

    @Test
    void theLongTableSellsOnlyHoldoutGoods() {
        GameState s = TestGames.in("TAU_CETI");
        StarSystem.MarketStation table = station(s, "TAU_CETI_MARKET");

        Set<String> ids = MarketCatalog.listingsFor(table).stream().map(m -> m.item.id)
            .collect(java.util.stream.Collectors.toSet());

        assertEquals("THE LONG TABLE", table.name);
        assertEquals(Set.of("HOLDOUT_PRESERVES", "HOLDOUT_TOOLS", "FRONTIER_TEXTILES"), ids);
    }

    @Test
    void aStationWhoseOwnersAreHostileRefusesToTrade() {
        GameState s = TestGames.sol();
        StarSystem.MarketStation exchange = station(s, "SOL_MARKET");
        assertNull(StationTrade.refusal(s, exchange));

        s.story.reputation.adjust("FEDERATION", -200.0);

        String refusal = StationTrade.refusal(s, exchange);
        assertTrue(refusal.startsWith("EARTH HIGH EXCHANGE REFUSES TO TRADE"), refusal);
    }
}
