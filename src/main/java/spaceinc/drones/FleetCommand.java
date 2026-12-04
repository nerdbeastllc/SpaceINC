package spaceinc.drones;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.allies.DroneOrder;
import spaceinc.config.DroneCombatRules;
import spaceinc.drones.logistics.LogisticsDroneController;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.ship.Autopilot;
import spaceinc.world.StarSystem;

import java.util.List;
import java.util.function.Consumer;

/**
 * Orders for the player's drones. They go to the selected drones, or to every drone in
 * this system when none is selected. A drone in another system, on its way back into
 * the cargo hold, or knocked out takes no orders.
 */
public final class FleetCommand {
    /** How far inside the tow range the ship stops when it flies to a disabled drone. */
    private static final float TOW_APPROACH = 0.5f;

    private FleetCommand() {}

    public static boolean isCommandable(GameState s, Drone d) {
        return d.systemId.equals(s.currentSystemId) && d.state != Drone.State.RECALLING && !d.isKnockedOut();
    }

    public static List<Drone> commandable(GameState s) {
        return s.deployedDrones.stream().filter(d -> isCommandable(s, d)).toList();
    }

    public static List<Drone> selected(GameState s) {
        return commandable(s).stream().filter(d -> s.fleet.isSelected(d.id)).toList();
    }

    /** The drones the next order goes to. */
    public static List<Drone> ordered(GameState s) {
        List<Drone> selected = selected(s);
        return selected.isEmpty() ? commandable(s) : selected;
    }

    public static List<Drone> miners(GameState s) {
        return ordered(s).stream().filter(d -> d.type.canMine).toList();
    }

    public static List<Drone> builders(GameState s) {
        return ordered(s).stream().filter(d -> d.type.canBuild).toList();
    }

    public static List<Drone> haulers(GameState s) {
        return ordered(s).stream().filter(d -> d.type.canHaul).toList();
    }

    public static List<Drone> fighters(GameState s) {
        return ordered(s).stream().filter(d -> d.type.canCombat).toList();
    }

    /** True if any drone here could mine, whether or not it is selected. */
    public static boolean hasMiners(GameState s) {
        return commandable(s).stream().anyMatch(d -> d.type.canMine);
    }

    /** True if any drone here could build, whether or not it is selected. */
    public static boolean hasBuilders(GameState s) {
        return commandable(s).stream().anyMatch(d -> d.type.canBuild);
    }

    /** True if any drone here could haul, whether or not it is selected. */
    static boolean hasHaulers(GameState s) {
        return commandable(s).stream().anyMatch(d -> d.type.canHaul);
    }

    public static void assignMiningTarget(GameState s, TargetInfo target) {
        if (!hasDeposits(target)) return;
        int count = giveEach(miners(s), d -> {
            d.salvaging = false;
            d.assignMiningTarget(target);
        });
        if (count > 0) s.setStatus("ASSIGNED " + count + " MINING DRONE(S) TO " + target.name);
    }

    public static boolean hasDeposits(TargetInfo target) {
        return target != null && target.deposits != null && !target.deposits.isEmpty();
    }

    public static void dropOffAtStation(GameState s, StarSystem.MarketStation station) {
        if (station == null) return;
        int count = giveEach(miners(s), d -> d.assignDepositStation(station));
        if (count > 0) s.setStatus("MINING DRONES (" + count + ") DROPOFF SET TO " + station.name);
    }

    public static void dropOffAtShip(GameState s) {
        int count = giveEach(miners(s), Drone::assignDepositShip);
        if (count > 0) s.setStatus("MINING DRONES (" + count + ") DROPOFF SET TO PLAYER CORVETTE");
    }

    /**
     * Ends the drones' jobs. A miner delivers the ore it holds, then follows the ship; a
     * logistics drone takes the goods it holds back where they came from.
     */
    public static void stop(GameState s) {
        int count = giveEach(ordered(s), FleetCommand::stop);
        if (count > 0) s.setStatus("STOPPED " + count + " DRONE(S)");
    }

