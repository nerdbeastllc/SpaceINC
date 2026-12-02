package spaceinc.combat.weapons;

/**
 * What a weapon's damage is made of. Each type hits shields and hulls by its own
 * multipliers, listed under "combat.damage" in config/items.yaml.
 */
public enum DamageType {
    /** Lasers: best against shields. */
    ENERGY,
    /** Cannons and railguns: best against hulls. */
    KINETIC,
    /** Missiles and torpedoes: best against large targets. */
    EXPLOSIVE
}
