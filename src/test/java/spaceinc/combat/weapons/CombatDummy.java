package spaceinc.combat.weapons;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.Hitpoints;
import spaceinc.config.ItemCatalog;

import org.joml.Vector3f;

/** A target for tests that stays where it is put. */
public final class CombatDummy implements CombatTarget {
    static final Hitpoints.Capacity CAPACITY = new Hitpoints.Capacity(100.0, 200.0);

    public final Vector3f position;
    final Vector3f velocity = new Vector3f();
    final Hitpoints hitpoints = new Hitpoints();
    float signature = SHIP_SIGNATURE;

    public CombatDummy(float x, float y, float z) {
        position = new Vector3f(x, y, z);
    }

    public static WeaponSpec weapon(String id) {
        return ItemCatalog.get().weapons.get(id);
    }

    @Override public String name() { return "DUMMY"; }
    @Override public Vector3f position() { return position; }
    @Override public Vector3f velocity() { return velocity; }
    @Override public float signature() { return signature; }
    @Override public float radius() { return 1f; }
    @Override public Hitpoints hitpoints() { return hitpoints; }
    @Override public Hitpoints.Capacity capacity() { return CAPACITY; }
}
