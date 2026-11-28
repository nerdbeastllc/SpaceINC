package spaceinc;

import org.joml.Vector3f;

import java.util.Iterator;
import java.util.Map;

/**
 * Manages drone deployment, mining target assignment, recall, 3D picking, and AI simulation.
 */
public final class DroneController {
    private static final float DRONE_SPEED = 16.0f;
    private static final float DOCK_DISTANCE = 2.6f;
    private static final float MINE_SECONDS_PER_UNIT = 1.25f;

    private DroneController() {}

    public static void deployStack(GameState s, ShipInventory inv, ShipInventory.CargoItem item) {
        if (item == null || inv != s.ship.inventory) return;
        DroneType type = DroneType.fromItemId(item.id);
        if (type == null) return;

        int count = Math.max(1, item.count);
        for (int i = 0; i < count; i++) {
            float ang = (float) (i * 2.0 * Math.PI / Math.max(1, count));
            Vector3f spawn = new Vector3f(
                s.ship.position.x + (float) Math.cos(ang) * 2.5f,
                s.ship.position.y + 0.6f,
                s.ship.position.z + (float) Math.sin(ang) * 2.5f
            );
            s.deployedDrones.add(new Drone(s.nextDroneId++, type, s.currentSystemId, spawn));
        }
        inv.removeUnits(item, count);
        s.droneMenuTarget = null;
        s.setStatus("DEPLOYED " + count + "X " + type.displayName);
    }

    public static int countDeployedInSystem(GameState s, DroneType filterType) {
        int n = 0;
        for (Drone d : s.deployedDrones) {
            if (!d.systemId.equals(s.currentSystemId) || d.state == Drone.State.RECALLING) continue;
            if (filterType == null || d.type == filterType) n++;
        }
        return n;
    }

    public static void assignMiningDrones(GameState s, TargetInfo target) {
        if (!hasDeposits(target)) return;
        int assigned = 0;
        for (Drone d : s.deployedDrones) {
            if (isAssignableMiner(d, s.currentSystemId)) {
                d.assignMiningTarget(target);
                assigned++;
            }
        }
        if (assigned > 0) {
            s.setStatus("ASSIGNED " + assigned + " MINING DRONE(S) TO " + target.name);
        }
    }

    public static void setMiningDepositStation(GameState s, StarSystem.MarketStation station) {
        if (station == null) return;
        int count = 0;
        for (Drone d : s.deployedDrones) {
            if (isAssignableMiner(d, s.currentSystemId)) {
                d.assignDepositStation(station);
                count++;
            }
        }
        if (count > 0) {
            s.setStatus("MINING DRONES (" + count + ") DROPOFF SET TO " + station.name);
        }
    }

    public static void setMiningDepositShip(GameState s) {
        int count = 0;
        for (Drone d : s.deployedDrones) {
            if (isAssignableMiner(d, s.currentSystemId)) {
                d.assignDepositShip();
                count++;
            }
        }
        if (count > 0) {
            s.setStatus("MINING DRONES (" + count + ") DROPOFF SET TO PLAYER CORVETTE");
        }
    }

    private static boolean hasDeposits(TargetInfo target) {
        return target != null && target.deposits != null && !target.deposits.isEmpty();
    }

    private static boolean isAssignableMiner(Drone d, String sysId) {
        return d.systemId.equals(sysId) && d.type.canMine && d.state != Drone.State.RECALLING;
    }

    public static void recallDrone(GameState s, Drone drone) {
        if (drone == null || !drone.systemId.equals(s.currentSystemId)) return;
        drone.state = Drone.State.RECALLING;
        s.setStatus("RECALLING " + drone.type.displayName + " #" + drone.id);
    }

    public static void recallAllInSystem(GameState s) {
        int count = 0;
        for (Drone d : s.deployedDrones) {
            if (d.systemId.equals(s.currentSystemId)) {
                d.state = Drone.State.RECALLING;
                count++;
            }
        }
        if (count > 0) {
            s.setStatus("RECALLING " + count + " DRONE(S) TO SHIP");
        }
    }

