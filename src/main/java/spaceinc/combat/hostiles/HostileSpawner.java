package spaceinc.combat.hostiles;

import spaceinc.config.CombatRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.world.BodyClearance;
import spaceinc.world.StarSystem;
import spaceinc.world.StarSystemConfig;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Brings hostiles into the current system, out of sight of what they are coming for, and
 * clear of every body. Ships that come together form a squad.
 */
public final class HostileSpawner {
    /** Km from what they come for at which hostiles appear. */
    public static final float ARRIVAL_DISTANCE = 160f;
    /** Km between ships in a squad as they arrive. */
    public static final float SPREAD = 8f;
    /** Base radius of the Oort cloud's outer edge, before the system's distance scale. */
    static final float OORT_EDGE = 1225f;
    /** Deep space starts this far beyond the Oort cloud, as a share of its radius. */
    static final float DEEP_SPACE_SHARE = 1.08f;
    /** Inbound hostiles come no nearer than this, wherever the target is. */
    static final float LEAST_APPROACH = 4f * ARRIVAL_DISTANCE;
    /** Radians to either side of straight out from the star that deep-space arrivals come from. */
    static final double DEEP_SPACE_ARC = 0.8;
    public static final String SKIFF = "SKIFF";
    public static final String RAIDER = "RAIDER";

    private HostileSpawner() {}

    /**
     * Ships that come together.
     *
     * @param budget what the squad cost, for any reinforcements it calls; 0 if it calls none
     */
    public record Party(HostileRules.Faction faction, List<String> hulls, Hostile.Mode mode, double budget) {
        /** Ships of the first faction, as in the core's calm start. */
        static Party of(List<String> hulls, Hostile.Mode mode) {
            return new Party(HostileRules.get().firstFaction(), hulls, mode, 0.0);
        }
    }

    /** The tier of the current system. */
    public static int tier(GameState s) {
        return CombatRules.get().tierOf(s.galaxyMap.findById(s.currentSystemId));
    }

    /** Brings in ships of these hulls near a point. @return those that came */
    public static List<Hostile> arrive(GameState s, List<String> hulls, Hostile.Mode mode, Vector3f near) {
        return arriveAt(s, Party.of(hulls, mode), arrivalPoint(s, near));
    }

    /** Brings in ships of these hulls in a group around a point. @return those that came */
    public static List<Hostile> arriveAt(GameState s, List<String> hulls, Hostile.Mode mode, Vector3f centre) {
        return arriveAt(s, Party.of(hulls, mode), centre);
    }

    /** Brings in a party as a new squad around a point. @return those that came */
    public static List<Hostile> arriveAt(GameState s, Party party, Vector3f centre) {
        int squad = s.combat.hostiles.squads.open(party, tier(s));
        return join(s, party, centre, squad);
    }

    /** Brings in a party around a point as part of a squad already here. @return those that came */
    static List<Hostile> join(GameState s, Party party, Vector3f centre, int squad) {
        HostileRules rules = HostileRules.get();
        HostileRules.AiProfile profile = rules.profile(tier(s));
        List<Hostile> came = new ArrayList<>();
        for (int i = 0; i < party.hulls().size(); i++) {
            Vector3f at = new Vector3f(centre).add((i % 3 - 1) * SPREAD, 0f, (i / 3) * SPREAD);
            BodyClearance.pushOut(s.starSystem, at, 2f);
            Hostile h = s.combat.hostiles.spawn(rules.hull(party.hulls().get(i)), profile, party.mode(), at);
            if (h == null) continue;
            h.faction = party.faction();
            h.squad = squad;
            came.add(h);
        }
        return came;
    }

    /**
     * Where an inbound party appears: a jump gate in the system (named), or deep space beyond
     * the Oort cloud (via is null).
     */
    public record Approach(Vector3f from, String via) {
        /** "FROM THE VEGA GATE" or "FROM DEEP SPACE", for the player's status line. */
        public String text() {
            return via == null ? "FROM DEEP SPACE" : "FROM THE " + via + " GATE";
        }
    }

    /**
     * Brings a party in from far off, warping toward a target before it drops out to fight.
     *
     * @return those that came
     */
    public static List<Hostile> inbound(GameState s, Party party, Approach approach, Vector3f target) {
        List<Hostile> came = arriveAt(s, party, approach.from());
        for (Hostile h : came) {
            h.doing = Hostile.Doing.INBOUND;
            h.inboundTo = new Vector3f(target);
            h.prey = HostileBrain.choosePrey(s, h);
        }
        return came;
    }

    /** A jump gate in the system or a point in deep space, at random, to come in from toward a target. */
    public static Approach approach(GameState s, Vector3f target) {
        List<StarSystem.JumpGate> gates = s.starSystem.jumpGates;
        if (!gates.isEmpty() && s.combat.random.nextBoolean()) {
            StarSystem.JumpGate gate = gates.get(s.combat.random.nextInt(gates.size()));
            return new Approach(new Vector3f(gate.position), gate.targetSystemName);
        }
        double outward = Math.atan2(target.z, target.x);
        double angle = outward + (s.combat.random.nextDouble() * 2.0 - 1.0) * DEEP_SPACE_ARC;
        return new Approach(deepSpace(target, angle), null);
    }

    /** Deep space beyond the Oort cloud, in this direction from a target. */
    public static Vector3f deepSpace(Vector3f target, double angle) {
        float edge = OORT_EDGE * StarSystemConfig.distanceScale() * DEEP_SPACE_SHARE;
        float km = Math.max(edge - target.length(), LEAST_APPROACH);
        return new Vector3f((float) Math.cos(angle), 0f, (float) Math.sin(angle)).mul(km).add(target);
    }

    /** A point the arrival distance from where they are headed, in a random direction on the plane. */
    public static Vector3f arrivalPoint(GameState s, Vector3f near) {
        return pointAround(s, near, ARRIVAL_DISTANCE);
    }

    /** A point this far from another, in a random direction on the plane, clear of bodies. */
    public static Vector3f pointAround(GameState s, Vector3f near, double km) {
        double angle = s.combat.random.nextDouble() * Math.PI * 2.0;
        Vector3f at = new Vector3f(near).add((float) (Math.cos(angle) * km), 0f, (float) (Math.sin(angle) * km));
        BodyClearance.pushOut(s.starSystem, at, 2f);
        return at;
    }
}
