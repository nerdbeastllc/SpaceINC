package spaceinc.ship;

import spaceinc.economy.StationSupplies;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;

import java.util.Comparator;
import java.util.Optional;

/**
 * Where a tow or rescue takes the ship: the nearest working player base station in this system;
 * else the nearest station here; else a player base station in another system; else home.
 */
final class TowDestination {
    /** How far from a station a towed ship is left, close enough to move cargo. */
    private static final float RESCUE_DISTANCE = 12f;
    /** Where a tow goes when no system has a station to take the ship. */
    private static final String HOME_SYSTEM = "SOL";

    private TowDestination() {}

    /** Moves the ship beside where it is towed to. @return that place's name */
    static String tow(GameState s) {
        Optional<PlayerStructure> base = nearestBase(s);
        if (base.isEmpty() && s.starSystem.marketStations.isEmpty()) {
            base = s.playerStructures.stream().filter(TowDestination::isBase).findFirst();
            s.jumpToSystem(s.galaxyMap.findById(base.map(ps -> ps.systemId).orElse(HOME_SYSTEM)));
            s.starSystem.update(0f);
        }
        return base.map(ps -> arriveAt(s, ps)).orElseGet(() -> arriveAt(s, nearestStation(s)));
    }

    private static Optional<PlayerStructure> nearestBase(GameState s) {
        return s.playerStructures.stream()
            .filter(ps -> isBase(ps) && ps.systemId.equals(s.currentSystemId))
            .min(Comparator.comparingDouble(ps -> ps.position.distance(s.ship.position)));
    }

    private static boolean isBase(PlayerStructure ps) {
        return StationSupplies.sells(ps) && ps.isWorking();
    }

    private static StarSystem.MarketStation nearestStation(GameState s) {
        return s.starSystem.marketStations.stream()
            .min(Comparator.comparingDouble(st -> st.position.distance(s.ship.position)))
            .orElseThrow();
    }

    private static String arriveAt(GameState s, PlayerStructure ps) {
        park(s, ps.position, ps.type.radius);
        s.activeStation = null;
        return ps.type.displayName;
    }

    private static String arriveAt(GameState s, StarSystem.MarketStation station) {
        park(s, station.position, station.radius);
        s.activeStation = station;
        return station.name;
    }

    private static void park(GameState s, Vector3f at, float radius) {
        s.ship.position.set(at).add(new Vector3f(0f, 0f, radius + RESCUE_DISTANCE));
        s.ship.velocity.zero();
        s.ship.autopilot.disengage();
        s.cameraFocus.returnToShip();
    }
}
