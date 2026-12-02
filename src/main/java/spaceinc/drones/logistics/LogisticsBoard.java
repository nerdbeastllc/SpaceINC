package spaceinc.drones.logistics;

import spaceinc.config.ItemCatalog;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.items.CargoLimits;
import spaceinc.items.ShipInventory;
import spaceinc.structures.FactoryDemand;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * What the factories in the player's system need, what other storages can spare, and the
 * trips logistics drones plan between them.
 *
 * <p>Requests are worked out from the factories each time, never stored, so they can't go
 * stale. Goods never shuttle back and forth: a storage only gives up stock above what its
 * own production lines want (its floor), a drone only fetches what its factory still lacks,
 * and units another drone has planned to fetch or is carrying are counted as taken.
 */
public final class LogisticsBoard {
    /** Where a drone will fetch from and how many units of each item. */
    record Trip(SupplySite source, Map<String, Integer> plan) {
        int units() {
            return plan.values().stream().mapToInt(Integer::intValue).sum();
        }
    }

    /** Game time each factory first fell short of each item, by "site|item". */
    private final Map<String, Double> openSince = new HashMap<>();

    /** The items the factory is short of, oldest first. Only items its hangar has room for count. */
    public List<SupplyRequest> requests(GameState s, SupplySite site) {
        double now = s.starSystem.orbitSeconds();
        List<SupplyRequest> open = new ArrayList<>();
        Set<String> stillOpen = new HashSet<>();
        FactoryDemand.targets(site.graph(s)).forEach((itemId, target) -> {
            int stock = site.count(itemId);
            if (stock >= target || !hasRoomFor(site, itemId)) return;
            String key = key(site.id(), itemId);
            stillOpen.add(key);
            double since = openSince.computeIfAbsent(key, k -> now);
            open.add(new SupplyRequest(site.id(), itemId, target, stock, inbound(s, site.id(), itemId, null), since));
        });
        String prefix = site.id() + "|";
        openSince.keySet().removeIf(k -> k.startsWith(prefix) && !stillOpen.contains(k));
        open.sort(Comparator.comparingDouble(SupplyRequest::openSince).thenComparing(SupplyRequest::itemId));
        return open;
    }

    /** True if the factory lacks something no drone is bringing yet. */
    boolean hasUncoveredNeed(GameState s, SupplySite site) {
        return requests(s, site).stream().anyMatch(r -> r.shortfall() > 0);
    }

    /** The best trip for this drone to supply its factory, or empty if there is nothing to fetch. */
    Optional<Trip> planTrip(GameState s, Drone d, SupplySite home) {
        List<SupplyRequest> wanted = requests(s, home).stream()
            .filter(r -> r.shortfall() > 0 && !yieldsToOlder(s, r))
            .toList();
        if (wanted.isEmpty()) return Optional.empty();
        Trip best = null;
        for (SupplySite source : SupplySites.inSystem(s)) {
            if (source.id().equals(home.id())) continue;
            Trip trip = new Trip(source, fill(s, d, source, wanted, home));
            if (trip.units() > 0 && isBetter(trip, best, d.position)) best = trip;
        }
        return Optional.ofNullable(best);
    }

    /** Units of the item the factory still lacks, not counting what this drone itself plans or carries. */
    static int stillWanted(GameState s, SupplySite home, String itemId, Drone d) {
        int target = FactoryDemand.targets(home.graph(s)).getOrDefault(itemId, 0);
        return Math.max(0, target - home.count(itemId) - inbound(s, home.id(), itemId, d));
    }

    /** Units the storage can give up: above its own floor, and not planned by another drone. */
    static int spare(GameState s, SupplySite source, String itemId, Drone except) {
        if (!source.allowsPickup(s)) return 0;
        int floor = FactoryDemand.targets(source.graph(s)).getOrDefault(itemId, 0);
        return Math.max(0, source.count(itemId) - floor - claimed(s, source.id(), itemId, except));
    }

    /** Units on their way to the factory: aboard its drones, or planned for pickup by them. */
    static int inbound(GameState s, String siteId, String itemId, Drone except) {
        return s.deployedDrones.stream()
            .filter(d -> d != except && suppliesSite(d, siteId))
            .mapToInt(d -> d.itemCargo.getOrDefault(itemId, 0) + d.pickupPlan.getOrDefault(itemId, 0))
            .sum();
    }

    private static boolean suppliesSite(Drone d, String siteId) {
        return d.type.canHaul && siteId.equals(d.logisticsSiteId)
            && d.state != Drone.State.RECALLING && d.state != Drone.State.RETURNING_CARGO;
    }

    private static int claimed(GameState s, String sourceId, String itemId, Drone except) {
        return s.deployedDrones.stream()
            .filter(d -> d != except && d.state == Drone.State.TRANSIT_TO_PICKUP && sourceId.equals(d.pickupSiteId))
            .mapToInt(d -> d.pickupPlan.getOrDefault(itemId, 0))
            .sum();
    }

    /** Fills the hold with what this source can spare, oldest request first. */
    private static Map<String, Integer> fill(GameState s, Drone d, SupplySite source, List<SupplyRequest> wanted,
                                             SupplySite home) {
        Map<String, Integer> plan = new LinkedHashMap<>();
        for (SupplyRequest r : wanted) {
            ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(r.itemId());
            if (spec == null) continue;
            int units = Math.min(r.shortfall(), spare(s, source, r.itemId(), d));
            units = CargoLimits.unitsThatFit(d.type.hold, plan, spec, units);
            units = CargoLimits.unitsThatFit(home.inventory(), spec, units);
            if (units > 0) plan.put(r.itemId(), units);
        }
        return plan;
    }

    /** More units wins; on a tie, the nearer source. */
    private static boolean isBetter(Trip trip, Trip best, Vector3f from) {
        if (best == null || trip.units() != best.units()) return best == null || trip.units() > best.units();
        return trip.source().position().distance(from) < best.source().position().distance(from);
    }

    /**
     * True if another factory has wanted the same item for longer and has a drone free to
     * fetch it: that drone gets the first pick.
     */
    private boolean yieldsToOlder(GameState s, SupplyRequest mine) {
        return s.deployedDrones.stream()
            .filter(o -> isFreeElsewhere(s, o, mine.siteId()))
            .map(o -> SupplySites.find(s, o.logisticsSiteId))
            .filter(site -> site != null)
            .anyMatch(site -> requests(s, site).stream().anyMatch(r -> isOlderFor(r, mine)));
    }

    private static boolean isFreeElsewhere(GameState s, Drone o, String siteId) {
        boolean waiting = o.state == Drone.State.LOGISTICS_STANDBY || o.state == Drone.State.NO_SOURCE;
        return waiting && o.type.canHaul && o.systemId.equals(s.currentSystemId)
            && o.logisticsSiteId != null && !o.logisticsSiteId.equals(siteId);
    }

    private static boolean isOlderFor(SupplyRequest other, SupplyRequest mine) {
        return other.itemId().equals(mine.itemId()) && other.shortfall() > 0 && other.openSince() < mine.openSince();
    }

    private static boolean hasRoomFor(SupplySite site, String itemId) {
        ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(itemId);
        return spec != null && CargoLimits.unitsThatFit(site.inventory(), spec, 1) > 0;
    }

    private static String key(String siteId, String itemId) {
        return siteId + "|" + itemId;
    }
}
