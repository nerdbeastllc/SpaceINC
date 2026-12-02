package spaceinc.economy;

import spaceinc.config.ItemCatalog;
import spaceinc.items.ShipInventory;
import spaceinc.world.StarSystem;

import java.util.List;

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

    /** What a station offers on its BUY terminal. */
    public static List<MarketListing> listingsFor(StarSystem.MarketStation st) {
        return (st != null && st.isFactory) ? FACTORY_FOR_SALE : FOR_SALE;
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
