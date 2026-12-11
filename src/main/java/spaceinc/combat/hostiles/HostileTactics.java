package spaceinc.combat.hostiles;

import spaceinc.config.FrontierRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;

import java.util.ArrayList;
import java.util.List;

/**
 * How the smarter hostiles of the outer tiers think. They pull back to recharge a worn
 * shield, weigh every target by its worth, how hurt it is and how far, with their role
 * deciding what they favour, and in a squad they fire on their leader's target together.
 * A carrier launches its drones once it is in the fight.
 */
final class HostileTactics {
    /** A hostile that roams only goes after what comes this close. */
    static final double ROAM_SIGHT_KM = 50.0;
    /** Targets this far off are worth half as much. */
    static final double DISTANCE_HALVING_KM = 60.0;
    /** A carrier launches its drones once its prey is this close. */
    static final double LAUNCH_KM = 90.0;
    /** How much a role favours its kind of target. */
    static final double ROLE_BIAS = 4.0;
    /** How much a squad that kills drones first favours them. */
    static final double DRONE_BIAS = 1.5;

    private HostileTactics() {}

    static void think(GameState s, Hostile h) {
        if (regroups(h)) return;
        Prey prey = squadTarget(s, h);
        h.prey = prey != null ? prey : bestPrey(s, h);
        h.doing = HostileBrain.nextDoing(h);
        if (h.role() == HostileRules.Role.CARRIER) launchIfClose(s, h);
    }

    /**
     * Pulls back while the shield recharges: below the regroup share it backs off, and it
     * goes back in once over the rejoin share.
     *
     * @return true while it is regrouping
     */
    static boolean regroups(Hostile h) {
        if (h.capacity().shield() <= 0.0) return false;
        FrontierRules.Tactics tactics = FrontierRules.get().tactics();
        if (h.doing == Hostile.Doing.REGROUP) {
            if (h.shieldFraction() < tactics.rejoinShield()) return true;
            h.doing = Hostile.Doing.CHASE;
            return false;
        }
        if (h.shieldFraction() >= tactics.regroupShield() || h.prey == null) return false;
        h.doing = Hostile.Doing.REGROUP;
        return true;
    }

    /** In a squad that fires together, its leader's target, unless its role has its own. */
    static Prey squadTarget(GameState s, Hostile h) {
        if (!firesWithSquad(h)) return null;
        Hostile leader = s.combat.hostiles.leader(h.squad);
        if (leader == null || leader == h) return null;
        return isLive(s, leader.prey) ? leader.prey : null;
    }

    /** A squad-brained wingman whose role has no target of its own. */
    private static boolean firesWithSquad(Hostile h) {
        boolean inSquad = h.profile.brain() == HostileRules.Brain.SQUAD && h.squad != 0;
        return inSquad && !hasOwnTarget(h.role());
    }

    private static boolean hasOwnTarget(HostileRules.Role role) {
        return role == HostileRules.Role.BOMBER || role == HostileRules.Role.TACKLER;
    }

    private static boolean isLive(GameState s, Prey prey) {
        return prey != null && !prey.isGone(s);
    }

    /** The target worth most to this hostile, or null if there is none it may go after. */
    static Prey bestPrey(GameState s, Hostile h) {
        Prey best = null;
        double bestScore = 0.0;
        for (Prey prey : candidates(s, h)) {
            double score = score(s, h, prey);
            if (score > bestScore) {
                bestScore = score;
                best = prey;
            }
        }
        return best;
    }

    /** The player's drones and working structures here, and the ship if its temper allows; nearby ones only if roaming. */
    static List<Prey> candidates(GameState s, Hostile h) {
        List<Prey> all = new ArrayList<>();
        s.deployedDrones.stream().filter(d -> d.systemId.equals(s.currentSystemId) && !d.isKnockedOut())
            .forEach(d -> all.add(new DronePrey(d)));
        s.playerStructures.stream().filter(ps -> ps.isWorking() && ps.systemId.equals(s.currentSystemId))
            .forEach(ps -> all.add(new StructurePrey(ps)));
        if (HostileBrain.mayAttackShip(s, h)) all.add(new ShipPrey(s.ship));
        if (h.mode == Hostile.Mode.ROAM) all.removeIf(p -> p.position().distance(h.position) > ROAM_SIGHT_KM);
        return all;
    }

    /** What a target is worth: its kind and the hostile's role, how hurt it is, and how near. */
    static double score(GameState s, Hostile h, Prey prey) {
        double worth = bias(h, prey) * (2.0 - prey.healthFraction());
        if (prey.isShip() && HostileBrain.huntsShip(s, h)) worth *= 2.0;
        double distance = prey.position().distance(h.position);
        return worth / (1.0 + distance / DISTANCE_HALVING_KM);
    }

    private static double bias(Hostile h, Prey prey) {
        HostileRules.Role role = h.role();
        if (prey instanceof StructurePrey) return role == HostileRules.Role.BOMBER ? ROLE_BIAS : 1.2;
        if (prey.isShip()) return role == HostileRules.Role.TACKLER ? ROLE_BIAS : 1.0;
        return h.profile.brain() == HostileRules.Brain.SQUAD ? DRONE_BIAS : 1.0;
    }

    /** A carrier launches all its drones, once, when its prey comes close. */
    static int launchIfClose(GameState s, Hostile carrier) {
        if (carrier.launched || carrier.prey == null) return 0;
        if (carrier.prey.position().distance(carrier.position) > LAUNCH_KM) return 0;
        carrier.launched = true;
        List<String> drones = java.util.Collections.nCopies(carrier.hull.launches(), FrontierRules.get().tactics().droneHull());
        HostileSpawner.Party party = new HostileSpawner.Party(carrier.faction, drones, carrier.mode, 0.0);
        int launched = HostileSpawner.join(s, party, carrier.position, carrier.squad).size();
        if (launched > 0) s.setStatus(carrier.name() + " LAUNCHES " + launched + " DRONES");
        return launched;
    }
}
