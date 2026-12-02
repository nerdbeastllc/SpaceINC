package spaceinc.ui.inventory;

import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.structures.PlayerStructure;
import spaceinc.world.StarSystem;

/**
 * The second cargo window, beside the ship's. It shows either a station's hangar or the
 * storage of one of the player's structures, and cargo moves between it and the ship
 * only while the ship is close by.
 */
public final class StorageWindow {
    /** Furthest the ship can be, centre to centre in km, and still move cargo. */
    public static final float TRANSFER_RANGE = 22.0f;

    private StorageWindow() {}

    public static boolean isOpen(GameState s) {
        return s.stationHangarOpen && (s.openStructure != null || s.activeStation != null);
    }

    public static void showStation(GameState s, StarSystem.MarketStation station) {
        s.activeStation = station;
        show(s, null);
        s.setStatus("OPENED " + station.name + " HANGAR");
    }

    public static void showStructure(GameState s, PlayerStructure structure) {
        show(s, structure);
        s.setStatus("OPENED " + structure.type.displayName + " STORAGE");
    }

    private static void show(GameState s, PlayerStructure structure) {
        s.openStructure = structure;
        s.stationHangarOpen = true;
        s.inventoryOpen = true;
    }

    /** What the window shows; only to be asked while it is open. */
    public static ShipInventory inventory(GameState s) {
        return (s.openStructure != null) ? s.openStructure.inventory : s.getHangarFor(s.activeStation);
    }

    /** The id of the station or structure whose storage the window shows. */
    static String siteId(GameState s) {
        return (s.openStructure != null) ? s.openStructure.id : s.activeStation.id;
    }

    public static String title(GameState s) {
        return (s.openStructure != null) ? s.openStructure.type.displayName : s.activeStation.name + " HANGAR";
    }

    /** Label of the ship window's button that sends cargo to this window. */
    public static String sendLabel(GameState s) {
        return (s.openStructure != null) ? "-> TO STORAGE" : "-> TO STATION";
    }

    /** True if the ship is near enough to move cargo; if not, the status bar says so. */
    static boolean isInRange(GameState s) {
        boolean structure = s.openStructure != null;
        float distance = s.ship.position.distance(structure ? s.openStructure.position : s.activeStation.position);
        if (distance <= TRANSFER_RANGE) return true;
        s.setStatus(String.format("TOO FAR FROM %s (%.1f KM > %.1f KM)",
            structure ? "STRUCTURE" : "STATION", distance, TRANSFER_RANGE));
        return false;
    }
}
