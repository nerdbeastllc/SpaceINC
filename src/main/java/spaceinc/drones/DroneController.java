package spaceinc.drones;

import spaceinc.combat.WreckField;
import spaceinc.combat.allies.CombatDroneController;
import spaceinc.combat.allies.DroneDamage;
import spaceinc.combat.allies.DroneEvasion;
import spaceinc.config.ItemCatalog;
import spaceinc.config.ThreatRules;
import spaceinc.drones.logistics.LogisticsDroneController;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.items.OrePurity;
import spaceinc.items.ShipInventory;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Manages drone deployment, 3D picking and AI simulation. Orders are given by FleetCommand.
 */
public final class DroneController {
    static final float DRONE_SPEED = 16.0f;
    private static final float DOCK_DISTANCE = 2.6f;
    private static final float MINE_SECONDS_PER_UNIT = 1.25f;

    private DroneController() {}

    public static void deployStack(GameState s, ShipInventory inv, ShipInventory.CargoItem item) {
        if (item == null || inv != s.ship.inventory) return;
        DroneType type = DroneType.fromItemId(item.id);
        if (type == null) return;

        int count = Math.max(1, item.count);
        List<Drone> launched = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            float ang = (float) (i * 2.0 * Math.PI / Math.max(1, count));
            Vector3f spawn = new Vector3f(
                s.ship.position.x + (float) Math.cos(ang) * 2.5f,
                s.ship.position.y + 0.6f,
                s.ship.position.z + (float) Math.sin(ang) * 2.5f
            );
            launched.add(new Drone(s.nextDroneId++, type, s.currentSystemId, spawn));
        }
        s.deployedDrones.addAll(launched);
        inv.removeUnits(item, count);
        s.droneMenuTarget = null;
        TargetInfo sentTo = DeployOrders.assign(s, launched);
        String to = sentTo == null ? "" : ", SENT TO MINE " + sentTo.name;
        s.setStatus("DEPLOYED " + count + "X " + type.displayName + to);
    }

    public static int countDeployedInSystem(GameState s) {
        int n = 0;
        for (Drone d : s.deployedDrones) {
            if (d.systemId.equals(s.currentSystemId) && d.state != Drone.State.RECALLING) n++;
        }
        return n;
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
            DroneBoosts.apply(s, d);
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
        if (stepInFight(s, d, dt) || stepSpecialist(s, d, dt)) return false;
        if (needsTargetLink(d)) ensureTargetLinked(s, d);
        if (d.state == Drone.State.WAITING_FOR_PLAYER) d.state = Drone.State.RETURN_TO_SHIP;
        if (d.state == Drone.State.FOLLOW_SHIP && SalvageOrder.next(s, d)) return false;
        if (d.state == Drone.State.FOLLOW_SHIP) { follow(s, d, dt); resumeWhenRoom(s, d); return false; }
        if (d.state == Drone.State.TRANSIT_TO_TARGET) { updateTransitToTarget(d, dt); return false; }
        if (d.state == Drone.State.ORBIT_MINING) { updateOrbitMining(s, d, dt); return false; }
        if (d.state == Drone.State.RETURN_TO_SHIP) { updateReturnToShip(s, d, dt); return false; }
        return updateRecalling(s, d, dt);
    }

    /** A builder, hauler or repairer busy at its own work does nothing else. */
    private static boolean stepSpecialist(GameState s, Drone d, float dt) {
        if (d.type.canBuild && BuilderDroneController.step(s, d, dt)) return true;
        if (d.type.canHaul && LogisticsDroneController.step(s, d, dt)) return true;
        return d.type.canRepair && RepairDroneController.step(s, d, dt);
    }

    /** A drone out of action, running from raiders or fighting does nothing else. */
    private static boolean stepInFight(GameState s, Drone d, float dt) {
        return DroneDamage.step(s, d, dt) || DroneEvasion.step(s, d, dt) || CombatDroneController.step(s, d, dt);
    }

    private static boolean needsTargetLink(Drone d) {
        return d.targetName != null && d.targetPosSupplier == null;
    }

    static void ensureTargetLinked(GameState s, Drone d) {
        if (WreckField.relink(s, d) || s.discoveries.sites.relink(s, d) || s.wells.relink(s, d)) return;
        if (tryLinkStar(s, d)) return;
        for (StarSystem.Planet p : s.starSystem.planets) {
            if (p.name.equals(d.targetName)) {
                linkTarget(d, p.radius, p.getDeposits(s.starSystem.isCoreFederation), () -> p.position);
                return;
            }
            if (tryLinkMoon(d, p)) return;
        }
        linkAsteroidTarget(s, d);
    }

    private static boolean tryLinkStar(GameState s, Drone d) {
        for (StarSystem.StarBody star : s.starSystem.stars) {
            if (star.name.equals(d.targetName)) {
                linkTarget(d, star.starType.radius,
                    MineralRegistry.forStar(s.starSystem.isCoreFederation), () -> star.position);
                return true;
            }
        }
        return false;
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
                TargetInfo ast = s.asteroidField.getTargetInfo(idx, s.starSystem::orbitTime);
                linkTarget(d, ast.radius, ast.deposits, ast::getPosition);
            }
        } catch (NumberFormatException ignored) {}
    }

    /** Keeps the drone circling close beside the ship. */
    public static void follow(GameState s, Drone d, float dt) {
        d.orbitAngle += dt * 0.85f;
        Vector3f goal = new Vector3f(
            s.ship.position.x + (float) Math.cos(d.orbitAngle) * 3.4f,
            s.ship.position.y + 0.9f + 0.25f * (float) Math.sin(d.orbitAngle * 2f),
            s.ship.position.z + (float) Math.sin(d.orbitAngle) * 3.4f
        );
        DroneWarp.fly(s, d, goal, dt, DRONE_SPEED);
    }

    /** A drone left holding ore for want of room delivers it as soon as some of it fits. */
    private static void resumeWhenRoom(GameState s, Drone d) {
        if (d.cargoHold.isEmpty()) return;
        ShipInventory dest = isBoundForStation(d) ? hangarFor(s, d) : s.ship.inventory;
        boolean room = d.cargoHold.entrySet().stream()
            .anyMatch(e -> dest.canAccept(e.getKey().item, e.getValue()));
        if (room) d.state = Drone.State.RETURN_TO_SHIP;
    }

    static boolean isBoundForStation(Drone d) {
        return d.depositMode == Drone.DepositMode.STATION && d.depositStationId != null;
    }

    static ShipInventory hangarFor(GameState s, Drone d) {
        return s.stationHangars.computeIfAbsent(
            d.depositStationId, k -> new ShipInventory(500_000.0, 250_000.0, false));
    }

    private static void updateTransitToTarget(Drone d, float dt) {
        Vector3f targetPos = d.resolveTargetPosition();
        float orbitR = orbitRadius(d);
        if (d.position.distance(targetPos) <= orbitR + 0.8f) {
            d.state = Drone.State.ORBIT_MINING;
            return;
        }
        moveToward(d, targetPos, dt, DRONE_SPEED);
    }

    private static void updateOrbitMining(GameState s, Drone d, float dt) {
        Vector3f targetPos = d.resolveTargetPosition();
        float orbitR = orbitRadius(d);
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

        float secondsPerUnit = secondsPerUnit(s, d);
        d.miningProgress += dt;
        if (d.miningProgress >= secondsPerUnit) {
            d.miningProgress -= secondsPerUnit;
            extractOreUnit(s, d);
            if (d.getTotalCargoCount() >= d.cargoCapacity) d.state = Drone.State.RETURN_TO_SHIP;
        }
    }

    /** How far from its target's centre a drone circles while it mines. */
    static float orbitRadius(Drone d) {
        return Math.max(2.2f, d.targetRadius + 2.4f);
    }

    /**
     * An ore scanner fills the bigger hold just as fast: each unit takes less time. Purer rock comes out
     * faster too; wrecks, strip sites and wells are not rock, and purity does not touch them.
     */
    static float secondsPerUnit(GameState s, Drone d) {
        double purity = d.takeTargetUnit == null ? OrePurity.yieldFactor(d.targetDeposits) : 1.0;
        return (float) (MINE_SECONDS_PER_UNIT / (DroneBoosts.yieldFactor(s) * purity));
    }

    /** Mines a unit; the work warms the system, drawing hostiles. */
    static void extractOreUnit(GameState s, Drone d) {
        if (d.takeTargetUnit != null && !d.takeTargetUnit.getAsBoolean()) {
            stopMining(d);
            return;
        }
        MineralRegistry.OreType picked = pickProportionalOre(d);
        d.addOre(picked);
        s.combat.heat.add(d.systemId, ThreatRules.get().heat().gains().perOreUnit());
    }

    /** Ends a drone's mining job, as when its wreck is stripped bare: it delivers what it holds. */
    public static void stopMining(Drone d) {
        d.clearJob();
        d.state = d.cargoHold.isEmpty() ? Drone.State.FOLLOW_SHIP : Drone.State.RETURN_TO_SHIP;
    }

    /** Smooth weighted round-robin so mined ores match the body's deposit percentages. */
    private static MineralRegistry.OreType pickProportionalOre(Drone d) {
        if (d.targetDeposits == null || d.targetDeposits.isEmpty()) return MineralRegistry.requireOre("HEMATITE");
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
        if (isBoundForStation(d)) {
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

        ShipInventory hangar = hangarFor(s, d);
        String label = (d.depositStationName != null) ? d.depositStationName : "STATION";
        if (!tryDepositOreTo(s, d, hangar, label)) {
            s.setStatus(label + " HANGAR FULL - DRONE HOLDING ORE");
            d.state = Drone.State.FOLLOW_SHIP;
            return;
        }
        d.state = (d.targetName != null) ? Drone.State.TRANSIT_TO_TARGET : Drone.State.FOLLOW_SHIP;
    }

    static Vector3f resolveStationPos(GameState s, Drone d) {
        for (StarSystem.MarketStation st : s.starSystem.marketStations) {
            if (st.id.equals(d.depositStationId)) {
                d.depositStationPos.set(st.position);
                return st.position;
            }
        }
        return d.depositStationPos;
    }

    private static boolean updateRecalling(GameState s, Drone d, float dt) {
        DroneWarp.fly(s, d, s.ship.position, dt, DRONE_SPEED * 1.25f);
        if (d.position.distance(s.ship.position) > DOCK_DISTANCE) return false;

        if (!tryStow(s, d)) {
            s.setStatus("SHIP CARGO FULL - CANNOT RECALL DRONE");
            d.clearJob();
            d.state = Drone.State.FOLLOW_SHIP;
            return false;
        }
        if (s.selectedTarget != null && s.selectedTarget.drone == d) s.selectedTarget = null;
        s.ship.autopilot.release(d);
        s.cameraFocus.release(d);
        s.setStatus("RECALLED " + d.type.displayName + " #" + d.id + " TO CARGO");
        return true;
    }

    /** Moves what the drone carries, then the drone itself, into the ship's cargo hold. */
    private static boolean tryStow(GameState s, Drone d) {
        boolean oreOut = tryDepositOreTo(s, d, s.ship.inventory, "SHIP CARGO");
        boolean partsOut = tryUnloadParts(s.ship.inventory, d);
        return oreOut && partsOut && s.ship.inventory.addOrStack(d.type.toItemSpec(), 1);
    }

    /** Parts that config no longer defines are dropped. */
    private static boolean tryUnloadParts(ShipInventory dest, Drone d) {
        Iterator<Map.Entry<String, Integer>> it = d.itemCargo.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Integer> entry = it.next();
            ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(entry.getKey());
            if (spec == null || dest.addOrStack(spec, entry.getValue())) it.remove();
        }
        return d.itemCargo.isEmpty();
    }

    /** Returns true if the drone's hold is empty afterwards. */
    private static boolean tryDepositOreTo(GameState s, Drone d, ShipInventory dest, String destName) {
        if (d.cargoHold.isEmpty()) return true;
        int depositedTotal = 0;
        Iterator<Map.Entry<MineralRegistry.OreType, Integer>> it = d.cargoHold.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<MineralRegistry.OreType, Integer> entry = it.next();
            int qty = entry.getValue();
            if (qty <= 0) { it.remove(); continue; }
            if (!dest.addOrStack(entry.getKey().item, qty)) continue;
            depositedTotal += qty;
            it.remove();
        }
        if (depositedTotal > 0) {
            s.setStatus("DRONE #" + d.id + " DEPOSITED " + depositedTotal + "X RAW ORE TO " + destName);
        }
        return d.cargoHold.isEmpty();
    }

    public static void moveToward(Drone d, Vector3f goal, float dt, float speed) {
        Vector3f delta = new Vector3f(goal).sub(d.position);
        float dist = delta.length();
        if (dist < 0.05f) return;
        float step = Math.min(dist, speed * d.speedFactor * dt);
        delta.mul(step / dist);
        d.position.add(delta);
        d.yaw = (float) Math.atan2(delta.x, delta.z);
    }
}
