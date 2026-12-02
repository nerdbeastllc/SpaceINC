package spaceinc;

/**
 * One fitted weapon and the time until it can fire again.
 */
final class WeaponMount {
    final WeaponSpec weapon;
    private double cooldown;

    /** @param startDelay seconds before the first shot, so that mounts do not all fire at once */
    WeaponMount(WeaponSpec weapon, double startDelay) {
        this.weapon = weapon;
        this.cooldown = Math.max(0.0, startDelay);
    }

    void tick(double dt) {
        cooldown = Math.max(0.0, cooldown - dt);
    }

    boolean isReady() {
        return cooldown <= 0.0;
    }

    /** Takes the shot: the mount has to cool down before the next. */
    void fire() {
        cooldown += weapon.cooldown();
    }
}
