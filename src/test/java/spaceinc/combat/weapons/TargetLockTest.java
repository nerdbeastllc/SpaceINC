package spaceinc.combat.weapons;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TargetLockTest {
    private final TargetLock lock = new TargetLock();
    private final CombatDummy target = new CombatDummy(10f, 0f, 0f);

    @Test
    void lockingOnTakesTheConfiguredTime() {
        lock.lock(target);
        lock.update(0.5);

        assertEquals(0.5, lock.fraction(), 1e-9);
        assertFalse(lock.isLocked());

        lock.update(0.5);
        assertTrue(lock.isLocked());
        assertTrue(lock.isOn(target));
    }

    @Test
    void theFrameTheLockIsMadeIsReported() {
        lock.lock(target);

        assertFalse(lock.update(0.6));
        assertTrue(lock.update(0.6));
        assertFalse(lock.update(0.6));
    }

    @Test
    void lockingTheSameTargetAgainKeepsTheProgress() {
        lock.lock(target);
        lock.update(1.0);
        lock.lock(target);

        assertTrue(lock.isLocked());
    }

    @Test
    void aNewTargetStartsAgain() {
        lock.lock(target);
        lock.update(1.0);
        lock.lock(new CombatDummy(0f, 0f, 5f));

        assertEquals(0.0, lock.fraction());
    }

    @Test
    void aDestroyedTargetIsLetGo() {
        lock.lock(target);
        target.hitpoints.restore(CombatDummy.CAPACITY.shield(), CombatDummy.CAPACITY.hull());
        lock.update(0.1);

        assertNull(lock.target());
        assertFalse(lock.isOn(target));
    }
}
