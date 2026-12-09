package spaceinc.economy;

import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarketCatalogTest {
    private static StarSystem.MarketStation station(boolean factory) {
        return TestGames.sol().starSystem.marketStations.stream().filter(st -> st.isFactory == factory)
            .findFirst().orElseThrow(() -> new AssertionError("No station, factory " + factory));
    }

    private static List<String> kinds(List<MarketCatalog.MarketListing> listings) {
        return listings.stream().map(m -> m.item.kind).distinct().sorted().toList();
    }

    @Test
    void anOrdinaryStationSellsDronesModsAndElements() {
        List<MarketCatalog.MarketListing> listings = MarketCatalog.listingsFor(station(false));

        assertEquals(List.of("DRONE", "ELEMENT", "MOD_PROPULSION", "MOD_SHIELD", "MOD_UTILITY", "MOD_WEAPON",
            "REFINERY_MOD", "SUBCOMPONENT"),
            kinds(listings));
        // A station sells the four parts of a storage depot and the repair kit; the rest it only buys.
        assertEquals(List.of("SUB_STRUCTURAL_BEAM", "SUB_WIRE_HARNESS", "SUB_DECK_PLATING", "SUB_HULL_PLATE", "SUB_REPAIR_KIT"),
            listings.stream().filter(m -> m.item.kind.equals("SUBCOMPONENT")).map(m -> m.item.id).toList());
        assertEquals(45, listings.stream().filter(m -> m.item.kind.equals("ELEMENT")).count());
        assertTrue(listings.stream().allMatch(m -> m.buyPrice > 0));
    }

    @Test
    void aFactoryStationSellsOnlyBlueprints() {
        assertEquals(List.of("BLUEPRINT"), kinds(MarketCatalog.listingsFor(station(true))));
    }

    @Test
    void withNoStationTheOrdinaryMarketIsListed() {
        assertEquals(ids(MarketCatalog.listingsFor(station(false))), ids(MarketCatalog.listingsFor(null)));
    }

    private static List<String> ids(List<MarketCatalog.MarketListing> listings) {
        return listings.stream().map(m -> m.item.id).toList();
    }

    @ParameterizedTest
    @CsvSource({"ORE_HEMATITE", "ORE_SPODUMENE", "EL_FE", "BP_HULL_PLATE"})
    void listingsAreFoundInEitherMarket(String id) {
        assertEquals(id, MarketCatalog.findById(id).item.id);
    }

    @Test
    void anUnlistedItemHasNoListing() {
        assertNull(MarketCatalog.findById("ORE_BAUXITE"));
        assertNull(MarketCatalog.findById("NOTHING"));
    }

    @ParameterizedTest
    @CsvSource({"ORE_HEMATITE, 28", "DRONE_MINING, 12000", "BP_HULL_PLATE, 180000", "ORE_BAUXITE, 20",
        "SUB_HULL_PLATE, 300"})
    void stationsPayTheListedPriceOrTheDefault(String id, int price) {
        assertEquals(price, MarketCatalog.sellPriceFor(id));
    }

    @Test
    void oreIsBoughtByStationsButNotSold() {
        MarketCatalog.MarketListing ore = MarketCatalog.findById("ORE_HEMATITE");

        assertEquals(0, ore.buyPrice);
        assertTrue(!ore.isForSale() && !MarketCatalog.listingsFor(null).contains(ore));
    }

    @Test
    void inFreePlayTheYardAlsoSellsMarkTwoBlueprints() {
        spaceinc.game.GameState story = TestGames.sol();
        spaceinc.game.GameState free = TestGames.sol();
        free.mode = spaceinc.game.GameMode.FREE_PLAY;

        List<String> yard = ids(MarketCatalog.listingsFor(free, station(true)));

        assertEquals(ids(MarketCatalog.listingsFor(station(true))), ids(MarketCatalog.listingsFor(story, station(true))));
        for (String bp : List.of("BP_PULSE_LASER_MK2", "BP_BEAM_LASER_MK2", "BP_AUTOCANNON_MK2", "BP_RAILGUN_MK2",
                "BP_MISSILE_POD_MK2", "BP_TORPEDO_BAY_MK2", "BP_SHIELD_GEN_MK2")) {
            assertTrue(yard.contains(bp), bp);
        }
        assertEquals(ids(MarketCatalog.listingsFor(station(false))), ids(MarketCatalog.listingsFor(free, station(false))));
    }
}
