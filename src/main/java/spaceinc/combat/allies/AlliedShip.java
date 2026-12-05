package spaceinc.combat.allies;

import spaceinc.combat.Hitpoints;
import spaceinc.combat.Mover;
import spaceinc.combat.weapons.WeaponMount;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.config.AllyRules;

import org.joml.Vector3f;

/**
 * A ship on the company's side: a Federation patrol cutter, a hired escort, a Holdout militia boat
 * or a convoy freighter. Hostiles hunt it as they hunt the company's drones, so it can be lost.
 */
public final class AlliedShip implements Mover {
    /** Why it is here, as its card shows it. */
    public enum Role {
        PATROL("FEDERATION PATROL"), ESCORT("HIRED ESCORT"), MILITIA("HOLDOUT MILITIA"), FREIGHTER("CONVOY FREIGHTER"),
        CAMPAIGN("CAMPAIGN WING"), VOID_WING("VOID WING"), VOID_PATROL("VOID PATROL");

        public final String label;

        Role(String label) {
            this.label = label;
        }
    }

    /** Km from the ship past which a leaving ally is gone. */
    static final float GONE_DISTANCE = 220f;
    /** An ally circles its target at this share of its gun's range. */
    static final float HOLD_SHARE = 0.7f;
    static final float RADIUS = 1.4f;
    static final float FREIGHTER_SIGNATURE = 5f;

    public final AllyRules.Hull hull;
    public final Role role;
    public final Vector3f position;
    final Vector3f velocity = new Vector3f();
    public final Hitpoints hitpoints = new Hitpoints();
    final WeaponMount gun;
    public float yaw;
    float circle;
    boolean leaving;
    /** Set once a hostile has hit it. */
    public boolean attacked;
    /** What it is doing, as its card shows it. */
    public String doing = "ON STATION";
    /** The story faction it flies for: its hull's for a warship, its convoy's owner (or null) for a freighter. */
    public String owner;

    public AlliedShip(AllyRules.Hull hull, Role role, Vector3f at, float circle) {
        this.hull = hull;
        this.role = role;
        this.position = new Vector3f(at);
        WeaponSpec weapon = hull.weapon();
        this.gun = weapon == null ? null : new WeaponMount(weapon, weapon.cooldown() * circle / 6.0);
        this.circle = circle;
        this.owner = role == Role.FREIGHTER ? null : hull.key();
    }

    @Override public String name() { return hull.name(); }
    @Override public Vector3f position() { return position; }
    @Override public Vector3f velocity() { return velocity; }
    @Override public float signature() { return role == Role.FREIGHTER ? FREIGHTER_SIGNATURE : SHIP_SIGNATURE; }
    @Override public float radius() { return RADIUS; }

    public boolean isDestroyed() {
        return hitpoints.isDestroyed(hull.capacity());
    }

    public boolean isLeaving() {
        return leaving;
    }

    /** The share of its hull left, from 0 to 1. */
    public double healthFraction() {
        return hitpoints.hull(hull.capacity()) / hull.capacity().hull();
    }

    /** Flies a frame toward a goal at its hull's speed. */
    void flyToward(Vector3f goal, float dt) {
        Vector3f delta = new Vector3f(goal).sub(position);
        float distance = delta.length();
        if (distance < 0.05f) {
            velocity.zero();
            return;
        }
        float step = Math.min(distance, hull.speed() * dt);
        velocity.set(delta).mul(hull.speed() / distance);
        position.add(delta.mul(step / distance));
        yaw = (float) Math.atan2(velocity.x, velocity.z);
    }
}
