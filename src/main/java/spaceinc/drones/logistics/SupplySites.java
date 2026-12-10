package spaceinc.drones.logistics;

import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.world.StarSystem;

import java.util.ArrayList;
import java.util.List;

/**
 * The storages logistics drones can use: in the player's current system every station hangar and
 * finished structure; in a system a drone works in off-screen, the player's finished structures only.
 */
public final class SupplySites {
    private SupplySites() {}

    /** Every station hangar here, then every finished structure here. */
    static List<SupplySite> inSystem(GameState s) {
        return inSystem(s, s.currentSystemId);
    }

    /** The storages in a system: stations only in the one the player is in, as only it has its stations loaded. */
    static List<SupplySite> inSystem(GameState s, String systemId) {
        List<SupplySite> sites = new ArrayList<>();
        if (systemId.equals(s.currentSystemId)) {
            for (StarSystem.MarketStation st : s.starSystem.marketStations) {
                SupplySite.Role role = st.isFactory ? SupplySite.Role.FACTORY : SupplySite.Role.STORE;
                sites.add(new SupplySite(st.id, st.name, s.getHangarFor(st), st.position, st.radius, role));
            }
        }
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.isWorking() && ps.systemId.equals(systemId)) sites.add(of(ps));
        }
        return sites;
    }

    private static SupplySite of(PlayerStructure ps) {
        String name = ps.settlement != null ? ps.settlement.name : ps.type.displayName;
        return new SupplySite(ps.id, name, ps.inventory, ps.position, ps.type.radius, role(ps.type));
    }

    static SupplySite.Role role(StructureType type) {
        if (type == StructureType.ORBITAL_FACTORY) return SupplySite.Role.FACTORY;
        if (type == StructureType.SETTLEMENT) return SupplySite.Role.SETTLEMENT;
        if (type == StructureType.STORAGE_DEPOT || type == StructureType.PLAYER_STATION) return SupplySite.Role.DEPOT;
        return type.isOutpost() ? SupplySite.Role.OUTPOST : SupplySite.Role.STORE;
    }

    /** The factories here a logistics drone can be given. */
    public static List<SupplySite> factories(GameState s) {
        return inSystem(s).stream().filter(SupplySite::factory).toList();
    }

    /** Every site here a logistics drone can be given: factories, settlements and depots. */
    public static List<SupplySite> served(GameState s) {
        return inSystem(s).stream().filter(site -> site.role().served()).toList();
    }

    /** The site with this id in the current system, or null if it is not here (or no longer exists). */
    public static SupplySite find(GameState s, String id) {
        return find(s, s.currentSystemId, id);
    }

    /** The site with this id in a system, or null if it is not there (or no longer exists). */
    static SupplySite find(GameState s, String systemId, String id) {
        if (id == null) return null;
        return inSystem(s, systemId).stream().filter(site -> site.id().equals(id)).findFirst().orElse(null);
    }
}
