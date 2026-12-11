package spaceinc.combat.hostiles;

import spaceinc.drones.Drone;
import spaceinc.combat.allies.DroneDamageTest;
import spaceinc.game.Difficulty;
import spaceinc.game.GameState;
import spaceinc.combat.defence.StructureDamageTest;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** On BRUTAL every hostile hunts the ship; a bomber goes for structures even in tier 2. */
class BrutalAndBomberTest {
    private final GameState s = TestGames.sol();

    private Hostile ship(String hull, int tier, float km) {
        return FrontierTestShips.ship(s, hull, tier, FrontierTestShips.fromShip(s, km));
    }

    @Test
    void onBrutalASkiffGoesForTheShipBeforeANearerDrone() {
        s.settings.setDifficulty(Difficulty.BRUTAL);
        DroneDamageTest.deploy(s, "DRONE_MINING", FrontierTestShips.fromShip(s, 30f));
        Hostile skiff = ship("SKIFF", 1, 25f);

        HostileBrain.think(s, skiff);

        assertInstanceOf(ShipPrey.class, skiff.prey);
    }

    @Test
    void onStandardTheSameSkiffGoesForTheDrone() {
        Drone drone = DroneDamageTest.deploy(s, "DRONE_MINING", FrontierTestShips.fromShip(s, 30f));
        Hostile skiff = ship("SKIFF", 1, 25f);

        HostileBrain.think(s, skiff);

        assertTrue(skiff.prey instanceof DronePrey prey && prey.drone() == drone);
    }

    @Test
    void onBrutalAThinkingHostileWeighsTheShipAsIfShot() {
        Hostile raider = ship("RAIDER", 3, 60f);
        double standard = HostileTactics.score(s, raider, new ShipPrey(s.ship));

        s.settings.setDifficulty(Difficulty.BRUTAL);

        assertTrue(HostileTactics.score(s, raider, new ShipPrey(s.ship)) > standard);
    }

    @Test
    void aTierTwoBomberGoesForAStructureBeforeANearerDrone() {
        StructureDamageTest.built(s, StructureType.STORAGE_DEPOT, FrontierTestShips.fromShip(s, 200f));
        DroneDamageTest.deploy(s, "DRONE_MINING", FrontierTestShips.fromShip(s, 160f));
        Hostile bomber = ship("BOMBER", 2, 180f);

        HostileBrain.think(s, bomber);

        assertInstanceOf(StructurePrey.class, bomber.prey);
    }
}
