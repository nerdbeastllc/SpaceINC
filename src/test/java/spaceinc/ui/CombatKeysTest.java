package spaceinc.ui;

import spaceinc.combat.TrainingHulk;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.ModSlotType;
import spaceinc.ship.Autopilot;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_G;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_K;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_O;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_T;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Z;

class CombatKeysTest {
    private final GameState s = TestGames.sol();

    private void fit(int slot, String id) {
        s.ship.fitting.fit(ModSlotType.WEAPON, slot, ItemCatalog.get().mods.get(id));
        s.combat.weapons.sync(s.ship.fitting);
    }

    private void lockTheHulk() {
        s.combat.hulk.update(s, 0.05f);
        assertTrue(CombatKeys.press(s, GLFW_KEY_T));
    }

    @Test
    void tLocksOntoTheHulkAndSelectsIt() {
        lockTheHulk();

        assertSame(s.combat.hulk, s.combat.lock.target());
        assertSame(s.combat.hulk, s.selectedTarget.combatTarget);
        assertEquals("LOCKING ON: " + TrainingHulk.NAME, s.statusMsg);
    }

    @Test
    void tWithNothingAboutSaysSo() {
        GameState empty = TestGames.in("VEGA");

        CombatKeys.press(empty, GLFW_KEY_T);

        assertEquals("NO TARGETS IN THIS SYSTEM", empty.statusMsg);
    }

    @Test
    void gHoldsAndFreesTheWeapons() {
        CombatKeys.press(s, GLFW_KEY_G);
        assertFalse(s.combat.weaponsFree);
        assertEquals("WEAPONS HOLD", s.statusMsg);

        CombatKeys.press(s, GLFW_KEY_G);
        assertTrue(s.combat.weaponsFree);
    }

    @Test
    void orbitingNeedsALock() {
        CombatKeys.press(s, GLFW_KEY_O);

        assertFalse(s.ship.autopilot.isActive());
        assertEquals("LOCK A TARGET FIRST [T]", s.statusMsg);
    }

    @Test
    void oOrbitsAndKKeepsAtRange() {
        lockTheHulk();
        CombatKeys.press(s, GLFW_KEY_O);
        assertTrue(s.ship.autopilot.isActive());
        assertTrue(s.statusMsg.startsWith("ORBITING"));

        CombatKeys.press(s, GLFW_KEY_K);
        assertTrue(s.statusMsg.startsWith("KEEPING AT RANGE OF"));
    }

    @Test
    void theRangeHeldComesFromTheWeapons() {
        assertEquals(CombatKeys.UNARMED_RANGE, CombatKeys.rangeFor(s.combat.weapons, Autopilot.RangeMode.ORBIT));

        fit(0, "MOD_PULSE_LASER");
        fit(1, "MOD_RAILGUN");

        assertEquals(42f * CombatKeys.RANGE_SHARE, CombatKeys.rangeFor(s.combat.weapons, Autopilot.RangeMode.ORBIT), 1e-4f);
        assertEquals(85f * CombatKeys.RANGE_SHARE,
            CombatKeys.rangeFor(s.combat.weapons, Autopilot.RangeMode.KEEP_AT_RANGE), 1e-4f);
    }

    @Test
    void selectingSomethingToShootLocksOntoIt() {
        CombatKeys.select(s, TargetInfo.forCombatTarget(s.combat.hulk));

        assertSame(s.combat.hulk, s.combat.lock.target());
    }

    @Test
    void selectingAnythingElseOnlySelectsIt() {
        CombatKeys.select(s, TargetInfo.forPlayerShip(s.ship));

        assertTrue(s.selectedTarget.isPlayerShip);
        assertEquals(null, s.combat.lock.target());
        assertEquals("TARGET LOCKED: PLAYER CORVETTE", s.statusMsg);
    }

    @Test
    void otherKeysAreLeftAlone() {
        assertFalse(CombatKeys.press(s, GLFW_KEY_Z));
    }
}
