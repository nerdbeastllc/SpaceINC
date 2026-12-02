package spaceinc.ui.hud;

import spaceinc.combat.weapons.CombatDummy;
import spaceinc.combat.weapons.DamageModel;
import spaceinc.combat.weapons.TargetLock;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatTargetPanelTest {
    private final DamageModel.Shooter still = new DamageModel.Shooter(new Vector3f(), new Vector3f());
    private final CombatDummy target = new CombatDummy(20f, 0f, 0f);

    @Test
    void theTitleShowsTheLockBuilding() {
        TargetLock lock = new TargetLock();
        lock.lock(target);
        lock.update(0.4);
        assertEquals("LOCKING 40%: DUMMY", CombatTargetPanel.title(lock));

        lock.update(1.0);
        assertEquals("LOCKED: DUMMY", CombatTargetPanel.title(lock));
    }

    @Test
    void aWeaponInRangeShowsItsChance() {
        String line = CombatTargetPanel.weaponLine(CombatDummy.weapon("MOD_PULSE_LASER"), still, target);

        assertTrue(line.endsWith(" 90% TO HIT"), line);
    }

    @Test
    void aWeaponOutOfRangeSaysSo() {
        target.position.set(50f, 0f, 0f);

        String line = CombatTargetPanel.weaponLine(CombatDummy.weapon("MOD_PULSE_LASER"), still, target);

        assertTrue(line.endsWith("OUT OF RANGE (42 KM)"), line);
    }

    @Test
    void barsAreSharesOfWhatIsFitted() {
        assertEquals(0.25, CombatTargetPanel.share(25.0, 100.0));
        assertEquals(0.0, CombatTargetPanel.share(5.0, 0.0));
        assertEquals(1.0, CombatTargetPanel.share(150.0, 100.0));
    }

    @Test
    void thePanelSitsAboveTheShipsGauges() {
        GameState s = TestGames.sol();

        assertEquals(HullGauges.top(s) - 8f - CombatTargetPanel.height(0), CombatTargetPanel.top(s), 1e-4f);
        assertTrue(CombatTargetPanel.height(3) > CombatTargetPanel.height(1));
    }

    @Test
    void theDistanceLineSaysWhetherTheWeaponsMayFire() {
        GameState s = TestGames.sol();
        s.combat.weaponsFree = false;
        target.position.set(s.ship.position).add(12f, 0f, 0f);

        assertTrue(CombatTargetPanel.distanceLine(s, target).startsWith("12.0 KM   WEAPONS HOLD"));
    }
}
