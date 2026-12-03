package spaceinc.combat.hostiles;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.Hitpoints;
import spaceinc.combat.weapons.WeaponMount;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.config.HostileRules;
import spaceinc.config.ItemCatalog;
import spaceinc.items.MineralRegistry;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * A hostile ship: its hull and fit, how it fights, where it is and what it is doing.
 */
public final class Hostile implements CombatTarget {
    /** Why it came: to raid, only to look the player's drones over, or to roam and fight what comes near. */
    public enum Mode { RAID, SIGHTING, ROAM }

    /** What it is doing, as its card shows it. */
    public enum Doing {
        /** Warping in from a jump gate or deep space toward what it came for. */
        INBOUND("INBOUND"),
        PATROL("PATROLLING"), CHASE("CLOSING IN"), ATTACK("ATTACKING"), REGROUP("REGROUPING"), FLEE("FLEEING"),
        LEAVE("LEAVING");

        final String label;

        Doing(String label) {
            this.label = label;
        }
    }

    public final int id;
    public final HostileRules.HullSpec hull;
    public final HostileRules.AiProfile profile;
    public final Mode mode;
    public final Vector3f position;
    final Vector3f velocity = new Vector3f();
    public final Hitpoints hitpoints = new Hitpoints();
    final List<WeaponMount> mounts = new ArrayList<>();
    /** Ore snatched from the player's drones, returned when it is destroyed. */
    public final Map<MineralRegistry.OreType, Integer> loot = new TreeMap<>();
    /** Goods taken from the player's structures, returned when it is destroyed. */
    public final StolenGoods goods = new StolenGoods();
    /** Who flies it; the first faction until it is told otherwise. */
    public HostileRules.Faction faction = HostileRules.get().firstFaction();
    /** The squad it came with, which picks targets together; 0 for none. */
    public int squad;
    /** Set once a carrier has launched its drones. */
    public boolean launched;
    /** What a roaming hostile with nothing to fight circles; null for others. */
    public Vector3f home;
    public Doing doing = Doing.PATROL;
    public Prey prey;
    /** Where an inbound hostile is warping to when it has no prey to steer for; null once it has arrived. */
    public Vector3f inboundTo;
    /** Seconds until it next leaves a puff of its engine trail. */
    float trailIn;
    /** Seconds until it next decides what to do. */
    double thinkIn;
    /** Seconds it has been in the system, for sightings that leave after a while. */
    public double age;
    public float yaw;
    /** Set once it has flown off out of reach; it is then removed. */
    boolean departed;
    /** Shot at before this game was loaded; hits since then are counted by its hitpoints. */
    public boolean provokedBefore;
    /** Hits from the player's combat drones and Federation patrols, which do not count as the ship shooting at it. */
    public int alliedHits;

    /** What a new hostile is: its number, hull and how it fights. */
    public record Spec(int id, HostileRules.HullSpec hull, HostileRules.AiProfile profile, Mode mode) {}

    public Hostile(Spec spec, Vector3f at) {
        this.id = spec.id();
        this.hull = spec.hull();
        this.profile = spec.profile();
        this.mode = spec.mode();
        this.position = new Vector3f(at);
        for (String weaponId : hull.weapons()) {
            WeaponSpec weapon = ItemCatalog.get().weapons.get(weaponId);
            if (weapon != null) mounts.add(new WeaponMount(weapon, weapon.cooldown() * (1.0 + id % 3) / 3.0));
        }
    }

    @Override public String name() { return faction.shipName(hull) + " #" + id; }
    @Override public Vector3f position() { return position; }
    @Override public Vector3f velocity() { return velocity; }
    @Override public float signature() { return hull.build().signature(); }
    @Override public float radius() { return 0.5f + hull.build().signature() * 0.4f; }
    @Override public Hitpoints hitpoints() { return hitpoints; }
    @Override public Hitpoints.Capacity capacity() { return hull.build().capacity(); }
    @Override public boolean isHostile() { return true; }

    @Override
    public String category() {
        return hull.key() + " // " + doing.label;
    }

    @Override
    public String faction() {
        return faction.name();
    }

    /** True once the player's ship has shot at it; even a coward then turns on the ship. */
    public boolean isProvoked() {
        return provokedBefore || hitpoints.hits() > alliedHits;
    }

    /** True while it is raiding or roaming and has not turned to run. */
    public boolean isThreat() {
        return mode != Mode.SIGHTING && !isDestroyed() && doing != Doing.FLEE && doing != Doing.LEAVE;
    }

    double shieldFraction() {
        double max = capacity().shield();
        return max <= 0.0 ? 1.0 : hitpoints.shield(capacity()) / max;
    }

    /** The longest reach of its weapons, which a kiter holds at. */
    double longestReach() {
        return mounts.stream().mapToDouble(m -> m.weapon.range()).max().orElse(30.0);
    }

    public HostileRules.Role role() {
        return hull.role();
    }

    double hullFraction() {
        double max = capacity().hull();
        return max <= 0.0 ? 0.0 : hitpoints.hull(capacity()) / max;
    }

    /** The shortest reach of its weapons, which it closes to before it fires. */
    double reach() {
        return mounts.stream().mapToDouble(m -> m.weapon.range()).min().orElse(30.0);
    }
}
