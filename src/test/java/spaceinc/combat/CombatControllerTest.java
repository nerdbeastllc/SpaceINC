package spaceinc.combat;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.CombatKeys;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatControllerTest {
    private final GameState s = TestGames.sol();
    private final TrainingHulk hulk = s.combat.hulk;

    private void parkBesideTheHulk(float gap) {
        CombatController.update(s, 0.05f);
        s.ship.position.set(hulk.position()).add(gap, 0f, 0f);
    }

    private static ModSpec mod(String id) {
        return ItemCatalog.get().mods.get(id);
    }

    @Test
    void destroyingTheHulkLeavesAWreckOfSalvage() {
        parkBesideTheHulk(10f);
        CombatKeys.lockOn(s, hulk);
        hulk.hitpoints().restore(TrainingHulk.CAPACITY.shield(), TrainingHulk.CAPACITY.hull());

        CombatController.update(s, 0.05f);

        assertEquals(1, s.combat.wrecks.inSystem("SOL").size());
        Wreck wreck = s.combat.wrecks.all().get(0);
        assertEquals(CombatController.HULK_SALVAGE, wreck.salvage());
        assertEquals(wreck.name, s.selectedTarget.name);
        assertNull(s.selectedTarget.combatTarget);
        assertTrue(s.statusMsg.contains("DESTROYED"));
        assertNull(s.combat.lock.target());
    }

    @Test
    void aLockedShipWithWeaponsFreeOpensFire() {
        s.ship.fitting.fit(ModSlotType.WEAPON, 0, mod("MOD_PULSE_LASER"));
        parkBesideTheHulk(10f);
        CombatKeys.lockOn(s, hulk);

        boolean fired = false;
        for (int i = 0; i < 60; i++) {
            CombatController.update(s, 0.05f);
            fired |= !s.combat.fx.streaks().isEmpty();
        }

        assertTrue(fired);
    }

    @Test
    void theStatusSaysWhenTheShipsOwnGunsOpenFire() {
        s.ship.fitting.fit(ModSlotType.WEAPON, 0, mod("MOD_PULSE_LASER"));
        parkBesideTheHulk(10f);
        CombatKeys.lockOn(s, hulk);

        for (int i = 0; i < 30; i++) CombatController.update(s, 0.05f);

        assertEquals("LOCKED: " + TrainingHulk.NAME + " - YOUR WEAPONS ARE FIRING  [G] TO HOLD", s.statusMsg);
    }

    @Test
    void theLockMessageSaysWhenTheWeaponsHold() {
        s.ship.fitting.fit(ModSlotType.WEAPON, 0, mod("MOD_PULSE_LASER"));
        s.combat.weapons.sync(s.ship.fitting);
        s.combat.weaponsFree = false;
        s.combat.lock.lock(hulk);

        assertEquals("LOCKED: " + TrainingHulk.NAME + " - WEAPONS ON HOLD  [G] TO FIRE",
            CombatController.lockedMessage(s.combat));
    }

    @Test
    void anUnarmedShipIsToldItHasNoWeapons() {
        s.combat.lock.lock(hulk);

        assertEquals("LOCKED: " + TrainingHulk.NAME + " - NO WEAPONS FITTED", CombatController.lockedMessage(s.combat));
    }

    @Test
    void weaponsOnHoldDoNotFire() {
        s.ship.fitting.fit(ModSlotType.WEAPON, 0, mod("MOD_PULSE_LASER"));
        parkBesideTheHulk(10f);
        CombatKeys.lockOn(s, hulk);
        s.combat.weaponsFree = false;

        for (int i = 0; i < 60; i++) CombatController.update(s, 0.05f);

        assertEquals(0.0, hulk.hitpoints().shieldDamage());
        assertEquals(0.0, hulk.hitpoints().hullDamage());
    }

    @Test
    void leavingTheSystemLetsGoOfTheTarget() {
        parkBesideTheHulk(10f);
        CombatKeys.lockOn(s, hulk);

        s.jumpToSystem(s.galaxyMap.findById("CENTAURI"));

        assertNull(s.combat.lock.target());
        assertTrue(s.combat.projectiles.flying().isEmpty());
    }
}
