package spaceinc.drones.logistics;

import spaceinc.config.SettlementRules;
import spaceinc.game.GameState;
import spaceinc.structures.FactoryDemand;
import spaceinc.structures.PlayerStructure;

import java.util.HashMap;
import java.util.Map;

/**
 * What a site wants logistics drones to keep in its storage: a factory what its production lines
 * use, a settlement one of each need of its level, and a depot everything the outposts in its system
 * have made, so they never fill up.
 */
final class SiteDemand {
    private SiteDemand() {}

    /** Units of each item the site wants in its storage. */
    static Map<String, Integer> targets(GameState s, SupplySite site) {
        return switch (site.role()) {
            case FACTORY -> FactoryDemand.targets(site.graph(s));
            case SETTLEMENT -> upkeep(s, site);
            case DEPOT -> outpostGoods(s, site);
            default -> Map.of();
        };
    }

    /** Units of each item the site keeps for itself, which no drone takes away: a factory's and a settlement's wants. */
    static Map<String, Integer> floor(GameState s, SupplySite site) {
        return site.role() == SupplySite.Role.DEPOT ? Map.of() : targets(s, site);
    }

    /** True if a drone serving this site may fetch from that one: a depot fetches only from outposts. */
    static boolean canFetch(SupplySite home, SupplySite source) {
        return !source.id().equals(home.id()) && (home.role() != SupplySite.Role.DEPOT || source.role() == SupplySite.Role.OUTPOST);
    }

    /** One of each need of the settlement's level. */
    private static Map<String, Integer> upkeep(GameState s, SupplySite site) {
        PlayerStructure ps = structure(s, site.id());
        Map<String, Integer> wants = new HashMap<>();
        if (ps == null || ps.settlement == null) return wants;
        for (SettlementRules.Need need : ps.settlement.rules().needs()) wants.merge(need.item(), need.count(), Math::max);
        return wants;
    }

    /** What the depot holds of each item the working outposts in its system have, plus all they have. */
    private static Map<String, Integer> outpostGoods(GameState s, SupplySite site) {
        PlayerStructure depot = structure(s, site.id());
        Map<String, Integer> wants = new HashMap<>();
        if (depot == null) return wants;
        for (PlayerStructure ps : s.playerStructures) {
            if (!ps.type.isOutpost() || !ps.isWorking() || !ps.systemId.equals(depot.systemId)) continue;
            ps.inventory.items.forEach(item -> wants.merge(item.id, item.count, Integer::sum));
        }
        wants.replaceAll((itemId, units) -> units + site.count(itemId));
        return wants;
    }

    private static PlayerStructure structure(GameState s, String id) {
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.id.equals(id)) return ps;
        }
        return null;
    }
}
