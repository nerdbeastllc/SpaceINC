package spaceinc.config;

import spaceinc.items.ShipInventory;

import java.util.List;
import java.util.Map;

/** Trade stations, as config/stations.yaml sets them out: names, owners and market leanings. */
public record StationRules(Leaning leaning, Map<String, Station> stations) {
    private static final StationRules INSTANCE = StationConfigLoader.load("/config/stations.yaml");

    public static StationRules get() {
        return INSTANCE;
    }

    /** How much more a station pays for what it wants, and how much less it asks for what it has. */
    public record Leaning(double wants, double has) {}

    /** Where an added station circles: a planet (1 is the innermost) and a start angle in radians. */
    public record Place(int planet, double angle) {}

    /**
     * One station.
     *
     * @param systemId  for an added station, its system; else null
     * @param place     for an added station, where it circles; else null
     * @param wants     items and item categories it pays more for
     * @param has       items and item categories it sells cheaper
     * @param sells     extra items it sells, by price
     * @param sellsOnly true if it sells nothing but those
     */
    public record Station(String id, String name, String owner, String systemId, Place place, List<String> wants,
                          List<String> has, Map<String, Integer> sells, boolean sellsOnly) {
        boolean lists(List<String> entries, ShipInventory.ItemSpec item) {
            return entries.contains(item.id) || entries.contains(item.kind);
        }
    }

    /** The station with this id, or null. */
    public Station station(String id) {
        return stations.get(id);
    }

    /** A station's name, or the one the game gave it if it is not listed. */
    public String name(String id, String fallback) {
        Station st = stations.get(id);
        return st == null ? fallback : st.name();
    }

    /** A station's owner, a faction key, or null if it is not listed. */
    public String owner(String id) {
        Station st = stations.get(id);
        return st == null ? null : st.owner();
    }

    /** The stations added to a system, in file order. */
    public List<Station> addedIn(String systemId) {
        return stations.values().stream().filter(st -> systemId.equals(st.systemId())).toList();
    }

    /** What a station pays for an item, as a share of the listed price. */
    public double sellFactor(String stationId, ShipInventory.ItemSpec item) {
        Station st = stations.get(stationId);
        return st != null && item != null && st.lists(st.wants(), item) ? leaning.wants() : 1.0;
    }

    /** What a station asks for an item, as a share of the listed price. */
    public double buyFactor(String stationId, ShipInventory.ItemSpec item) {
        Station st = stations.get(stationId);
        return st != null && item != null && st.lists(st.has(), item) ? leaning.has() : 1.0;
    }

    /** True if a station pays more than the listed price for an item. */
    public boolean wants(String stationId, ShipInventory.ItemSpec item) {
        return sellFactor(stationId, item) > 1.0;
    }
}
