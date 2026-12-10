package spaceinc.drones;

import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.ShipInventory;
import spaceinc.render.AsteroidField;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** DEPLOY sends mining drones straight to work, so the player need not assign them. */
class DeployOrdersTest {
    private GameState game;
    private ShipInventory cargo;

    @BeforeEach
    void newGame() {
        game = AutomationKit.game();
        cargo = AutomationKit.roomy(game.ship.inventory);
        game.asteroidField = new AsteroidField(40, 40);
    }

    private void deploy(String itemId, int count) {
        TestGames.give(cargo, itemId, count);
        DroneController.deployStack(game, cargo, cargo.items.get(cargo.items.size() - 1));
    }

    private TargetInfo moon() {
        return AutomationKit.rock("ROCK #9", new Vector3f(5f, 0f, 5f), List.of(AutomationKit.deposit("HEMATITE", 60)));
    }

    @Test
    void minersGoToTheSelectedTargetWhenItHasOre() {
        TargetInfo moon = moon();
        game.selectedTarget = moon;

        deploy("DRONE_MINING", 2);

        assertTrue(game.deployedDrones.stream().allMatch(d -> moon.name.equals(d.targetName)));
        assertTrue(game.statusMsg.endsWith(", SENT TO MINE " + moon.name), game.statusMsg);
    }

    @Test
    void withNothingSelectedMinersGoToTheNearestAsteroid() {
        float t = game.starSystem.orbitTime();
        Vector3f nearRock = game.asteroidField.getTargetInfo(17, () -> t).getPosition();
        game.ship.position.set(nearRock).add(0.1f, 0f, 0f);
        game.selectedTarget = null;

        deploy("DRONE_MINING", 1);

        assertEquals(game.asteroidField.getTargetInfo(17, () -> t).name, game.deployedDrones.get(0).targetName);
    }

    @Test
    void theNearestAsteroidIsTheClosestOfAll() {
        float t = game.starSystem.orbitTime();
        Vector3f from = new Vector3f(123f, 4f, -321f);
        int nearest = game.asteroidField.nearest(from, t);

        for (int i = 0; i < game.asteroidField.getInstanceCount(); i++) {
            float other = game.asteroidField.getTargetInfo(i, () -> t).getPosition().distance(from);
            float best = game.asteroidField.getTargetInfo(nearest, () -> t).getPosition().distance(from);
            assertTrue(best <= other, "rock " + i);
        }
    }

    @Test
    void aSelectedTargetWithoutOreIsPassedOverForTheNearestAsteroid() {
        game.selectedTarget = TargetInfo.forPlayerShip(game.ship);

        deploy("DRONE_MINING", 1);

        assertTrue(game.deployedDrones.get(0).targetName.contains("#"), game.deployedDrones.get(0).targetName);
    }

    @Test
    void otherDronesAreNotSentToMine() {
        game.selectedTarget = moon();

        deploy("DRONE_BUILDER", 1);

        assertNull(game.deployedDrones.get(0).targetName);
        assertEquals("DEPLOYED 1X BUILDER DRONE", game.statusMsg);
    }

    @Test
    void withNoAsteroidsAndNothingSelectedMinersWait() {
        game.asteroidField = null;
        game.selectedTarget = null;

        deploy("DRONE_MINING", 1);

        assertNull(game.deployedDrones.get(0).targetName);
    }
}
