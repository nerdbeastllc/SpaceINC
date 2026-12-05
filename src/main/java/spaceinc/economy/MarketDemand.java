package spaceinc.economy;

import spaceinc.config.EconomyRules;
import spaceinc.config.ItemCatalog;
import spaceinc.config.StationRules;
import spaceinc.items.ShipInventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * What each station will pay. Every unit sold to a station lowers what that station
 * pays for the item, down to a floor, and the price climbs back as time passes.
 */
public final class MarketDemand {
    /**
     * One item at one station whose price has not fully recovered.
     *
     * @param level how far demand has fallen: 0 pays the full price, 1 pays the floor
     */
    public record Glut(String stationId, String itemId, double level) {}

    private record Key(String stationId, String itemId) {}

    private final EconomyRules.Demand rules;
    private final Map<Key, Double> levels = new HashMap<>();

    public MarketDemand(EconomyRules.Demand rules) {
        this.rules = rules;
    }

    /** Share of the listed price the station pays for the next unit, from 1 down to the floor. */
    public double priceShare(String stationId, String itemId) {
        return shareAt(levels.getOrDefault(new Key(stationId, itemId), 0.0));
    }

    /** Credits the station pays for the next unit. */
    public int nextUnitPrice(String stationId, String itemId) {
        return (int) Math.round(listed(stationId, itemId) * priceShare(stationId, itemId));
    }

    /** The listed price, raised if the station wants the item. */
    static double listed(String stationId, String itemId) {
        ShipInventory.ItemSpec item = ItemCatalog.get().items.get(itemId);
        return MarketCatalog.sellPriceFor(itemId) * StationRules.get().sellFactor(stationId, item);
    }

    /** Sells units to the station and returns the credits it pays for all of them. */
    public int sell(String stationId, String itemId, int quantity) {
        Key key = new Key(stationId, itemId);
        double listed = listed(stationId, itemId);
        double level = levels.getOrDefault(key, 0.0);
        double total = 0.0;
        for (int i = 0; i < quantity; i++) {
            total += listed * shareAt(level);
            level = Math.min(1.0, level + listed / rules.depthCredits());
        }
        if (level > 0.0) levels.put(key, level);
        return (int) Math.round(total);
    }

    /** Lets prices climb back towards the listed ones. */
    public void recover(double seconds) {
        double step = seconds / rules.recoverySeconds();
        Iterator<Map.Entry<Key, Double>> it = levels.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Key, Double> entry = it.next();
            double level = entry.getValue() - step;
            if (level <= 0.0) it.remove();
            else entry.setValue(level);
        }
    }

    /** Every price still recovering, for saving the game. */
    public List<Glut> snapshot() {
        List<Glut> gluts = new ArrayList<>();
        levels.forEach((key, level) -> gluts.add(new Glut(key.stationId(), key.itemId(), level)));
        return gluts;
    }

    /** Replaces all prices with those of a saved game. */
    public void restore(List<Glut> gluts) {
        levels.clear();
        for (Glut glut : gluts) {
            double level = Math.min(1.0, glut.level());
            if (level > 0.0) levels.put(new Key(glut.stationId(), glut.itemId()), level);
        }
    }

    private double shareAt(double level) {
        return 1.0 - (1.0 - rules.floor()) * level;
    }
}
