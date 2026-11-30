package spaceinc;

import java.util.Collections;
import java.util.List;

/**
 * The station market, listed under "market" in config/items.yaml.
 */
public final class MarketCatalog {

    public static class MarketListing {
        public final ShipInventory.ItemSpec item;
        public final int buyPrice;
        public final int sellPrice;

        MarketListing(ShipInventory.ItemSpec item, int buyPrice, int sellPrice) {
            this.item = item;
            this.buyPrice = buyPrice;
            this.sellPrice = sellPrice;
        }
    }

    public static final List<MarketListing> LISTINGS =
        Collections.unmodifiableList(ItemCatalog.get().market);

    public static final List<MarketListing> FACTORY_LISTINGS =
        Collections.unmodifiableList(ItemCatalog.get().factoryMarket);

    public static List<MarketListing> listingsFor(StarSystem.MarketStation st) {
        return (st != null && st.isFactory) ? FACTORY_LISTINGS : LISTINGS;
    }

    public static MarketListing findById(String id) {
        for (MarketListing m : LISTINGS) {
            if (m.item.id.equals(id)) return m;
        }
        for (MarketListing m : FACTORY_LISTINGS) {
            if (m.item.id.equals(id)) return m;
        }
        return null;
    }

    /** Credits paid per unit, including items the market does not list. */
    public static int sellPriceFor(String id) {
        MarketListing listing = findById(id);
        return (listing != null) ? listing.sellPrice : ItemCatalog.get().defaultSellPrice;
    }

    private MarketCatalog() {}
}
