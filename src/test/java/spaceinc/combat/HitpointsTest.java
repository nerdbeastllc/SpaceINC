package spaceinc.combat;

import spaceinc.config.CombatRules;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HitpointsTest {
    private static final Hitpoints.Capacity SHIP = new Hitpoints.Capacity(250.0, 500.0);
    private static final CombatRules.Multipliers ENERGY = new CombatRules.Multipliers(1.25, 0.8);
    private static final CombatRules.Multipliers KINETIC = new CombatRules.Multipliers(0.8, 1.25);

    private Hitpoints hp;

    @BeforeEach
    void undamaged() {
        hp = new Hitpoints();
    }

    @Test
    void anUndamagedShipHasAllItsShieldAndHull() {
        assertEquals(250.0, hp.shield(SHIP));
        assertEquals(500.0, hp.hull(SHIP));
        assertFalse(hp.isDestroyed(SHIP));
    }

    @Test
    void theShieldTakesAHitBeforeTheHull() {
        double onHull = hp.takeHit(100.0, CombatRules.Multipliers.EVEN, SHIP);

        assertEquals(0.0, onHull);
        assertEquals(150.0, hp.shield(SHIP), 1e-9);
        assertEquals(500.0, hp.hull(SHIP), 1e-9);
    }

    @Test
    void whatTheShieldCannotHoldReachesTheHullAtTheHullsMultiplier() {
        // 300 energy is 375 against the shield: 250 absorbed, 125 left, which is 100 of the
        // raw hit and so 80 against the hull.
        double onHull = hp.takeHit(300.0, ENERGY, SHIP);

        assertEquals(0.0, hp.shield(SHIP), 1e-9);
        assertEquals(80.0, onHull, 1e-9);
        assertEquals(420.0, hp.hull(SHIP), 1e-9);
    }

    @Test
    void withNoShieldTheWholeHitLandsOnTheHull() {
        Hitpoints.Capacity unshielded = new Hitpoints.Capacity(0.0, 500.0);

        hp.takeHit(100.0, KINETIC, unshielded);

        assertEquals(375.0, hp.hull(unshielded), 1e-9);
    }

    @Test
    void theHullCannotGoBelowZero() {
        hp.takeHit(10_000.0, CombatRules.Multipliers.EVEN, SHIP);

        assertEquals(0.0, hp.hull(SHIP));
        assertEquals(500.0, hp.hullDamage(), 1e-9);
        assertTrue(hp.isDestroyed(SHIP));
    }

    @Test
    void aHitOfNothingChangesNothing() {
        assertEquals(0.0, hp.takeHit(0.0, ENERGY, SHIP));
        assertEquals(0.0, hp.shieldDamage());
    }

    @Test
    void theShieldWaitsForTheDelayBeforeRecharging() {
        hp.takeHit(100.0, CombatRules.Multipliers.EVEN, SHIP);

        hp.regenerate(3.0, 10.0, 4.0);
        assertEquals(100.0, hp.shieldDamage(), 1e-9);

        hp.regenerate(1.0, 10.0, 4.0);
        assertEquals(90.0, hp.shieldDamage(), 1e-9);
    }

    @Test
    void theShieldRechargesNoFurtherThanFull() {
        hp.takeHit(20.0, CombatRules.Multipliers.EVEN, SHIP);
        hp.regenerate(10.0, 100.0, 4.0);
        hp.regenerate(10.0, 100.0, 4.0);

        assertEquals(0.0, hp.shieldDamage());
    }

    @Test
    void theHullDoesNotRechargeOnItsOwn() {
        hp.takeHit(400.0, CombatRules.Multipliers.EVEN, SHIP);
        hp.regenerate(60.0, 50.0, 4.0);

        assertEquals(150.0, hp.hullDamage(), 1e-9);
    }

    @Test
    void repairMendsNoMoreThanTheDamage() {
        hp.restore(0.0, 120.0);

        assertEquals(50.0, hp.repairHull(50.0), 1e-9);
        assertEquals(70.0, hp.repairHull(500.0), 1e-9);
        assertEquals(0.0, hp.hullDamage());
        assertEquals(0.0, hp.repairHull(10.0));
    }

    @Test
    void aNegativeRepairMendsNothing() {
        hp.restore(0.0, 120.0);

        assertEquals(0.0, hp.repairHull(-5.0));
        assertEquals(120.0, hp.hullDamage());
    }

    @Test
    void restoringALoadedGameRejectsNegativeDamageAndRechargesAtOnce() {
        hp.restore(-3.0, 40.0);
        assertEquals(0.0, hp.shieldDamage());
        assertEquals(40.0, hp.hullDamage());

        hp.restore(30.0, 0.0);
        hp.regenerate(1.0, 10.0, 4.0);
        assertEquals(20.0, hp.shieldDamage(), 1e-9);
    }

    @Test
    void removingAShieldOrPlatingKeepsTheDamageWithinWhatIsLeft() {
        hp.restore(200.0, 450.0);

        hp.clampTo(new Hitpoints.Capacity(0.0, 300.0));

        assertEquals(0.0, hp.shieldDamage());
        assertEquals(300.0, hp.hullDamage());
    }
}
