package spaceinc.combat;

import spaceinc.config.CombatRules;
import spaceinc.game.GameState;
import spaceinc.ship.Ship;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttackAlertTest {
    private final AttackAlert alert = new AttackAlert();
    private final Ship ship = new Ship();

    private void shootTheShip() {
        ship.hitpoints.takeHit(10.0, CombatRules.Multipliers.EVEN, ship.capacity());
    }

    @Test
    void hitsAreCounted() {
        shootTheShip();
        shootTheShip();
        ship.hitpoints.takeHit(0.0, CombatRules.Multipliers.EVEN, ship.capacity());

        assertEquals(2, ship.hitpoints.hits());
    }

    @Test
    void aQuietShipRaisesNoWarning() {
        assertFalse(alert.watchShip(ship));
        assertFalse(alert.isActive());
    }

    @Test
    void aHitOnTheShipRaisesTheWarning() {
        shootTheShip();

        assertTrue(alert.watchShip(ship));
        assertTrue(alert.isActive());
        assertEquals("WARNING: YOUR SHIP UNDER ATTACK", alert.message());
    }

    @Test
    void furtherHitsKeepTheWarningUpWithoutStartingItAgain() {
        shootTheShip();
        alert.watchShip(ship);
        alert.update(AttackAlert.HOLD_SECONDS - 1.0);
        shootTheShip();

        assertFalse(alert.watchShip(ship));
        alert.update(AttackAlert.HOLD_SECONDS - 1.0);
        assertTrue(alert.isActive());
    }

    @Test
    void theWarningClearsAfterTheFightGoesQuiet() {
        shootTheShip();
        alert.watchShip(ship);

        alert.update(AttackAlert.HOLD_SECONDS);

        assertFalse(alert.isActive());
        assertFalse(alert.watchShip(ship));
    }

    @Test
    void repairingOrRestoringDamageIsNotAnAttack() {
        ship.hitpoints.restore(50.0, 50.0);

        assertFalse(alert.watchShip(ship));
    }

    @Test
    void aDroneUnderFireIsNamed() {
        assertTrue(alert.report("MINING DRONE #2"));
        assertTrue(alert.report(AttackAlert.PLAYER_SHIP));
        assertFalse(alert.report(AttackAlert.PLAYER_SHIP));
        assertEquals("WARNING: YOUR SHIP UNDER ATTACK", alert.message());
    }

    @Test
    void theWarningFlashes() {
        alert.report(AttackAlert.PLAYER_SHIP);

        assertTrue(alert.isLit(0.0));
        assertFalse(alert.isLit(0.25));
        assertTrue(alert.isLit(0.34));
    }

    @Test
    void theControllerPutsTheWarningInTheStatusBanner() {
        GameState s = TestGames.sol();
        s.ship.hitpoints.takeHit(10.0, CombatRules.Multipliers.EVEN, s.ship.capacity());

        CombatController.update(s, 0.05f);

        assertTrue(s.combat.alert.isActive());
        assertEquals("WARNING: YOUR SHIP UNDER ATTACK", s.statusMsg);
    }

    @Test
    void jumpingAwayClearsTheWarning() {
        GameState s = TestGames.sol();
        s.combat.alert.report(AttackAlert.PLAYER_SHIP);

        s.jumpToSystem(s.galaxyMap.findById("CENTAURI"));

        assertFalse(s.combat.alert.isActive());
    }
}
