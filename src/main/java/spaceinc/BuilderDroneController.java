package spaceinc;

import org.joml.Vector3f;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Handles builder drone assignment, supply collection (ship or stations), and proto structure assembly.
 */
final class BuilderDroneController {
    private static final float DRONE_SPEED = 16.0f;
    private static final float DOCK_DIST = 2.8f;
    private static final float INSTALL_SEC_PER_PART = 0.85f;

    private BuilderDroneController() {}

    static void assignBuildTarget(GameState s, PlayerStructure ps) {
        if (ps == null || !ps.proto) return;
        List<Drone> builders = FleetCommand.builders(s);
        for (Drone d : builders) {
            d.clearJob();
            d.buildStructureId = ps.id;
            d.targetName = ps.type.displayName;
            d.targetRadius = ps.type.radius;
            d.lastTargetPos.set(ps.position);
            d.state = (d.getBuildCargoCount() > 0) ? Drone.State.TRANSIT_TO_TARGET : Drone.State.TRANSIT_TO_SUPPLY;
        }
        if (!builders.isEmpty()) {
            s.setStatus("ASSIGNED " + builders.size() + " BUILDER DRONE(S) TO " + ps.type.displayName);
        }
    }

    /** Returns true if the drone spent this step on construction work. */
    static boolean step(GameState s, Drone d, float dt) {
        if (d.state == Drone.State.RECALLING || !hasBuildWork(d)) return false;
        PlayerStructure ps = findStructure(s, d.buildStructureId);
        if (ps == null || !ps.proto) {
            endJob(d);
            return false;
        }
        if (d.state == Drone.State.TRANSIT_TO_SUPPLY) { stepTransitToSupply(s, d, ps, dt); return true; }
        if (d.state == Drone.State.TRANSIT_TO_TARGET) { stepTransitToBuild(d, ps, dt); return true; }
        if (d.state == Drone.State.ORBIT_BUILDING) { stepOrbitBuilding(s, d, ps, dt); return true; }
        return false;
    }

    private static boolean hasBuildWork(Drone d) {
        return d.buildStructureId != null
            || d.state == Drone.State.TRANSIT_TO_SUPPLY
            || d.state == Drone.State.ORBIT_BUILDING;
    }

    private static void endJob(Drone d) {
        d.clearJob();
        d.state = Drone.State.FOLLOW_SHIP;
    }

    private static void stepTransitToSupply(GameState s, Drone d, PlayerStructure ps, float dt) {
        if (d.getBuildCargoCount() >= d.buildCapacity) {
            d.state = Drone.State.TRANSIT_TO_TARGET;
            return;
        }
        if (hasAnyNeeded(s.ship.inventory, ps)) {
            d.supplyStationId = null;
            collectFromInventory(d, s.ship.inventory, s.ship.position, ps, dt);
            return;
        }
        StarSystem.MarketStation st = findSupplyStation(s, ps);
        if (st != null) {
            d.supplyStationId = st.id;
            collectFromInventory(d, s.getHangarFor(st), st.position, ps, dt);
            return;
        }
        if (d.getBuildCargoCount() > 0) d.state = Drone.State.TRANSIT_TO_TARGET;
        else moveToward(d, new Vector3f(ps.position).add(ps.type.radius + 2.0f, 0f, 0f), dt);
    }

    private static void collectFromInventory(Drone d, ShipInventory inv, Vector3f pos, PlayerStructure ps, float dt) {
        if (moveToward(d, pos, dt) > DOCK_DIST) return;
        loadFromInventory(d, inv, ps);
        if (d.getBuildCargoCount() > 0) d.state = Drone.State.TRANSIT_TO_TARGET;
    }

    private static void stepTransitToBuild(Drone d, PlayerStructure ps, float dt) {
        float arriveR = ps.type.radius + 1.5f;
        if (moveToward(d, ps.position, dt) <= arriveR) {
            d.state = Drone.State.ORBIT_BUILDING;
            d.buildProgress = 0f;
        }
    }

    private static void stepOrbitBuilding(GameState s, Drone d, PlayerStructure ps, float dt) {
        d.orbitAngle += dt * 1.15f;
        float orbitR = ps.type.radius + 1.4f;
        Vector3f dest = new Vector3f(
            ps.position.x + (float) Math.cos(d.orbitAngle) * orbitR,
            ps.position.y + 0.5f,
            ps.position.z + (float) Math.sin(d.orbitAngle) * orbitR);
        moveToward(d, dest, dt);

        d.buildProgress += dt / INSTALL_SEC_PER_PART;
        while (canInstallMore(d, ps)) {
            d.buildProgress -= 1.0f;
            deliverOnePart(d, ps);
        }
        if (!ps.proto) {
            s.setStatus(ps.type.displayName + " CONSTRUCTION COMPLETE!");
            endJob(d);
        } else if (d.getBuildCargoCount() <= 0) {
            d.state = Drone.State.TRANSIT_TO_SUPPLY;
        }
    }

    private static boolean canInstallMore(Drone d, PlayerStructure ps) {
        return d.buildProgress >= 1.0f && d.getBuildCargoCount() > 0 && ps.proto;
    }

    private static void deliverOnePart(Drone d, PlayerStructure ps) {
        Iterator<Map.Entry<String, Integer>> it = d.buildCargo.entrySet().iterator();
        if (!it.hasNext()) return;
        Map.Entry<String, Integer> e = it.next();
        ps.deliver(e.getKey(), 1);
        if (e.getValue() <= 1) it.remove();
        else e.setValue(e.getValue() - 1);
    }

    private static boolean hasAnyNeeded(ShipInventory inv, PlayerStructure ps) {
        for (ShipInventory.CargoItem item : inv.items) {
            if (item.count > 0 && ps.remainingFor(item.id) > 0) return true;
        }
        return false;
    }

    private static StarSystem.MarketStation findSupplyStation(GameState s, PlayerStructure ps) {
        for (StarSystem.MarketStation st : s.starSystem.marketStations) {
            if (hasAnyNeeded(s.getHangarFor(st), ps)) return st;
        }
        return null;
    }

    private static void loadFromInventory(Drone d, ShipInventory inv, PlayerStructure ps) {
        int space = d.buildCapacity - d.getBuildCargoCount();
        for (String itemId : ps.type.cost.keySet()) {
            if (space <= 0) break;
            int need = ps.remainingFor(itemId) - d.buildCargo.getOrDefault(itemId, 0);
            if (need <= 0) continue;
            int avail = countItem(inv, itemId);
            int take = Math.min(space, Math.min(need, avail));
            if (take > 0) {
                FactoryController.removeItemUnits(inv, itemId, take);
                d.buildCargo.merge(itemId, take, Integer::sum);
                space -= take;
            }
        }
    }

    private static int countItem(ShipInventory inv, String itemId) {
        int n = 0;
        for (ShipInventory.CargoItem item : inv.items) {
            if (item.id.equals(itemId)) n += item.count;
        }
        return n;
    }

    private static float moveToward(Drone d, Vector3f target, float dt) {
        Vector3f delta = new Vector3f(target).sub(d.position);
        float dist = delta.length();
        if (dist > 0.05f) {
            d.yaw = (float) Math.atan2(delta.x, delta.z);
            float step = Math.min(dist, DRONE_SPEED * dt);
            d.position.add(delta.normalize().mul(step));
        }
        return dist;
    }

    private static PlayerStructure findStructure(GameState s, String id) {
        if (id == null) return null;
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.id.equals(id)) return ps;
        }
        return null;
    }
}