    public static TargetInfo pickDrone(GameState s, Vector3f rayOrigin, Vector3f rayDir) {
        Drone best = null;
        float bestT = Float.MAX_VALUE;
        Vector3f oc = new Vector3f();
        for (Drone d : s.deployedDrones) {
            if (!d.systemId.equals(s.currentSystemId)) continue;
            float r = Math.max(1.2f, d.position.distance(rayOrigin) * 0.02f);
            oc.set(d.position).sub(rayOrigin);
            float proj = oc.dot(rayDir);
            if (proj <= 0f) continue;
            float d2 = oc.lengthSquared() - proj * proj;
            if (d2 <= r * r && proj < bestT) {
                bestT = proj;
                best = d;
            }
        }
        return (best != null) ? TargetInfo.forDrone(best) : null;
    }

    public static void updateDrones(GameState s, float dt) {
        Iterator<Drone> it = s.deployedDrones.iterator();
        while (it.hasNext()) {
            Drone d = it.next();
            if (!d.systemId.equals(s.currentSystemId)) {
                if (d.state == Drone.State.RETURN_TO_SHIP && d.depositMode == Drone.DepositMode.PLAYER_SHIP) {
                    d.state = Drone.State.WAITING_FOR_PLAYER;
                }
                continue;
            }
            if (stepDroneInSystem(s, d, dt)) {
                it.remove();
            }
        }
    }

    private static boolean stepDroneInSystem(GameState s, Drone d, float dt) {
        if (needsTargetLink(d)) ensureTargetLinked(s, d);
        if (d.state == Drone.State.WAITING_FOR_PLAYER) d.state = Drone.State.RETURN_TO_SHIP;
        if (d.state == Drone.State.FOLLOW_SHIP) { updateFollow(s, d, dt); return false; }
        if (d.state == Drone.State.TRANSIT_TO_TARGET) { updateTransitToTarget(d, dt); return false; }
        if (d.state == Drone.State.ORBIT_MINING) { updateOrbitMining(d, dt); return false; }
        if (d.state == Drone.State.RETURN_TO_SHIP) { updateReturnToShip(s, d, dt); return false; }
        return updateRecalling(s, d, dt);
    }

    private static boolean needsTargetLink(Drone d) {
        return d.targetName != null && d.targetPosSupplier == null;
    }

    private static void ensureTargetLinked(GameState s, Drone d) {
        for (StarSystem.Planet p : s.starSystem.planets) {
            if (p.name.equals(d.targetName)) {
                linkTarget(d, p.radius, p.getDeposits(s.starSystem.isCoreFederation), () -> p.position);
                return;
            }
            if (tryLinkMoon(d, p)) return;
        }
        linkAsteroidTarget(s, d);
    }

    private static boolean tryLinkMoon(Drone d, StarSystem.Planet p) {
        for (StarSystem.Moon m : p.moons) {
            if (m.name.equals(d.targetName)) {
                linkTarget(d, m.radius, m.deposits, () -> m.position);
                return true;
            }
        }
        return false;
    }

    private static void linkTarget(Drone d, float radius, java.util.List<MineralRegistry.OreDeposit> deposits,
                                   java.util.function.Supplier<Vector3f> posSupplier) {
        d.targetRadius = radius;
        d.targetDeposits = deposits;
        d.targetPosSupplier = posSupplier;
        d.lastTargetPos.set(posSupplier.get());
    }

    private static void linkAsteroidTarget(GameState s, Drone d) {
        if (s.asteroidField == null) return;
        int hash = d.targetName.lastIndexOf('#');
        if (hash < 0) return;
        try {
            int idx = Integer.parseInt(d.targetName.substring(hash + 1).trim()) - 1;
            if (idx >= 0 && idx < s.asteroidField.getInstanceCount()) {
                TargetInfo ast = s.asteroidField.getTargetInfo(idx, () -> s.currentElapsed);
                linkTarget(d, ast.radius, ast.deposits, ast::getPosition);
            }
        } catch (NumberFormatException ignored) {}
    }

