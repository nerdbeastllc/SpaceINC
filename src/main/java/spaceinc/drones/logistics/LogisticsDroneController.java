package spaceinc.drones.logistics;

import spaceinc.config.ItemCatalog;
import spaceinc.config.ThreatRules;
import spaceinc.drones.Drone;
import spaceinc.drones.FleetCommand;
import spaceinc.game.GameState;
import spaceinc.items.CargoLimits;
import spaceinc.items.ShipInventory;
import spaceinc.structures.FactoryController;

import org.joml.Vector3f;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Logistics drones: each serves one site, fetching what it lacks from other storages in the same
 * system and putting it in the site's storage: a factory's production lines, a settlement's upkeep,
 * or, for a depot, everything the outposts there have made. See OffscreenHauling for other systems.
 */
public final class LogisticsDroneController {
    static final float DRONE_SPEED = 14.0f;
    private static final float DOCK_MARGIN = 2.0f;
    /** How often a drone with nothing to do looks for work. */
    static final float REPLAN_SECONDS = 1.0f;
    /** How often a drone at a full hangar tries again. */
    static final float RETRY_SECONDS = 2.0f;

    private LogisticsDroneController() {}

    /** Gives the ordered logistics drones this site to serve: a factory, a settlement or a depot. */
    public static void assign(GameState s, SupplySite factory) {
        if (factory == null || !factory.role().served()) return;
        List<Drone> haulers = FleetCommand.haulers(s);
        for (Drone d : haulers) {
            d.clearJob();
            d.logisticsSiteId = factory.id();
            d.targetName = factory.name();
            d.state = Drone.State.LOGISTICS_STANDBY;
            d.replanTimer = 0f;
        }
        if (!haulers.isEmpty()) {
            s.setStatus("ASSIGNED " + haulers.size() + " LOGISTICS DRONE(S) TO " + factory.name());
        }
    }

    /** Ends the drone's job. Goods aboard go back where they came from. */
    public static void stop(Drone d) {
        String origin = d.pickupSiteId;
        d.clearJob();
        if (d.itemCargo.isEmpty()) {
            d.state = Drone.State.FOLLOW_SHIP;
            return;
        }
        d.pickupSiteId = origin;
        d.state = Drone.State.RETURNING_CARGO;
    }

    /** Returns true if the drone spent this step on logistics work. */
    public static boolean step(GameState s, Drone d, float dt) {
        if (!d.type.canHaul || d.state == Drone.State.RECALLING) return false;
        if (d.state == Drone.State.RETURNING_CARGO) {
            stepReturning(s, d, dt);
            return true;
        }
        if (d.logisticsSiteId == null) return false;
        SupplySite home = SupplySites.find(s, d.logisticsSiteId);
        if (home == null) {
            s.setStatus("LOGISTICS DRONE #" + d.id + " LOST ITS FACTORY");
            stop(d);
            return true;
        }
        d.replanTimer -= dt;
        switch (d.state) {
            case TRANSIT_TO_PICKUP -> stepToPickup(s, d, home, dt);
            case TRANSIT_TO_DROPOFF -> stepToDropoff(s, d, home, dt);
            case DROPOFF_BLOCKED -> stepBlocked(s, d, home, dt);
            default -> stepStandby(s, d, home, dt);
        }
        return true;
    }

    private static void stepStandby(GameState s, Drone d, SupplySite home, float dt) {
        hover(d, home, dt);
        if (!d.itemCargo.isEmpty()) {
            d.state = Drone.State.TRANSIT_TO_DROPOFF;
            return;
        }
        if (d.replanTimer > 0f) return;
        d.replanTimer = REPLAN_SECONDS;
        Optional<LogisticsBoard.Trip> trip = s.logistics.planTrip(s, d, home);
        if (trip.isPresent()) {
            d.pickupSiteId = trip.get().source().id();
            d.pickupPlan.clear();
            d.pickupPlan.putAll(trip.get().plan());
            d.state = Drone.State.TRANSIT_TO_PICKUP;
        } else {
            d.state = s.logistics.hasUncoveredNeed(s, home) ? Drone.State.NO_SOURCE : Drone.State.LOGISTICS_STANDBY;
        }
    }

    private static void stepToPickup(GameState s, Drone d, SupplySite home, float dt) {
        SupplySite source = SupplySites.find(s, d.pickupSiteId);
        if (source == null) {
            backToStandby(d);
            return;
        }
        if (!arrive(d, source, dt) || isBeingDragged(s, source)) return;
        int loaded = load(s, d, source, home);
        d.pickupPlan.clear();
        if (loaded <= 0) {
            backToStandby(d);
            return;
        }
        s.setStatus("LOGISTICS DRONE #" + d.id + " LOADED " + loaded + " UNITS AT " + source.name());
        d.state = Drone.State.TRANSIT_TO_DROPOFF;
    }

