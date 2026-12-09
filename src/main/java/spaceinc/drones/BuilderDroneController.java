package spaceinc.drones;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.FactoryController;
import spaceinc.structures.PlayerStructure;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Handles builder drone assignment, supply collection (ship or stations), and proto structure assembly.
 */
public final class BuilderDroneController {
    private static final float DRONE_SPEED = 16.0f;
    private static final float DOCK_DIST = 2.8f;
    private static final float INSTALL_SEC_PER_PART = 0.85f;

    /** Somewhere to fetch parts from, and the structure they are for. */
    private record Source(ShipInventory inventory, Vector3f position, PlayerStructure structure) {}

    private BuilderDroneController() {}

    public static void assignBuildTarget(GameState s, PlayerStructure ps) {
        if (ps == null || !ps.needsParts()) return;
        List<Drone> builders = FleetCommand.builders(s);
        for (Drone d : builders) {
            d.clearJob();
            d.buildStructureId = ps.id;
            d.targetName = ps.type.displayName;
            d.targetRadius = ps.type.radius;
            d.lastTargetPos.set(ps.position);
            d.state = carriesNeeded(d, ps) ? Drone.State.TRANSIT_TO_TARGET : Drone.State.TRANSIT_TO_SUPPLY;
        }
        if (!builders.isEmpty()) {
            s.setStatus("ASSIGNED " + builders.size() + " BUILDER DRONE(S) TO " + ps.type.displayName);
        }
    }

