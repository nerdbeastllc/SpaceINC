package spaceinc.ship;

import spaceinc.combat.allies.DroneDamage;
import spaceinc.combat.allies.DroneDamageTest;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mending the hull at a station, at 5 credits a point once the company has made rank 2. */
class StationRepairTest {
    private static final float CARD_X = TestGames.WIDTH - 590f - 18f;
    /** A point on the repair button. */
    private static final float BUTTON_X = CARD_X + 40f;
    private static final float BUTTON_Y = 18f + 150f;

    private GameState game;
    private StarSystem.MarketStation station;

    @BeforeEach
    void atAStation() {
        game = TestGames.sol();
        game.winWidth = TestGames.WIDTH;
        game.winHeight = TestGames.HEIGHT;
        station = game.starSystem.marketStations.get(0);
        game.selectedTarget = game.starSystem.describe(station);
        game.ship.position.set(station.position);
        game.credits = 10_000;
        game.company.ranking.reach(game, 2);
    }

    @Test
    void aRepairMendsTheWholeHullWhenThePlayerCanPay() {
        game.ship.hitpoints.restore(0.0, 120.0);

        assertEquals(600, StationRepair.fullCost(game));
        assertEquals(120.0, StationRepair.repair(game), 1e-9);
        assertEquals(0.0, game.ship.hitpoints.hullDamage());
        assertEquals(9_400, game.credits);
    }

    @Test
    void withTooFewCreditsARepairMendsWhatTheyPayFor() {
        game.ship.hitpoints.restore(0.0, 120.0);
        game.credits = 203;

        assertEquals(40.0, StationRepair.repair(game), 1e-9);
        assertEquals(80.0, game.ship.hitpoints.hullDamage(), 1e-9);
        assertEquals(3, game.credits);
    }

    @Test
    void aPartPointIsChargedAsAWholeOne() {
        game.ship.hitpoints.restore(0.0, 0.5);

        assertEquals(3, StationRepair.fullCost(game));
        StationRepair.repair(game);
        assertEquals(9_997, game.credits);
    }

    @Test
    void theButtonSaysWhatARepairCosts() {
        assertEquals("HULL INTACT: NO REPAIR NEEDED", StationRepair.shipLabel(game));

        game.ship.hitpoints.restore(0.0, 120.0);
        assertEquals("REPAIR HULL (120 HP): 600 CR", StationRepair.shipLabel(game));
    }

    @Test
    void clickingTheButtonRepairsAndReportsIt() {
        game.ship.hitpoints.restore(0.0, 120.0);

        assertTrue(StationRepair.click(game, BUTTON_X, BUTTON_Y));

        assertEquals(0.0, game.ship.hitpoints.hullDamage());
        assertEquals("REPAIRED 120 HULL FOR 600 CR", game.statusMsg);
    }

    @Test
    void theShipMustBeCloseToTheStation() {
        game.ship.hitpoints.restore(0.0, 120.0);
        game.ship.position.set(station.position).add(500f, 0f, 0f);

        assertTrue(StationRepair.click(game, BUTTON_X, BUTTON_Y));

        assertEquals(120.0, game.ship.hitpoints.hullDamage());
        assertEquals(10_000, game.credits);
        assertTrue(game.statusMsg.startsWith("APPROACH"), game.statusMsg);
    }

    @Test
    void withNoCreditsNothingIsMended() {
        game.ship.hitpoints.restore(0.0, 120.0);
        game.credits = 0;

        StationRepair.click(game, BUTTON_X, BUTTON_Y);

        assertEquals("NOT ENOUGH CREDITS TO REPAIR", game.statusMsg);
        assertEquals(120.0, game.ship.hitpoints.hullDamage());
    }

    @Test
    void aClickBesideTheButtonIsNotTaken() {
        game.ship.hitpoints.restore(0.0, 120.0);

        assertFalse(StationRepair.click(game, BUTTON_X, BUTTON_Y + 60f));
        assertEquals(120.0, game.ship.hitpoints.hullDamage());
    }

    @Test
    void thereIsNoButtonWithoutAStationSelected() {
        game.selectedTarget = TargetInfo.forPlayerShip(game.ship);
        game.ship.hitpoints.restore(0.0, 120.0);

        assertFalse(StationRepair.click(game, BUTTON_X, BUTTON_Y));
    }

    @Test
    void dronesNearTheShipAreMendedWithIt() {
        Drone near = DroneDamageTest.deploy(game, "DRONE_MINING", new org.joml.Vector3f(game.ship.position).add(5f, 0f, 0f));
        Drone far = DroneDamageTest.deploy(game, "DRONE_MINING", new org.joml.Vector3f(game.ship.position).add(90f, 0f, 0f));
        near.hitpoints.restore(0.0, 100.0);
        far.hitpoints.restore(0.0, 100.0);
        game.ship.hitpoints.restore(0.0, 20.0);

        assertEquals("REPAIR 120 HP (SHIP + 1 DRONE): 600 CR", StationRepair.label(game));
        assertEquals(120.0, StationRepair.repair(game), 1e-9);

        assertEquals(0.0, near.hitpoints.hullDamage());
        assertEquals(100.0, far.hitpoints.hullDamage());
        assertEquals(10_000 - 600, game.credits);
    }

    @Test
    void aDroneInTowIsBackInActionOnceMended() {
        Drone towed = DroneDamageTest.deploy(game, "DRONE_MINING", new org.joml.Vector3f(game.ship.position));
        DroneDamage.knockOut(game, towed);
        towed.state = Drone.State.IN_TOW;

        assertTrue(StationRepair.click(game, BUTTON_X, BUTTON_Y));

        assertEquals(Drone.State.FOLLOW_SHIP, towed.state);
        assertTrue(game.statusMsg.startsWith("REPAIRED 200 HULL"), game.statusMsg);
    }
}