    /** Loads what was planned, as far as the source still has it spare and the factory still wants it. */
    static int load(GameState s, Drone d, SupplySite source, SupplySite home) {
        int loaded = 0;
        for (Map.Entry<String, Integer> planned : Map.copyOf(d.pickupPlan).entrySet()) {
            String itemId = planned.getKey();
            ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(itemId);
            if (spec == null) continue;
            d.pickupPlan.remove(itemId);
            int units = Math.min(planned.getValue(), LogisticsBoard.stillWanted(s, home, itemId, d));
            units = Math.min(units, LogisticsBoard.spare(s, source, itemId, d));
            units = CargoLimits.unitsThatFit(d.type.hold, d.itemCargo, spec, units);
            if (units <= 0) continue;
            FactoryController.removeItemUnits(source.inventory(), itemId, units);
            d.itemCargo.merge(itemId, units, Integer::sum);
            loaded += units;
        }
        return loaded;
    }

    private static void stepToDropoff(GameState s, Drone d, SupplySite home, float dt) {
        if (arrive(d, home, dt)) tryDeliver(s, d, home);
    }

    private static void stepBlocked(GameState s, Drone d, SupplySite home, float dt) {
        hover(d, home, dt);
        if (d.replanTimer <= 0f) tryDeliver(s, d, home);
    }

    private static void tryDeliver(GameState s, Drone d, SupplySite home) {
        int delivered = unload(d, home.inventory());
        if (d.itemCargo.isEmpty()) {
            if (delivered > 0) {
                s.combat.heat.add(d.systemId, ThreatRules.get().heat().gains().perDelivery());
                s.setStatus("LOGISTICS DRONE #" + d.id + " DELIVERED " + delivered + " UNITS TO " + home.name());
            }
            d.pickupSiteId = null;
            backToStandby(d);
            return;
        }
        if (d.state != Drone.State.DROPOFF_BLOCKED) {
            s.setStatus(home.name() + " HANGAR FULL - DRONE #" + d.id + " HOLDING CARGO");
        }
        d.state = Drone.State.DROPOFF_BLOCKED;
        d.replanTimer = RETRY_SECONDS;
    }

    /** Takes the goods back to where they came from, or to the ship if that is gone or full. */
    private static void stepReturning(GameState s, Drone d, float dt) {
        SupplySite origin = SupplySites.find(s, d.pickupSiteId);
        Vector3f dest = (origin != null) ? origin.position() : s.ship.position;
        float reach = (origin != null) ? origin.radius() + DOCK_MARGIN : DOCK_MARGIN;
        if (moveToward(d, dest, dt) > reach) return;
        unload(d, (origin != null) ? origin.inventory() : s.ship.inventory);
        if (d.itemCargo.isEmpty()) {
            d.pickupSiteId = null;
            d.state = Drone.State.FOLLOW_SHIP;
        } else if (origin != null) {
            d.pickupSiteId = null;
        } else {
            s.setStatus("SHIP CARGO FULL - DRONE #" + d.id + " HOLDING CARGO");
            d.state = Drone.State.FOLLOW_SHIP;
        }
    }

    /** Puts as much of the cargo as fits into the inventory; items config no longer defines are dropped. */
    static int unload(Drone d, ShipInventory dest) {
        int moved = 0;
        Iterator<Map.Entry<String, Integer>> it = d.itemCargo.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Integer> load = it.next();
            ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(load.getKey());
            int fit = (spec == null) ? 0 : CargoLimits.unitsThatFit(dest, spec, load.getValue());
            if (fit > 0) dest.addOrStack(spec, fit);
            moved += fit;
            if (spec == null || fit >= load.getValue()) it.remove();
            else load.setValue(load.getValue() - fit);
        }
        return moved;
    }

    private static void backToStandby(Drone d) {
        d.pickupPlan.clear();
        d.state = Drone.State.LOGISTICS_STANDBY;
        d.replanTimer = 0f;
    }

    /** The player is part way through moving a stack out of this storage, so leave it alone. */
    private static boolean isBeingDragged(GameState s, SupplySite source) {
        return s.draggingItem != null && s.draggingFromInventory == source.inventory();
    }

    private static boolean arrive(Drone d, SupplySite site, float dt) {
        return moveToward(d, site.position(), dt) <= site.radius() + DOCK_MARGIN;
    }

    /** Circles the factory while waiting. */
    private static void hover(Drone d, SupplySite home, float dt) {
        d.orbitAngle += dt * 0.6f;
        float r = home.radius() + DOCK_MARGIN + 1.0f;
        Vector3f at = home.position();
        moveToward(d, new Vector3f(at.x + (float) Math.cos(d.orbitAngle) * r, at.y + 0.8f,
            at.z + (float) Math.sin(d.orbitAngle) * r), dt);
    }

    /** Returns the distance to the goal before moving. */
    private static float moveToward(Drone d, Vector3f goal, float dt) {
        Vector3f delta = new Vector3f(goal).sub(d.position);
        float dist = delta.length();
        if (dist > 0.05f) {
            d.yaw = (float) Math.atan2(delta.x, delta.z);
            d.position.add(delta.mul(Math.min(dist, DRONE_SPEED * d.speedFactor * dt) / dist));
        }
        return dist;
    }
}
