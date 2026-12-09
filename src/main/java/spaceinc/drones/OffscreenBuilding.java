package spaceinc.drones;

import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.structures.PlayerStructure;
import spaceinc.world.StarSystem;

/**
 * One step of a builder drone's work in a system the player is not in: it installs the parts
 * it carries, then fetches more from a station's hangar in that system. The ship is not there
 * to fetch from, so with no station holding parts it waits at the station.
 */
final class OffscreenBuilding {
    private OffscreenBuilding() {}

    static boolean canStart(Drone d) {
        return switch (d.state) {
            case TRANSIT_TO_SUPPLY, TRANSIT_TO_TARGET, ORBIT_BUILDING -> true;
            default -> false;
        };
    }

    /**
     * The round of a builder in the system the player is leaving. It fetches from a station
     * there that holds parts the structure needs, else from the one it used last, else from
     * any station in the system.
     */
    static OffscreenRound round(GameState s, Drone d) {
        PlayerStructure ps = BuilderDroneController.findStructure(s, d.buildStructureId);
        if (ps == null) return new OffscreenRound(0f, 0f);
        StarSystem.MarketStation station = supplyStation(s, d, ps);
        if (station == null) return new OffscreenRound(0f, 0f);
        d.supplyStationId = station.id;
        float arrive = BuilderDroneController.arriveRadius(ps);
        float leg = Math.max(0f, station.position.distance(ps.position) - arrive);
        float left = switch (d.state) {
            case TRANSIT_TO_TARGET -> Math.max(0f, d.position.distance(ps.position) - arrive);
            case TRANSIT_TO_SUPPLY -> d.position.distance(station.position);
            default -> 0f;
        };
        return new OffscreenRound(leg, left);
    }

    private static StarSystem.MarketStation supplyStation(GameState s, Drone d, PlayerStructure ps) {
        StarSystem.MarketStation stocked = BuilderDroneController.findSupplyStation(s, ps);
        if (stocked != null) return stocked;
        StarSystem.MarketStation last = station(s, d.supplyStationId);
        if (last != null) return last;
        return s.starSystem.marketStations.isEmpty() ? null : s.starSystem.marketStations.getFirst();
    }

    /** A station in the loaded system, or null. */
    static StarSystem.MarketStation station(GameState s, String id) {
        for (StarSystem.MarketStation st : s.starSystem.marketStations) {
            if (st.id.equals(id)) return st;
        }
        return null;
    }

    static void step(GameState s, Drone d, float dt) {
        PlayerStructure ps = BuilderDroneController.findStructure(s, d.buildStructureId);
        if (ps == null || !ps.needsParts()) {
            stop(d);
            return;
        }
        float km = DroneController.DRONE_SPEED * d.speedFactor * dt;
        switch (d.state) {
            case TRANSIT_TO_TARGET -> {
                if (d.offscreen.fly(km)) startBuilding(d);
            }
            case ORBIT_BUILDING -> build(s, d, ps, dt);
            case TRANSIT_TO_SUPPLY -> {
                if (d.offscreen.fly(km)) fetch(s, d, ps);
            }
            default -> { }
        }
    }

    private static void startBuilding(Drone d) {
        d.state = Drone.State.ORBIT_BUILDING;
        d.buildProgress = 0f;
    }

    private static void build(GameState s, Drone d, PlayerStructure ps, float dt) {
        BuilderDroneController.install(s, d, ps, dt);
        if (d.state == Drone.State.FOLLOW_SHIP) d.offscreen = null;
        else if (d.state == Drone.State.TRANSIT_TO_SUPPLY) d.offscreen.startFlight();
    }

    /** Loads parts at the station; with none there it waits and looks again next second. */
    private static void fetch(GameState s, Drone d, PlayerStructure ps) {
        ShipInventory hangar = d.supplyStationId == null ? null : s.stationHangars.get(d.supplyStationId);
        if (hangar != null) BuilderDroneController.restock(s, d, hangar, ps);
        if (!BuilderDroneController.carriesNeeded(d, ps)) return;
        d.state = Drone.State.TRANSIT_TO_TARGET;
        d.offscreen.startFlight();
    }

    /** The structure is done or gone: the builder stops work and waits for the player. */
    private static void stop(Drone d) {
        BuilderDroneController.endJob(d);
        d.offscreen = null;
    }
}