    private static void stop(Drone d) {
        d.salvaging = false;
        if (d.type.canCombat) {
            d.order = DroneOrder.STOP;
            d.attackTarget = null;
        }
        if (d.type.canHaul) {
            LogisticsDroneController.stop(d);
            return;
        }
        d.clearJob();
        d.state = d.cargoHold.isEmpty() ? Drone.State.FOLLOW_SHIP : Drone.State.RETURN_TO_SHIP;
    }

    /** Gives the ordered combat drones an order; attacking needs a target locked or being locked. */
    public static void fight(GameState s, DroneOrder order) {
        CombatTarget target = s.combat.lock.target();
        if (order == DroneOrder.ATTACK_TARGET && target == null) {
            s.setStatus("LOCK A TARGET FIRST");
            return;
        }
        int count = giveEach(fighters(s), d -> {
            d.order = order;
            d.attackTarget = order == DroneOrder.ATTACK_TARGET ? target : null;
        });
        if (count == 0) return;
        String what = order == DroneOrder.ATTACK_TARGET ? "ATTACK " + target.name() : order.label;
        s.setStatus("COMBAT DRONES (" + count + "): " + what);
    }

    /** Brings the ordered drones back into the cargo hold. */
    public static void recall(GameState s) {
        int count = giveEach(ordered(s), d -> startRecall(s, d));
        if (count > 0) s.setStatus("RECALLING " + count + " DRONE(S) TO SHIP");
    }

    public static void recall(GameState s, Drone drone) {
        if (drone == null || !drone.systemId.equals(s.currentSystemId)) return;
        if (drone.state == Drone.State.DISABLED) {
            flyToTow(s, drone);
            return;
        }
        if (drone.isKnockedOut()) {
            s.setStatus(knockedOutMessage(drone));
            return;
        }
        startRecall(s, drone);
        s.setStatus("RECALLING " + drone.type.displayName + " #" + drone.id);
    }

    /** Recalls every drone in this system, selected or not. */
    public static void recallAll(GameState s) {
        int count = giveEach(s.deployedDrones.stream()
                .filter(d -> d.systemId.equals(s.currentSystemId) && !d.isKnockedOut()).toList(),
            d -> startRecall(s, d));
        if (count > 0) s.setStatus("RECALLING " + count + " DRONE(S) TO SHIP");
    }

    /**
     * Flies the ship close enough to a disabled drone to take it in tow; the autopilot lets go
     * once the drone is in tow.
     */
    public static void flyToTow(GameState s, Drone d) {
        float close = (float) DroneCombatRules.get().ranges().recoverDistance() * TOW_APPROACH;
        s.ship.autopilot.engageAtRange(TargetInfo.forDrone(d), close, Autopilot.RangeMode.KEEP_AT_RANGE);
        s.setStatus("AUTOPILOT: FLYING TO " + TargetInfo.droneName(d) + " TO TAKE IT IN TOW");
    }

    /** Why a knocked out drone cannot come back aboard yet. */
    static String knockedOutMessage(Drone d) {
        if (d.state == Drone.State.IN_TOW) return TargetInfo.droneName(d) + " NEEDS REPAIR AT A STATION FIRST";
        return String.format("%s IS DISABLED - FLY WITHIN %.0f KM TO TAKE IT IN TOW", TargetInfo.droneName(d),
            DroneCombatRules.get().ranges().recoverDistance());
    }

    private static void startRecall(GameState s, Drone d) {
        d.salvaging = false;
        d.state = Drone.State.RECALLING;
        s.fleet.deselect(d.id);
    }

    /** Returns how many drones got the order. The list is fixed before any of them changes. */
    private static int giveEach(List<Drone> drones, Consumer<Drone> order) {
        drones.forEach(order);
        return drones.size();
    }
}
