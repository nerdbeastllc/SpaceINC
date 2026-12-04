package spaceinc.company;

import spaceinc.game.GameState;
import spaceinc.ui.inventory.StorageWindow;
import spaceinc.world.StarSystem;

/** The Trade Exchanges contracts are taken and delivered at, and whether the ship is close enough. */
public final class ContractStations {
    private ContractStations() {}

    /** The station with this id in the ship's system, or null if it is elsewhere. */
    public static StarSystem.MarketStation here(GameState s, String stationId) {
        if (stationId == null) return null;
        for (StarSystem.MarketStation ms : s.starSystem.marketStations) {
            if (ms.id.equals(stationId)) return ms;
        }
        return null;
    }

    /** True if the station is in this system and the ship is within trading range of it. */
    public static boolean inRange(GameState s, String stationId) {
        StarSystem.MarketStation ms = here(s, stationId);
        return ms != null && ms.position.distance(s.ship.position) <= StorageWindow.TRANSFER_RANGE;
    }

    /** What the status line says when the ship is too far away. */
    static String tooFar(String stationId) {
        return String.format("APPROACH <= %.0f KM TO %s", StorageWindow.TRANSFER_RANGE, Contract.stationName(stationId));
    }

    /** True if the id is a Trade Exchange's, which has a contract board. */
    public static boolean hasBoard(String stationId) {
        return stationId != null && stationId.endsWith("_MARKET");
    }
}
