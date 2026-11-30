package spaceinc;

import org.joml.Vector3f;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 * Runtime state of a deployed drone operating in space.
 */
public class Drone {
    public enum State {
        FOLLOW_SHIP("FOLLOWING"),
        TRANSIT_TO_TARGET("EN ROUTE"),
        ORBIT_MINING("MINING"),
        RETURN_TO_SHIP("DELIVERING"),
        WAITING_FOR_PLAYER("WAITING"),
        RECALLING("RECALLING"),
        TRANSIT_TO_SUPPLY("GETTING PARTS"),
        ORBIT_BUILDING("BUILDING");

        /** What the player is told the drone is doing. */
        final String label;

        State(String label) {
            this.label = label;
        }
    }

    public enum DepositMode {
        PLAYER_SHIP,
        STATION
    }

    public final int id;
    public final DroneType type;
    public final String systemId;
    public final Vector3f position = new Vector3f();
    public float yaw = 0f;
    public float orbitAngle;
    public State state = State.FOLLOW_SHIP;
    public DepositMode depositMode = DepositMode.PLAYER_SHIP;
    public String depositStationId = null;
    public String depositStationName = null;
    public final Vector3f depositStationPos = new Vector3f();

    public String targetName = null;
    public float targetRadius = 1.0f;
    public final Vector3f lastTargetPos = new Vector3f();
    public List<MineralRegistry.OreDeposit> targetDeposits = Collections.emptyList();
    public Supplier<Vector3f> targetPosSupplier = null;

    public final Map<MineralRegistry.OreType, Integer> cargoHold = new TreeMap<>();
    public final Map<MineralRegistry.OreType, Integer> ratioCredits = new HashMap<>();
    public int cargoCapacity = 8;
    public float miningProgress = 0f;

    public String buildStructureId = null;
    public String supplyStationId = null;
    public final Map<String, Integer> buildCargo = new java.util.LinkedHashMap<>();
    public int buildCapacity = 6;
    public float buildProgress = 0f;

    public Drone(int id, DroneType type, String systemId, Vector3f spawnPos) {
        this.id = id;
        this.type = type;
        this.systemId = systemId;
        this.position.set(spawnPos);
        this.orbitAngle = (id * 2.1f) % (float) (Math.PI * 2.0);
    }

    /** True while the drone is flying to or staying with the player's ship. */
    public boolean isHeadingToShip() {
        return switch (state) {
            case FOLLOW_SHIP, WAITING_FOR_PLAYER, RECALLING -> true;
            case RETURN_TO_SHIP -> depositMode == DepositMode.PLAYER_SHIP;
            case TRANSIT_TO_SUPPLY -> supplyStationId == null;
            case TRANSIT_TO_TARGET, ORBIT_MINING, ORBIT_BUILDING -> false;
        };
    }

    public Vector3f resolveTargetPosition() {
        if (targetPosSupplier != null) {
            lastTargetPos.set(targetPosSupplier.get());
        }
        return lastTargetPos;
    }

    public void assignMiningTarget(TargetInfo target) {
        this.targetName = target.name;
        this.targetRadius = target.radius;
        this.targetDeposits = (target.deposits != null) ? target.deposits : Collections.emptyList();
        this.targetPosSupplier = target::getPosition;
        this.lastTargetPos.set(target.getPosition());
        this.ratioCredits.clear();
        this.buildStructureId = null;
        this.state = State.TRANSIT_TO_TARGET;
    }

    /** True while the drone has something it was told to work on. */
    boolean hasJob() {
        return targetName != null || buildStructureId != null;
    }

    /** Forgets what the drone was told to work on. What it carries stays aboard. */
    void clearJob() {
        targetName = null;
        targetPosSupplier = null;
        targetDeposits = Collections.emptyList();
        ratioCredits.clear();
        miningProgress = 0f;
        buildStructureId = null;
        supplyStationId = null;
        buildProgress = 0f;
    }

    public void assignDepositStation(StarSystem.MarketStation station) {
        this.depositMode = DepositMode.STATION;
        this.depositStationId = station.id;
        this.depositStationName = station.name;
        this.depositStationPos.set(station.position);
    }

    public void assignDepositShip() {
        this.depositMode = DepositMode.PLAYER_SHIP;
        this.depositStationId = null;
        this.depositStationName = null;
    }

    public int getBuildCargoCount() {
        int total = 0;
        for (int n : buildCargo.values()) total += n;
        return total;
    }

    public int getTotalCargoCount() {
        int total = 0;
        for (int n : cargoHold.values()) total += n;
        return total;
    }

    public void addOre(MineralRegistry.OreType ore) {
        if (ore == null || getTotalCargoCount() >= cargoCapacity) return;
        cargoHold.merge(ore, 1, Integer::sum);
    }

    public String getCargoSummary() {
        if (type.canBuild) {
            int bTotal = getBuildCargoCount();
            return (bTotal <= 0) ? ("EMPTY (0/" + buildCapacity + ")") : (bTotal + "/" + buildCapacity + " SUB-COMPONENTS");
        }
        int total = getTotalCargoCount();
        if (total <= 0) return "EMPTY (0/" + cargoCapacity + ")";
        StringBuilder sb = new StringBuilder();
        sb.append(total).append('/').append(cargoCapacity).append(" RAW ORE");
        return sb.toString();
    }
}
