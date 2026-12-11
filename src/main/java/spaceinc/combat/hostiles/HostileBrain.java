package spaceinc.combat.hostiles;

import spaceinc.combat.allies.AlliedShip;
import spaceinc.combat.allies.Allies;
import spaceinc.combat.defence.StructureDefense;
import spaceinc.config.HostileRules;
import spaceinc.drones.Drone;
import spaceinc.game.Difficulty;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.ship.SurvivalController;
import spaceinc.structures.PlayerStructure;

import org.joml.Vector3f;

/**
 * A hostile's decisions, made every reaction time of its tier: flee when hurt, leave when
 * done, otherwise pick something of the player's to hunt and close in on it. In the safer
 * tiers a simple state machine hunts the nearest thing; scavengers there go after drones
 * and structures and leave the ship alone unless it shoots them. In the outer tiers
 * {@link HostileTactics} weighs targets instead.
 */
public final class HostileBrain {
    /** Seconds a sighting hangs around the drones before it leaves. */
    static final double SIGHTING_SECONDS = 40.0;
    /** Seconds a raider with nothing to hunt patrols before it gives up and leaves. */
    static final double PATROL_SECONDS = 60.0;
    /** Seconds a roaming squad stays in the system. */
    public static final double ROAM_SECONDS = 180.0;

    private HostileBrain() {}

    /** Thinks if it is time to, then counts down to the next time. */
    static void update(GameState s, Hostile h, double dt) {
        h.age += dt;
        if (h.doing == Hostile.Doing.INBOUND) return;
        h.thinkIn -= dt;
        if (h.thinkIn > 0.0) return;
        h.thinkIn = h.profile.reactionSeconds();
        think(s, h);
    }

    public static void think(GameState s, Hostile h) {
        if (h.doing == Hostile.Doing.FLEE || h.doing == Hostile.Doing.LEAVE) return;
        if (h.mode != Hostile.Mode.SIGHTING && h.hullFraction() < h.profile.temper().fleeAt()) {
            run(h, Hostile.Doing.FLEE);
            return;
        }
        if (isDoneHere(h)) {
            run(h, Hostile.Doing.LEAVE);
            return;
        }
        if (h.profile.brain() == HostileRules.Brain.FSM) {
            h.prey = choosePrey(s, h);
            h.doing = nextDoing(h);
        } else {
            HostileTactics.think(s, h);
        }
    }

    private static void run(Hostile h, Hostile.Doing doing) {
        h.doing = doing;
        h.prey = null;
    }

    /** A sighting leaves after a look, a roaming squad after its time, a raider after patrolling with nothing to hunt. */
    private static boolean isDoneHere(Hostile h) {
        return switch (h.mode) {
            case SIGHTING -> h.age >= SIGHTING_SECONDS;
            case ROAM -> h.age >= ROAM_SECONDS;
            case RAID -> h.doing == Hostile.Doing.PATROL && h.age >= PATROL_SECONDS && h.role() != HostileRules.Role.WARLORD;
        };
    }

    /** Attack what is in reach, close in on what is not; a sighting only watches. */
    static Hostile.Doing nextDoing(Hostile h) {
        if (h.prey == null) return Hostile.Doing.PATROL;
        boolean inReach = h.position.distance(h.prey.position()) <= h.reach();
        return inReach && h.mode != Hostile.Mode.SIGHTING ? Hostile.Doing.ATTACK : Hostile.Doing.CHASE;
    }

    /**
     * The ship if it may be hunted and has provoked this hostile (or the game is BRUTAL), else the
     * nearest drone or (for a raider) working structure, else the ship if allowed.
     */
    public static Prey choosePrey(GameState s, Hostile h) {
        boolean shipAllowed = mayAttackShip(s, h);
        if (shipAllowed && huntsShip(s, h)) return new ShipPrey(s.ship);
        Prey nearest = nearestAsset(s, h);
        if (nearest != null) return nearest;
        return shipAllowed ? new ShipPrey(s.ship) : null;
    }

    /**
     * True if this hostile goes for the ship before anything else, once it may: when the ship has
     * shot at it, and always on BRUTAL.
     */
    static boolean huntsShip(GameState s, Hostile h) {
        return h.isProvoked() || s.settings.difficulty() == Difficulty.BRUTAL;
    }

    /**
     * The nearest drone, or for a raider the nearest working structure or allied ship if that is
     * nearer; a bomber takes the nearest working structure whenever there is one. Null if there
     * is nothing.
     */
    static Prey nearestAsset(GameState s, Hostile h) {
        Drone drone = nearestDrone(s, h.position);
        Prey best = drone == null ? null : new DronePrey(drone);
        if (h.mode == Hostile.Mode.SIGHTING) return best;
        PlayerStructure structure = StructureDefense.nearestWorking(s, h.position);
        if (structure != null && h.role() == HostileRules.Role.BOMBER) return new StructurePrey(structure);
        if (structure != null) best = nearer(h, best, new StructurePrey(structure));
        AlliedShip ally = Allies.nearest(s, h.position);
        return ally == null ? best : nearer(h, best, new AllyPrey(ally));
    }

    private static Prey nearer(Hostile h, Prey best, Prey other) {
        return best == null || other.position().distance(h.position) < best.position().distance(h.position) ? other : best;
    }

    /** Whether this hostile's temper lets it turn on the player's ship. */
    static boolean mayAttackShip(GameState s, Hostile h) {
        if (h.mode == Hostile.Mode.SIGHTING || s.peril != Peril.NONE) return false;
        if (s.settings.difficulty() == Difficulty.BRUTAL) return true;
        return switch (h.profile.temper().shipRule()) {
            case ALWAYS -> true;
            case WHEN_CARRYING -> h.isProvoked() || s.ship.inventory.items.stream().anyMatch(SurvivalController::isForfeit);
            case WHEN_SHOT -> h.isProvoked();
        };
    }

    /** The nearest of the player's drones here that is not out of action, or null. */
    public static Drone nearestDrone(GameState s, Vector3f from) {
        Drone best = null;
        float bestDistance = Float.MAX_VALUE;
        for (Drone d : s.deployedDrones) {
            if (!d.systemId.equals(s.currentSystemId) || d.isKnockedOut()) continue;
            float distance = d.position.distance(from);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = d;
            }
        }
        return best;
    }
}
