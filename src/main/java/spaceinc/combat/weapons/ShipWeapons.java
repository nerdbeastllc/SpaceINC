package spaceinc.combat.weapons;

import spaceinc.items.ModSlotType;
import spaceinc.ship.ShipFitting;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The mounts for the weapons fitted to the ship, kept in step with its fitting: a weapon
 * fitted or swapped gets a fresh mount, which waits a moment before its first shot.
 */
public final class ShipWeapons {
    private final List<WeaponMount> mounts = new ArrayList<>();
    private final Random random;

    public ShipWeapons(Random random) {
        this.random = random;
    }

    /** Matches the mounts to the fitting's weapon slots. */
    public void sync(ShipFitting fitting) {
        int slots = fitting.slotCount(ModSlotType.WEAPON);
        while (mounts.size() > slots) mounts.removeLast();
        for (int i = 0; i < slots; i++) {
            WeaponSpec fitted = WeaponSpec.of(fitting.get(ModSlotType.WEAPON, i));
            if (i >= mounts.size()) mounts.add(mountFor(fitted));
            else if (!fits(mounts.get(i), fitted)) mounts.set(i, mountFor(fitted));
        }
    }

    private static boolean fits(WeaponMount mount, WeaponSpec fitted) {
        return mount == null ? fitted == null : mount.weapon == fitted;
    }

    private WeaponMount mountFor(WeaponSpec weapon) {
        return weapon == null ? null : new WeaponMount(weapon, random.nextDouble() * weapon.cooldown());
    }

    /** The fitted mounts, in slot order. */
    public List<WeaponMount> fitted() {
        return mounts.stream().filter(m -> m != null).toList();
    }

    public void tick(double dt) {
        for (WeaponMount m : fitted()) m.tick(dt);
    }
}
