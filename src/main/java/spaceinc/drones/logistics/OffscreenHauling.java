package spaceinc.drones.logistics;

import spaceinc.drones.Drone;
import spaceinc.drones.OffscreenRound;
import spaceinc.game.GameState;

import org.joml.Vector3f;

import java.util.Optional;

/**
 * One step of a logistics drone's round in a system the player is not in. Its trips run as in the
 * scene, but between the player's own structures only, as that system's stations are not loaded:
 * outposts emptied into a depot, a settlement's upkeep fetched, an orbital factory supplied. Each
 * flight is counted in km.
 */
public final class OffscreenHauling {
    private OffscreenHauling() {}

    /** A logistics drone with a site to serve, waiting or on a trip. */
    public static boolean canStart(Drone d) {
        if (!d.type.canHaul || d.logisticsSiteId == null) return false;
        return switch (d.state) {
            case LOGISTICS_STANDBY, NO_SOURCE, TRANSIT_TO_PICKUP, TRANSIT_TO_DROPOFF, DROPOFF_BLOCKED -> true;
            default -> false;
        };
    }

    /** The drone's round as the player leaves: the rest of the flight it is on, if any. */
    public static OffscreenRound round(GameState s, Drone d) {
        SupplySite goal = switch (d.state) {
            case TRANSIT_TO_PICKUP -> SupplySites.find(s, d.systemId, d.pickupSiteId);
            case TRANSIT_TO_DROPOFF -> SupplySites.find(s, d.systemId, d.logisticsSiteId);
            default -> null;
        };
        float left = goal == null ? 0f : d.position.distance(goal.position());
        return new OffscreenRound(left, left);
    }

    public static void step(GameState s, Drone d, float dt) {
        SupplySite home = SupplySites.find(s, d.systemId, d.logisticsSiteId);
        if (home == null) return;
        float km = LogisticsDroneController.DRONE_SPEED * d.speedFactor * dt;
        switch (d.state) {
            case TRANSIT_TO_PICKUP -> {
                if (d.offscreen.fly(km)) pickUp(s, d, home);
            }
            case TRANSIT_TO_DROPOFF, DROPOFF_BLOCKED -> {
                if (d.offscreen.fly(km)) dropOff(d, home);
            }
            default -> plan(s, d, home);
        }
    }

    /** Puts the drone back into the scene beside the site it serves, to carry on from there. */
    public static void rejoin(GameState s, Drone d) {
        SupplySite home = SupplySites.find(s, d.logisticsSiteId);
        if (home != null) d.position.set(home.position()).add(home.radius() + 3f, 0.8f, 0f);
    }

    /** Waiting: takes cargo still aboard home, or plans the next trip. */
    private static void plan(GameState s, Drone d, SupplySite home) {
        if (!d.itemCargo.isEmpty()) {
            fly(d, Drone.State.TRANSIT_TO_DROPOFF, 0f);
            return;
        }
        Optional<LogisticsBoard.Trip> trip = s.logistics.planTrip(s, d, home);
        if (trip.isEmpty()) {
            d.state = s.logistics.hasUncoveredNeed(s, home) ? Drone.State.NO_SOURCE : Drone.State.LOGISTICS_STANDBY;
            return;
        }
        d.pickupSiteId = trip.get().source().id();
        d.pickupPlan.clear();
        d.pickupPlan.putAll(trip.get().plan());
        fly(d, Drone.State.TRANSIT_TO_PICKUP, distance(home, trip.get().source()));
    }

    private static void pickUp(GameState s, Drone d, SupplySite home) {
        SupplySite source = SupplySites.find(s, d.systemId, d.pickupSiteId);
        int loaded = source == null ? 0 : LogisticsDroneController.load(s, d, source, home);
        d.pickupPlan.clear();
        if (loaded <= 0) {
            d.state = Drone.State.LOGISTICS_STANDBY;
            return;
        }
        fly(d, Drone.State.TRANSIT_TO_DROPOFF, distance(source, home));
    }

    /** Unloads what fits; what does not stays aboard and is tried again next step. */
    private static void dropOff(Drone d, SupplySite home) {
        LogisticsDroneController.unload(d, home.inventory());
        if (!d.itemCargo.isEmpty()) {
            fly(d, Drone.State.DROPOFF_BLOCKED, 0f);
            return;
        }
        d.pickupSiteId = null;
        d.state = Drone.State.LOGISTICS_STANDBY;
    }

    private static void fly(Drone d, Drone.State state, float km) {
        d.state = state;
        d.offscreen = new OffscreenRound(km, km);
    }

    private static float distance(SupplySite from, SupplySite to) {
        Vector3f a = from.position();
        return Math.max(0f, a.distance(to.position()) - to.radius());
    }
}