    /** Returns true if the drone spent this step on construction work. */
    static boolean step(GameState s, Drone d, float dt) {
        if (d.state == Drone.State.RECALLING || !hasBuildWork(d)) return false;
        PlayerStructure ps = findStructure(s, d.buildStructureId);
        if (ps == null || !ps.needsParts()) {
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

    static void endJob(Drone d) {
        d.clearJob();
        d.state = Drone.State.FOLLOW_SHIP;
    }

    private static void stepTransitToSupply(GameState s, Drone d, PlayerStructure ps, float dt) {
        if (d.getBuildCargoCount() >= d.buildCapacity) {
            if (carriesNeeded(d, ps)) d.state = Drone.State.TRANSIT_TO_TARGET;
            else returnSurplus(s, d, ps, dt);
            return;
        }
        if (hasPartsToFetch(s, s.ship.inventory, ps)) {
            d.supplyStationId = null;
            collectFromInventory(s, d, new Source(s.ship.inventory, s.ship.position, ps), dt);
            return;
        }
        StarSystem.MarketStation st = findSupplyStation(s, ps);
        if (st != null) {
            d.supplyStationId = st.id;
            collectFromInventory(s, d, new Source(s.getHangarFor(st), st.position, ps), dt);
            return;
        }
        if (carriesNeeded(d, ps)) d.state = Drone.State.TRANSIT_TO_TARGET;
        else moveToward(d, new Vector3f(ps.position).add(ps.type.radius + 2.0f, 0f, 0f), dt);
    }

    private static void collectFromInventory(GameState s, Drone d, Source source, float dt) {
        if (moveToward(d, source.position(), dt) > DOCK_DIST) return;
        unloadSurplus(d, source.inventory(), source.structure());
        loadFromInventory(s, d, source);
        if (carriesNeeded(d, source.structure())) d.state = Drone.State.TRANSIT_TO_TARGET;
    }

    /** Takes what the structure needs from an inventory the drone is docked at, after leaving parts it has no use for. */
    static void restock(GameState s, Drone d, ShipInventory inv, PlayerStructure ps) {
        unloadSurplus(d, inv, ps);
        loadFromInventory(s, d, new Source(inv, d.position, ps));
    }

    /** A drone full of parts its structure has no use for takes them back to the ship. */
    private static void returnSurplus(GameState s, Drone d, PlayerStructure ps, float dt) {
        if (moveToward(d, s.ship.position, dt) <= DOCK_DIST) unloadSurplus(d, s.ship.inventory, ps);
    }

    /** Parts the inventory has no room for stay aboard; ones config no longer defines are dropped. */
    private static void unloadSurplus(Drone d, ShipInventory inv, PlayerStructure ps) {
        d.itemCargo.entrySet().removeIf(load -> {
            if (ps.remainingFor(load.getKey()) > 0) return false;
            ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(load.getKey());
            return spec == null || inv.addOrStack(spec, load.getValue());
        });
    }

    /** How near its structure a builder must be to start installing parts. */
    static float arriveRadius(PlayerStructure ps) {
        return ps.type.radius + 1.5f;
    }

    private static void stepTransitToBuild(Drone d, PlayerStructure ps, float dt) {
        if (moveToward(d, ps.position, dt) <= arriveRadius(ps)) {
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
        install(s, d, ps, dt);
    }

    /**
     * Installs the parts aboard at the drone's pace. When the structure is done the job ends;
     * when the drone has run out of parts it needs, it goes for more.
     */
    static void install(GameState s, Drone d, PlayerStructure ps, float dt) {
        boolean building = ps.proto;
        d.buildProgress += dt / INSTALL_SEC_PER_PART;
        while (canInstallMore(d, ps)) {
            d.buildProgress -= 1.0f;
            deliverOnePart(d, ps);
        }
        if (!ps.needsParts()) {
            complete(s, ps, building);
            endJob(d);
        } else if (!carriesNeeded(d, ps)) {
            d.state = Drone.State.TRANSIT_TO_SUPPLY;
        }
    }

    private static void complete(GameState s, PlayerStructure ps, boolean building) {
        s.setStatus(ps.type.displayName + (building ? " CONSTRUCTION COMPLETE!" : " REPAIRED - BACK ONLINE"));
        if (!building) return;
        StoryEvents.raise(s, StoryEvent.STRUCTURE_COMPLETE);
        s.company.contracts.built(s, ps);
    }

    private static boolean canInstallMore(Drone d, PlayerStructure ps) {
        return d.buildProgress >= 1.0f && ps.needsParts() && carriesNeeded(d, ps);
    }

    /** Installs one of the parts aboard that the structure needs; any others are kept. */
    private static void deliverOnePart(Drone d, PlayerStructure ps) {
        String part = neededPartAboard(d, ps).orElseThrow();
        ps.deliver(part, 1);
        d.itemCargo.computeIfPresent(part, (id, count) -> count > 1 ? count - 1 : null);
    }

    static boolean carriesNeeded(Drone d, PlayerStructure ps) {
        return neededPartAboard(d, ps).isPresent();
    }

    private static Optional<String> neededPartAboard(Drone d, PlayerStructure ps) {
        return d.itemCargo.entrySet().stream()
            .filter(load -> load.getValue() > 0 && ps.remainingFor(load.getKey()) > 0)
            .map(Map.Entry::getKey)
            .findFirst();
    }

    /** Units of a part the structure needs that no builder working on it is carrying yet. */
    private static int stillToFetch(GameState s, PlayerStructure ps, String itemId) {
        int aboard = s.deployedDrones.stream()
            .filter(d -> ps.id.equals(d.buildStructureId) && d.state != Drone.State.RECALLING)
            .mapToInt(d -> d.itemCargo.getOrDefault(itemId, 0))
            .sum();
        return Math.max(0, ps.remainingFor(itemId) - aboard);
    }

    static boolean hasPartsToFetch(GameState s, ShipInventory inv, PlayerStructure ps) {
        return inv.items.stream().anyMatch(item -> item.count > 0 && stillToFetch(s, ps, item.id) > 0);
    }

    static StarSystem.MarketStation findSupplyStation(GameState s, PlayerStructure ps) {
        for (StarSystem.MarketStation st : s.starSystem.marketStations) {
            if (hasPartsToFetch(s, s.getHangarFor(st), ps)) return st;
        }
        return null;
    }

    private static void loadFromInventory(GameState s, Drone d, Source source) {
        ShipInventory inv = source.inventory();
        PlayerStructure ps = source.structure();
        int space = d.buildCapacity - d.getBuildCargoCount();
        for (String itemId : ps.type.cost.keySet()) {
            if (space <= 0) break;
            int need = stillToFetch(s, ps, itemId);
            if (need <= 0) continue;
            int avail = countItem(inv, itemId);
            int take = Math.min(space, Math.min(need, avail));
            if (take > 0) {
                FactoryController.removeItemUnits(inv, itemId, take);
                d.itemCargo.merge(itemId, take, Integer::sum);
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
            float step = Math.min(dist, DRONE_SPEED * d.speedFactor * dt);
            d.position.add(delta.normalize().mul(step));
        }
        return dist;
    }

    static PlayerStructure findStructure(GameState s, String id) {
        if (id == null) return null;
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.id.equals(id)) return ps;
        }
        return null;
    }
}
