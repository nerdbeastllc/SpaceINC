package spaceinc.combat.weapons;

import spaceinc.config.ItemCatalog;
import spaceinc.config.YamlSection;
import spaceinc.items.ModSpec;

/**
 * What a weapon mod does in a fight, read from its entry under "mods" in config/items.yaml.
 *
 * @param mod             the mod this weapon is
 * @param type            what its damage is made of
 * @param shot            damage per shot, shots a second and reach
 * @param tracking        radians a second a target may cross the sights before shots miss
 * @param projectileSpeed km a second of its guided projectile; 0 for a weapon that hits at once
 * @param blastRadius     a projectile's blast; smaller targets take a share of the damage
 */
public record WeaponSpec(ModSpec mod, DamageType type, Shot shot, double tracking, double projectileSpeed,
                  double blastRadius) {

    /** @param damage per shot @param fireRate shots a second @param range km */
    record Shot(double damage, double fireRate, double range) {}

    /** Tracking for a weapon that says nothing about it: as good as the pulse laser. */
    static final double DEFAULT_TRACKING = 0.9;

    public static WeaponSpec read(ModSpec mod, DamageType type, YamlSection def) {
        Shot shot = new Shot(def.positiveNumber("damage"), def.positiveNumber("fireRate"),
            def.positiveNumber("range"));
        double speed = def.optionalNumber("projectileSpeed", 0.0);
        double blast = def.optionalNumber("blastRadius", 0.0);
        if (speed < 0.0) throw def.error("projectileSpeed", "must not be below 0");
        if (blast < 0.0) throw def.error("blastRadius", "must not be below 0");
        return new WeaponSpec(mod, type, shot, def.optionalNumber("tracking", DEFAULT_TRACKING), speed, blast);
    }

    /** True for a weapon that fires guided projectiles rather than hitting at once. */
    public boolean isGuided() {
        return projectileSpeed > 0.0;
    }

    public double damage() {
        return shot.damage();
    }

    public double range() {
        return shot.range();
    }

    /** Seconds between shots. */
    public double cooldown() {
        return 1.0 / shot.fireRate();
    }

    /** Damage a second, if every shot hits. */
    public double dps() {
        return shot.damage() * shot.fireRate();
    }

    /** The item id of the mod this weapon is. */
    String id() {
        return mod.item().id;
    }

    public String name() {
        return mod.item().name;
    }

    /** The weapon a fitted mod is, or null for a mod that is not a weapon. */
    public static WeaponSpec of(ModSpec mod) {
        return mod == null ? null : ItemCatalog.get().weapons.get(mod.item().id);
    }
}
