package spaceinc.combat.weapons;

/**
 * One fitted weapon and the time until it can fire again.
 */
public final class WeaponMount {
    public final WeaponSpec weapon;
    private double cooldown;

    /** @param startDelay seconds before the first shot, so that mounts do not all fire at once */
    public WeaponMount(WeaponSpec weapon, double startDelay) {
        this.weapon = weapon;
        this.cooldown = Math.max(0.0, startDelay);
    }

    public void tick(double dt) {
        cooldown = Math.max(0.0, cooldown - dt);
    }

    public boolean isReady() {
        return cooldown <= 0.0;
    }

    /** Takes the shot: the mount has to cool down before the next. */
    public void fire() {
        cooldown += weapon.cooldown();
    }
}
