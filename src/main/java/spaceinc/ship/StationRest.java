package spaceinc.ship;

import spaceinc.game.GameState;
import spaceinc.ui.inventory.StorageWindow;
import spaceinc.world.StarSystem;

/**
 * Time spent in a station's windows, close enough to trade, is not spent breathing: the oxygen and
 * hydrogen tanks do not drain while the player buys, sells, refines or builds there.
 */
public final class StationRest {
    private StationRest() {}

    public static boolean isResting(GameState s) {
        StarSystem.MarketStation station = s.activeStation;
        if (station == null || !isStationWindowOpen(s)) return false;
        return s.ship.position.distance(station.position) <= StorageWindow.TRANSFER_RANGE;
    }

    private static boolean isStationWindowOpen(GameState s) {
        boolean stationHangar = s.stationHangarOpen && s.openStructure == null;
        return s.marketMode != null || stationHangar || s.refineryOpen || s.factoryOpen;
    }
}
