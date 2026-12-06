package spaceinc.economy;

import spaceinc.config.ItemCatalog;
import spaceinc.config.StationRules;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.world.StarSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The station market, listed under "market" in config/items.yaml.
 */
public final class MarketCatalog {

    public static class MarketListing {
        public final ShipInventory.ItemSpec item;
        /** 0 when stations buy the item but do not sell it. */
        public final int buyPrice;
        /** The price a station pays before demand lowers it. */
        public final int sellPrice;

        public MarketListing(ShipInventory.ItemSpec item, int buyPrice, int sellPrice) {
            this.item = item;
            this.buyPrice = buyPrice;
            this.sellPrice = sellPrice;
        }

        public boolean isForSale() {
            return buyPrice > 0;
        }
    }

    private static final List<MarketListing> FOR_SALE = forSale(ItemCatalog.get().market);
    private static final List<MarketListing> FACTORY_FOR_SALE = forSale(ItemCatalog.get().factoryMarket);
    private static final List<MarketListing> FREE_PLAY_FACTORY_FOR_SALE = forSale(ItemCatalog.get().freePlayFactoryMarket);

    private static final Map<String, List<MarketListing>> BY_STATION = new ConcurrentHashMap<>();

    /** What a station offers on its BUY terminal in this game: a fabrication yard sells more in FREE PLAY. */
    public static List<MarketListing> listingsFor(GameState s, StarSystem.MarketStation st) {
        List<MarketListing> usual = listingsFor(st);
        if (s.mode.hasStory() || st == null || !st.isFactory) return usual;
        List<MarketListing> all = new ArrayList<>(usual);
        all.addAll(FREE_PLAY_FACTORY_FOR_SALE);
        return List.copyOf(all);
    }

    /** What a station offers on its BUY terminal, at its own prices, as in STORY. */
    public static List<MarketListing> listingsFor(StarSystem.MarketStation st) {
        List<MarketListing> base = (st != null && st.isFactory) ? FACTORY_FOR_SALE : FOR_SALE;
        if (st == null || StationRules.get().station(st.id) == null) return base;
        return BY_STATION.computeIfAbsent(st.id, id -> stationListings(StationRules.get().station(id), base));
    }

    /** A station's own extra items, then the usual ones unless it sells only its own, priced by its leaning. */
    private static List<MarketListing> stationListings(StationRules.Station st, List<MarketListing> base) {
        List<MarketListing> listings = new ArrayList<>();
        st.sells().forEach((id, price) -> {
            ShipInventory.ItemSpec item = ItemCatalog.get().items.get(id);
            listings.add(new MarketListing(item, price, sellPriceFor(id)));
        });
        if (!st.sellsOnly()) {
            for (MarketListing m : base) {
                double factor = StationRules.get().buyFactor(st.id(), m.item);
                listings.add(new MarketListing(m.item, (int) Math.round(m.buyPrice * factor), m.sellPrice));
            }
        }
        return List.copyOf(listings);
    }

    public static MarketListing findById(String id) {
        MarketListing listing = findIn(ItemCatalog.get().market, id);
        return (listing != null) ? listing : findIn(ItemCatalog.get().factoryMarket, id);
    }

    /** Listed credits paid per unit, including items the market does not list. */
    public static int sellPriceFor(String id) {
        MarketListing listing = findById(id);
        return (listing != null) ? listing.sellPrice : ItemCatalog.get().defaultSellPrice;
    }

    private static List<MarketListing> forSale(List<MarketListing> listings) {
        return listings.stream().filter(MarketListing::isForSale).toList();
    }

    private static MarketListing findIn(List<MarketListing> listings, String id) {
        for (MarketListing m : listings) {
            if (m.item.id.equals(id)) return m;
        }
        return null;
    }

    private MarketCatalog() {}
}
