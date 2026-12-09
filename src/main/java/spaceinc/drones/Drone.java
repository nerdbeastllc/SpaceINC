package spaceinc.drones;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.Hitpoints;
import spaceinc.combat.allies.DroneOrder;
import spaceinc.combat.weapons.WeaponMount;
import spaceinc.config.DroneCombatRules;
import spaceinc.game.TargetInfo;
import spaceinc.items.CargoLimits;
import spaceinc.items.MineralRegistry;
import spaceinc.world.StarSystem;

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
        ORBIT_BUILDING("BUILDING"),
        LOGISTICS_STANDBY("STANDBY"),
        NO_SOURCE("NO SOURCE"),
        TRANSIT_TO_PICKUP("FETCHING"),
        TRANSIT_TO_DROPOFF("DELIVERING"),
        DROPOFF_BLOCKED("HANGAR FULL"),
        RETURNING_CARGO("RETURNING"),
        EVADING("EVADING"),
        DISABLED("DISABLED"),
        IN_TOW("IN TOW"),
        GUARDING("GUARDING"),
        ENGAGING("ENGAGING"),
        REPAIRING("REPAIRING");

        /** What the player is told the drone is doing. */
        public final String label;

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
    /** The system the drone is in; changes only when it jumps with the ship (see {@link DroneJump}). */
    public String systemId;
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
    /** Units of ore the drone carries a trip; the ship's ore scanner raises it (see {@link DroneBoosts}). */
    public int cargoCapacity = DroneBoosts.BASE_CARGO;
    /** How much faster than usual the drone flies; the ship's telemetry link raises it. */
    public float speedFactor = 1f;
    public float miningProgress = 0f;
    /** For a target that runs out, such as a wreck: takes one unit, or says there is none left. */
    public java.util.function.BooleanSupplier takeTargetUnit = null;
    /** Set while told to salvage wrecks one after another; see {@link SalvageOrder}. */
    public boolean salvaging;
    /** Where the drone has got to on its round while the player is in another system; null otherwise. */
    public OffscreenRound offscreen;

    public String buildStructureId = null;
    public String supplyStationId = null;
    /** Items aboard by item id: a builder's parts, or what a logistics drone hauls. */
    public final Map<String, Integer> itemCargo = new java.util.LinkedHashMap<>();
    public int buildCapacity = 6;
    public float buildProgress = 0f;

    /** The factory a logistics drone supplies (a station id or a structure id). */
    public String logisticsSiteId = null;
    /** Where a logistics drone is fetching from, or where the goods aboard came from. */
    public String pickupSiteId = null;
    /** Units a logistics drone means to load at its pickup site, by item id. */
    public final Map<String, Integer> pickupPlan = new java.util.LinkedHashMap<>();
    /** Seconds until a logistics drone looks for work, or tries its delivery, again. Never saved. */
    public float replanTimer = 0f;

    /** Damage to the drone's shield and hull. */
    public final Hitpoints hitpoints = new Hitpoints();
    /** What a combat drone has been told to do in a fight. */
    public DroneOrder order = DroneOrder.GUARD_SHIP;
    /** What a combat drone ordered to attack goes after; never saved. */
    public CombatTarget attackTarget = null;
    /** A combat drone's gun, made when it first fights; never saved. */
    public WeaponMount gun = null;
    /** How a disabled drone drifts, in km a second; never saved. */
    public final Vector3f drift = new Vector3f();
    /** Seconds an evading drone has gone with no raider near; never saved. */
    public float safeFor = 0f;
    /** Seconds until a repair drone's beam is drawn again; never saved. */
    public float beamIn = 0f;
    /** True while the drone is under warp; never saved. */
    public boolean warping;
    /** Where the drone flew to last step, to tell when that is racing away; never saved. */
    public final Vector3f lastGoal = new Vector3f();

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
            case FOLLOW_SHIP, WAITING_FOR_PLAYER, RECALLING, EVADING, IN_TOW -> true;
            case RETURN_TO_SHIP -> depositMode == DepositMode.PLAYER_SHIP;
            case TRANSIT_TO_SUPPLY -> supplyStationId == null;
            case TRANSIT_TO_TARGET, ORBIT_MINING, ORBIT_BUILDING, LOGISTICS_STANDBY, NO_SOURCE,
                 TRANSIT_TO_PICKUP, TRANSIT_TO_DROPOFF, DROPOFF_BLOCKED, RETURNING_CARGO,
                 DISABLED, GUARDING, ENGAGING, REPAIRING -> false;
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
        this.takeTargetUnit = target.takeUnit;
        this.lastTargetPos.set(target.getPosition());
        this.ratioCredits.clear();
        this.buildStructureId = null;
        this.state = State.TRANSIT_TO_TARGET;
    }

    /** How much shield and hull a drone of this kind has. */
    public Hitpoints.Capacity capacity() {
        return DroneCombatRules.get().durability().of(type.model);
    }

    /** True while the drone is out of action: drifting with no hull, or towed until it is repaired. */
    public boolean isKnockedOut() {
        return state == State.DISABLED || state == State.IN_TOW;
    }

    /** True for a drone beside the ship with nothing to do and nothing aboard: the fleet window's IDLE. */
    public boolean isIdle() {
        return state == State.FOLLOW_SHIP && !hasJob() && cargoHold.isEmpty();
    }

    /** True for a drone that works only when given a job: a miner, builder or hauler, not a guard or a medic. */
    public boolean worksToOrder() {
        return type.canMine || type.canBuild || type.canHaul;
    }

    /** True while the drone has something it was told to work on. */
    public boolean hasJob() {
        return targetName != null || buildStructureId != null || logisticsSiteId != null;
    }

    /** Forgets what the drone was told to work on. What it carries stays aboard. */
    public void clearJob() {
        targetName = null;
        targetPosSupplier = null;
        takeTargetUnit = null;
        targetDeposits = Collections.emptyList();
        ratioCredits.clear();
        miningProgress = 0f;
        buildStructureId = null;
        supplyStationId = null;
        buildProgress = 0f;
        logisticsSiteId = null;
        pickupSiteId = null;
        pickupPlan.clear();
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
        for (int n : itemCargo.values()) total += n;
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

    /** Mass of the items aboard, in kg. */
    public double itemCargoMassKg() {
        return CargoLimits.massOf(itemCargo);
    }

    /** Volume of the items aboard, in m3. */
    public double itemCargoVolumeM3() {
        return CargoLimits.volumeOf(itemCargo);
    }

    public String getCargoSummary() {
        if (type.canHaul) return CargoLimits.describeHold(itemCargo, type.hold);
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
