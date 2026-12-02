package spaceinc.combat.weapons;

import spaceinc.config.ItemCatalog;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.ship.Ship;
import spaceinc.ship.ShipFitting;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipWeaponsTest {
    private final ShipWeapons weapons = new ShipWeapons(new Random(7));
    private final ShipFitting fitting = new Ship().fitting;

    private static ModSpec mod(String id) {
        return ItemCatalog.get().mods.get(id);
    }

    @Test
    void aMountFiresThenWaitsItsCooldown() {
        WeaponMount mount = new WeaponMount(CombatDummy.weapon("MOD_RAILGUN"), 0.0);
        assertTrue(mount.isReady());

        mount.fire();
        assertFalse(mount.isReady());
        mount.tick(1.0 / 0.45);
        assertTrue(mount.isReady());
    }

    @Test
    void aFreshMountWaitsLessThanOneCooldown() {
        fitting.fit(ModSlotType.WEAPON, 0, mod("MOD_PULSE_LASER"));
        weapons.sync(fitting);

        WeaponMount mount = weapons.fitted().get(0);
        mount.tick(mount.weapon.cooldown());
        assertTrue(mount.isReady());
    }

    @Test
    void mountsFollowTheFitting() {
        fitting.fit(ModSlotType.WEAPON, 0, mod("MOD_PULSE_LASER"));
        fitting.fit(ModSlotType.WEAPON, 1, mod("MOD_RAILGUN"));
        weapons.sync(fitting);
        List<WeaponMount> first = weapons.fitted();

        weapons.sync(fitting);
        assertSame(first.get(0), weapons.fitted().get(0));

        fitting.fit(ModSlotType.WEAPON, 0, mod("MOD_AUTOCANNON"));
        weapons.sync(fitting);
        assertNotSame(first.get(0), weapons.fitted().get(0));
        assertEquals(2, weapons.fitted().size());
    }
}
