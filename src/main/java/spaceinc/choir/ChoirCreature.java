package spaceinc.choir;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.Hitpoints;
import spaceinc.config.ChoirRules;

import org.joml.Vector3f;

/**
 * A drifter or a leviathan: something living that weapons can lock onto and hurt, though it never
 * fights back and raiders leave it alone.
 */
public final class ChoirCreature implements CombatTarget {
    public enum Kind {
        DRIFTER("CHOIR DRIFTER"), LEVIATHAN("CHOIR LEVIATHAN");

        public final String label;

        Kind(String label) {
            this.label = label;
        }
    }

    public static final String FACTION = "CHOIR";

    public final Kind kind;
    private final String name;
    private final ChoirRules.Body body;
    final Vector3f position = new Vector3f();
    final Vector3f velocity = new Vector3f();
    final Hitpoints hitpoints = new Hitpoints();
    /** Hits taken as of the last look, to see new ones. */
    private int hitsSeen;
    /** Which way it faces, in radians round the y axis from +z; turned toward where it moves. */
    private float heading;

    public ChoirCreature(Kind kind, String name, ChoirRules.Body body) {
        this.kind = kind;
        this.name = name;
        this.body = body;
    }

    @Override public String name() { return name; }
    @Override public Vector3f position() { return position; }
    @Override public Vector3f velocity() { return velocity; }
    @Override public float signature() { return body.signature(); }
    @Override public float radius() { return body.radius(); }
    @Override public Hitpoints hitpoints() { return hitpoints; }
    @Override public Hitpoints.Capacity capacity() { return body.capacity(); }
    @Override public String category() { return kind.label + " // NOT HOSTILE"; }
    @Override public String faction() { return FACTION; }
    @Override public boolean isChoir() { return true; }

    /** True if it has been hit since the last look. */
    boolean takeNewHits() {
        boolean hit = hitpoints.hits() != hitsSeen;
        hitsSeen = hitpoints.hits();
        return hit;
    }

    public float heading() {
        return heading;
    }

    /** Share of its hull left, from 1 down to 0. */
    public double hullShare() {
        return hitpoints.hull(capacity()) / capacity().hull();
    }

    /** Moves it toward a point at no more than this speed. */
    void steer(Vector3f toward, double speed, float dt) {
        Vector3f step = new Vector3f(toward).sub(position);
        float most = (float) speed * dt;
        if (step.length() > most && most > 0f) step.normalize(most);
        velocity.set(step).div(Math.max(dt, 1e-6f));
        if (step.x * step.x + step.z * step.z > 1e-8f) heading = (float) Math.atan2(step.x, step.z);
        position.add(step);
    }
}
