package spaceinc.drones.logistics;

import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

/**
 * Shared set-up for the logistics tests: finished factories and depots near the ship, and
 * logistics drones to supply them.
 */
public final class LogisticsKit {
    /** Eight iron and four titanium make four hull plates. */
    public static final String PLATES = "BP_HULL_PLATE";
    public static final String IRON = "EL_FE";
    static final String TITANIUM = "EL_TI";

    private LogisticsKit() {}

    /** A finished orbital factory this far from the ship, making hull plates. */
    public static PlayerStructure plateFactory(GameState s, float distance) {
        PlayerStructure ps = finished(s, StructureType.ORBITAL_FACTORY, distance);
        s.getFactoryFor(ps.id).findNode(3).blueprintId = PLATES;
        return ps;
    }

    /** A finished storage depot this far from the ship, holding this much iron and titanium. */
    public static PlayerStructure depot(GameState s, float distance, int iron, int titanium) {
        PlayerStructure ps = finished(s, StructureType.STORAGE_DEPOT, distance);
        give(ps, iron, titanium);
        return ps;
    }

    static void give(PlayerStructure ps, int iron, int titanium) {
        if (iron > 0) TestGames.give(ps.inventory, IRON, iron);
        if (titanium > 0) TestGames.give(ps.inventory, TITANIUM, titanium);
    }

    private static PlayerStructure finished(GameState s, StructureType type, float distance) {
        PlayerStructure ps = AutomationKit.structure(s, type, distance);
        ps.proto = false;
        return ps;
    }

    public static SupplySite site(GameState s, PlayerStructure ps) {
        return SupplySites.find(s, ps.id);
    }

    /** A logistics drone beside the ship, given this factory to supply. */
    public static Drone hauler(GameState s, PlayerStructure factory) {
        Drone d = AutomationKit.drone(s, "LOGISTICS");
        s.fleet.select(java.util.List.of(d.id));
        LogisticsDroneController.assign(s, site(s, factory));
        s.fleet.clearSelection();
        return d;
    }

    static int count(PlayerStructure ps, String itemId) {
        return TestGames.count(ps.inventory, itemId);
    }
}
