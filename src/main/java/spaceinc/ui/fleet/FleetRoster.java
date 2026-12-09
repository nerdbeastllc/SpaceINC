package spaceinc.ui.fleet;

import spaceinc.combat.Hitpoints;
import spaceinc.drones.Drone;
import spaceinc.drones.logistics.SupplySite;
import spaceinc.drones.logistics.SupplySites;
import spaceinc.game.GameState;

import java.util.Comparator;
import java.util.List;

/**
 * What the fleet command window lists: one row for every drone the player has out,
 * those in this system first.
 */
public final class FleetRoster {
    static final List<String> HEADINGS = List.of("DRONE", "STATUS", "TARGET", "DROPOFF", "CARGO", "HULL");
    private static final String NONE = "-";

    /**
     * One drone's line.
     *
     * @param here  true if the drone is in the system the player is in
     * @param cells the text under each heading
     */
    record Row(Drone drone, boolean here, List<String> cells) {}

    private FleetRoster() {}

    static List<Row> rows(GameState s) {
        Comparator<Drone> order = Comparator
            .comparing((Drone d) -> !d.systemId.equals(s.currentSystemId))
            .thenComparing(d -> d.systemId)
            .thenComparingInt(d -> d.id);
        return s.deployedDrones.stream().sorted(order).map(d -> row(s, d)).toList();
    }

    private static Row row(GameState s, Drone d) {
        boolean here = d.systemId.equals(s.currentSystemId);
        String status = here ? status(d) : awayStatus(d);
        String target = here ? target(d) : awayTarget(s, d);
        return new Row(d, here, List.of("#" + d.id + " " + d.type.key, status, target, dropoff(s, d), cargo(d),
            hull(d)));
    }

    /**
     * A drone in another system: one working there (a miner, builder or repair drone), or a
     * miner waiting for the player with a full hold, says what it is doing; any other drone is
     * idle until the player comes back.
     */
    static String awayStatus(Drone d) {
        return isAtWorkAway(d) ? d.state.label : "AWAY";
    }

    /** The system a drone is in and, if it is working there, what it mines. */
    private static String awayTarget(GameState s, Drone d) {
        String where = "IN " + s.galaxyMap.findById(d.systemId).name;
        return isAtWorkAway(d) && d.targetName != null ? where + " · " + d.targetName : where;
    }

    private static boolean isAtWorkAway(Drone d) {
        return hasRoundUnderWay(d) || d.state == Drone.State.WAITING_FOR_PLAYER;
    }

    /** A repair drone with nothing to mend has a round but is not under way. */
    private static boolean hasRoundUnderWay(Drone d) {
        return d.offscreen != null && d.state != Drone.State.FOLLOW_SHIP;
    }

    /** What the drone works on; for a combat drone, its order or what it was told to attack. */
    private static String target(Drone d) {
        if (!d.type.canCombat || d.isKnockedOut()) return orNone(d.targetName);
        return d.attackTarget != null ? d.attackTarget.name() : d.order.label;
    }

    /** The share of its hull the drone has left. */
    public static String hull(Drone d) {
        Hitpoints.Capacity max = d.capacity();
        return Math.round(100.0 * d.hitpoints.hull(max) / max.hull()) + "%";
    }

    /**
     * What the drone is doing, in the player's words. A drone beside the ship with ore, or
     * hauled goods, aboard is waiting for room to put it.
     */
    public static String status(Drone d) {
        if (d.state != Drone.State.FOLLOW_SHIP) return d.state.label;
        if (!d.cargoHold.isEmpty() || (d.type.canHaul && !d.itemCargo.isEmpty())) return "NO ROOM";
        return d.hasJob() ? d.state.label : "IDLE";
    }

    /** True for a drone with nothing to do. */
    static boolean isIdle(Drone d) {
        return d.isIdle();
    }

    private static String dropoff(GameState s, Drone d) {
        if (d.type.canHaul) return pickup(s, d);
        if (!d.type.canMine) return NONE;
        boolean station = d.depositMode == Drone.DepositMode.STATION;
        return station ? orNone(d.depositStationName) : "SHIP";
    }

    /** Where a logistics drone is fetching from, while it is on its way there. */
    private static String pickup(GameState s, Drone d) {
        if (d.state != Drone.State.TRANSIT_TO_PICKUP || !d.systemId.equals(s.currentSystemId)) return NONE;
        SupplySite source = SupplySites.find(s, d.pickupSiteId);
        return source == null ? NONE : "FROM " + source.name();
    }

    private static String cargo(Drone d) {
        if (d.type.canHaul) return Math.round(100.0 * d.itemCargoMassKg() / d.type.hold.massKg()) + "%";
        if (d.type.canBuild) return d.getBuildCargoCount() + "/" + d.buildCapacity;
        return d.type.canMine ? d.getTotalCargoCount() + "/" + d.cargoCapacity : NONE;
    }

    private static String orNone(String text) {
        return text == null ? NONE : text;
    }
}
