package spaceinc.economy;

import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A storage depot can be built from parts any trade exchange sells, with no blueprint. */
class FirstStructurePartsTest {
    private static StarSystem.MarketStation exchange() {
        return TestGames.sol().starSystem.marketStations.stream().filter(st -> !st.isFactory).findFirst().orElseThrow();
    }

    private static int buyPrice(String id) {
        return MarketCatalog.listingsFor(exchange()).stream().filter(m -> m.item.id.equals(id))
            .mapToInt(m -> m.buyPrice).findFirst().orElse(0);
    }

    @Test
    void everyPartOfADepotIsForSale() {
        for (String part : StructureType.STORAGE_DEPOT.cost.keySet()) {
            assertTrue(buyPrice(part) > 0, part);
        }
    }

    @Test
    void theDepotsPartsCostAboutFiftyFiveThousand() {
        int total = 0;
        for (Map.Entry<String, Integer> part : StructureType.STORAGE_DEPOT.cost.entrySet()) {
            total += buyPrice(part.getKey()) * part.getValue();
        }

        assertEquals(55_000, total, 1_000);
    }

    @Test
    void aPartIsDearerToBuyThanAStationPaysForIt() {
        for (String part : StructureType.STORAGE_DEPOT.cost.keySet()) {
            MarketCatalog.MarketListing listing = MarketCatalog.findById(part);
            assertTrue(listing.buyPrice > listing.sellPrice * 1.7, part);
        }
    }

    @Test
    void partsOfBetterStructuresStillNeedAFactory() {
        assertEquals(0, buyPrice("SUB_COMPUTER_CORE"));
        assertEquals(0, buyPrice("SUB_POWER_CONDUIT"));
    }
}