    private static void updateFollow(GameState s, Drone d, float dt) {
        d.orbitAngle += dt * 0.85f;
        Vector3f goal = new Vector3f(
            s.ship.position.x + (float) Math.cos(d.orbitAngle) * 3.4f,
            s.ship.position.y + 0.9f + 0.25f * (float) Math.sin(d.orbitAngle * 2f),
            s.ship.position.z + (float) Math.sin(d.orbitAngle) * 3.4f
        );
        moveToward(d, goal, dt, DRONE_SPEED);
    }

    private static void updateTransitToTarget(Drone d, float dt) {
        Vector3f targetPos = d.resolveTargetPosition();
        float orbitR = Math.max(2.2f, d.targetRadius + 2.4f);
        if (d.position.distance(targetPos) <= orbitR + 0.8f) {
            d.state = Drone.State.ORBIT_MINING;
            return;
        }
        moveToward(d, targetPos, dt, DRONE_SPEED);
    }

    private static void updateOrbitMining(Drone d, float dt) {
        Vector3f targetPos = d.resolveTargetPosition();
        float orbitR = Math.max(2.2f, d.targetRadius + 2.4f);
        if (d.position.distance(targetPos) > orbitR + 2.5f) {
            d.state = Drone.State.TRANSIT_TO_TARGET;
            return;
        }
        d.orbitAngle += dt * 1.15f;
        Vector3f goal = new Vector3f(
            targetPos.x + (float) Math.cos(d.orbitAngle) * orbitR,
            targetPos.y + 0.4f * (float) Math.sin(d.orbitAngle * 2f),
            targetPos.z + (float) Math.sin(d.orbitAngle) * orbitR
        );
        moveToward(d, goal, dt, DRONE_SPEED * 1.2f);

        d.miningProgress += dt;
        if (d.miningProgress >= MINE_SECONDS_PER_UNIT) {
            d.miningProgress -= MINE_SECONDS_PER_UNIT;
            extractOreUnit(d);
            if (d.getTotalCargoCount() >= d.cargoCapacity) d.state = Drone.State.RETURN_TO_SHIP;
        }
    }

    private static void extractOreUnit(Drone d) {
        MineralRegistry.OreType picked = pickProportionalOre(d);
        d.addOre(picked);
    }

    /** Smooth weighted round-robin so mined ores match the body's deposit percentages. */
    private static MineralRegistry.OreType pickProportionalOre(Drone d) {
        if (d.targetDeposits == null || d.targetDeposits.isEmpty()) return MineralRegistry.OreType.HEMATITE;
        int totalWeight = 0;
        MineralRegistry.OreType bestOre = d.targetDeposits.get(0).ore;
        int bestScore = Integer.MIN_VALUE;
        for (MineralRegistry.OreDeposit dep : d.targetDeposits) {
            int w = Math.max(1, dep.percent);
            totalWeight += w;
            int updated = d.ratioCredits.getOrDefault(dep.ore, 0) + w;
            d.ratioCredits.put(dep.ore, updated);
            if (updated > bestScore) {
                bestScore = updated;
                bestOre = dep.ore;
            }
        }
        d.ratioCredits.put(bestOre, bestScore - totalWeight);
        return bestOre;
    }

    private static void updateReturnToShip(GameState s, Drone d, float dt) {
        if (d.depositMode == Drone.DepositMode.STATION && d.depositStationId != null) {
            deliverToStation(s, d, dt);
            return;
        }
        moveToward(d, s.ship.position, dt, DRONE_SPEED);
        if (d.position.distance(s.ship.position) > DOCK_DISTANCE) return;

        if (!tryDepositOreTo(s, d, s.ship.inventory, "SHIP CARGO")) {
            s.setStatus("SHIP CARGO FULL - DRONE HOLDING ORE");
            d.state = Drone.State.FOLLOW_SHIP;
            return;
        }
        d.state = (d.targetName != null) ? Drone.State.TRANSIT_TO_TARGET : Drone.State.FOLLOW_SHIP;
    }

