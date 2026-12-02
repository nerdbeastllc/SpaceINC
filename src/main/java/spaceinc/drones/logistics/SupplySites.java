package spaceinc.drones.logistics;

import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.world.StarSystem;

import java.util.ArrayList;
import java.util.List;

/**
 * The storages in the player's current system that logistics drones can use.
 */
public final class SupplySites {
    private SupplySites() {}

    /** Every station hangar here, then every finished structure here. */
    static List<SupplySite> inSystem(GameState s) {
        List<SupplySite> sites = new ArrayList<>();
        for (StarSystem.MarketStation st : s.starSystem.marketStations) {
            sites.add(new SupplySite(st.id, st.name, s.getHangarFor(st), st.position, st.radius, st.isFactory));
        }
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.isWorking() && ps.systemId.equals(s.currentSystemId)) sites.add(of(ps));
        }
        return sites;
    }

    private static SupplySite of(PlayerStructure ps) {
        return new SupplySite(ps.id, ps.type.displayName, ps.inventory, ps.position, ps.type.radius,
            ps.type == StructureType.ORBITAL_FACTORY);
    }

    /** The factories here a logistics drone can be given. */
    public static List<SupplySite> factories(GameState s) {
        return inSystem(s).stream().filter(SupplySite::factory).toList();
    }

    /** The site with this id in the current system, or null if it is not here (or no longer exists). */
    public static SupplySite find(GameState s, String id) {
        if (id == null) return null;
        return inSystem(s).stream().filter(site -> site.id().equals(id)).findFirst().orElse(null);
    }
}
