package spaceinc;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * A hostile ship: its hull and fit, how it fights, where it is and what it is doing.
 */
final class Hostile implements CombatTarget {
    /** Why it came: to raid, only to look the player's drones over, or to roam and fight what comes near. */
    enum Mode { RAID, SIGHTING, ROAM }

    /** What it is doing, as its card shows it. */
    enum Doing {
        PATROL("PATROLLING"), CHASE("CLOSING IN"), ATTACK("ATTACKING"), REGROUP("REGROUPING"), FLEE("FLEEING"),
        LEAVE("LEAVING");

        final String label;

        Doing(String label) {
            this.label = label;
        }
    }

    final int id;
    final HostileRules.HullSpec hull;
    final HostileRules.AiProfile profile;
    final Mode mode;
    final Vector3f position;
    final Vector3f velocity = new Vector3f();
    final Hitpoints hitpoints = new Hitpoints();
    final List<WeaponMount> mounts = new ArrayList<>();
    /** Ore snatched from the player's drones, returned when it is destroyed. */
    final Map<MineralRegistry.OreType, Integer> loot = new TreeMap<>();
    /** Goods taken from the player's structures, returned when it is destroyed. */
    final StolenGoods goods = new StolenGoods();
    /** Who flies it; the first faction until it is told otherwise. */
    HostileRules.Faction faction = HostileRules.get().firstFaction();
    /** The squad it came with, which picks targets together; 0 for none. */
    int squad;
    /** Set once a carrier has launched its drones. */
    boolean launched;
    /** What a roaming hostile with nothing to fight circles; null for others. */
    Vector3f home;
    Doing doing = Doing.PATROL;
    Prey prey;
    /** Seconds until it next decides what to do. */
    double thinkIn;
    /** Seconds it has been in the system, for sightings that leave after a while. */
    double age;
    float yaw;
    /** Set once it has flown off out of reach; it is then removed. */
    boolean departed;
    /** Shot at before this game was loaded; hits since then are counted by its hitpoints. */
    boolean provokedBefore;
    /** Hits from the player's combat drones and Federation patrols, which do not count as the ship shooting at it. */
    int alliedHits;

    /** What a new hostile is: its number, hull and how it fights. */
    record Spec(int id, HostileRules.HullSpec hull, HostileRules.AiProfile profile, Mode mode) {}

    Hostile(Spec spec, Vector3f at) {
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
    boolean isProvoked() {
        return provokedBefore || hitpoints.hits() > alliedHits;
    }

    /** True while it is raiding or roaming and has not turned to run. */
    boolean isThreat() {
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

    HostileRules.Role role() {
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