    private static void deliverToStation(GameState s, Drone d, float dt) {
        Vector3f dropPos = resolveStationPos(s, d);
        moveToward(d, dropPos, dt, DRONE_SPEED);
        if (d.position.distance(dropPos) > DOCK_DISTANCE + 0.6f) return;

        ShipInventory hangar = s.stationHangars.computeIfAbsent(
            d.depositStationId, k -> new ShipInventory(500_000.0, 250_000.0, false));
        String label = (d.depositStationName != null) ? d.depositStationName : "STATION";
        if (!tryDepositOreTo(s, d, hangar, label)) {
            s.setStatus(label + " HANGAR FULL - DRONE HOLDING ORE");
            d.state = Drone.State.FOLLOW_SHIP;
            return;
        }
        d.state = (d.targetName != null) ? Drone.State.TRANSIT_TO_TARGET : Drone.State.FOLLOW_SHIP;
    }

    private static Vector3f resolveStationPos(GameState s, Drone d) {
        for (StarSystem.MarketStation st : s.starSystem.marketStations) {
            if (st.id.equals(d.depositStationId)) {
                d.depositStationPos.set(st.position);
                return st.position;
            }
        }
        return d.depositStationPos;
    }

    private static boolean updateRecalling(GameState s, Drone d, float dt) {
        moveToward(d, s.ship.position, dt, DRONE_SPEED * 1.25f);
        if (d.position.distance(s.ship.position) > DOCK_DISTANCE) return false;

        tryDepositOreTo(s, d, s.ship.inventory, "SHIP CARGO");
        if (!s.ship.inventory.addOrStack(d.type.toItemSpec(), 1)) {
            s.setStatus("SHIP CARGO FULL - CANNOT RECALL DRONE");
            d.state = Drone.State.FOLLOW_SHIP;
            return false;
        }
        if (s.selectedTarget != null && s.selectedTarget.drone == d) s.selectedTarget = null;
        s.setStatus("RECALLED " + d.type.displayName + " #" + d.id + " TO CARGO");
        return true;
    }

    private static boolean tryDepositOreTo(GameState s, Drone d, ShipInventory dest, String destName) {
        if (d.cargoHold.isEmpty()) return true;
        int depositedTotal = 0;
        Iterator<Map.Entry<MineralRegistry.OreType, Integer>> it = d.cargoHold.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<MineralRegistry.OreType, Integer> entry = it.next();
            int qty = entry.getValue();
            if (qty <= 0) { it.remove(); continue; }
            if (!dest.addOrStack(oreToItemSpec(entry.getKey()), qty)) return false;
            depositedTotal += qty;
            it.remove();
        }
        if (depositedTotal > 0) {
            s.setStatus("DRONE #" + d.id + " DEPOSITED " + depositedTotal + "X RAW ORE TO " + destName);
        }
        return true;
    }

    private static ShipInventory.ItemSpec oreToItemSpec(MineralRegistry.OreType ore) {
        String id = "ORE_" + ore.name();
        String code = rawOreShortCode(ore);
        return new ShipInventory.ItemSpec(id, ore.displayName + " ORE", code, "ORE", true, 3.80, 0.80);
    }

    private static String rawOreShortCode(MineralRegistry.OreType ore) {
        if (ore == MineralRegistry.OreType.WATER_ICE) return "ICE";
        if (ore == MineralRegistry.OreType.GAS_HARVEST) return "GAS";
        String n = ore.displayName.replace(" ", "");
        return (n.length() <= 3) ? n : n.substring(0, 3);
    }

    private static void moveToward(Drone d, Vector3f goal, float dt, float speed) {
        Vector3f delta = new Vector3f(goal).sub(d.position);
        float dist = delta.length();
        if (dist < 0.05f) return;
        float step = Math.min(dist, speed * dt);
        delta.mul(step / dist);
        d.position.add(delta);
        d.yaw = (float) Math.atan2(delta.x, delta.z);
    }
}
