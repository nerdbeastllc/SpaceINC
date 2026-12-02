package spaceinc.save;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.PersistenceFiles;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.world.BodyClearance;
import spaceinc.world.StarSystemConfig;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import spaceinc.proto.SaveGame;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SavedScaleTest {
    private GameState game;

    @BeforeEach
    void newGame() {
        TestSandbox.empty();
        game = TestGames.sol();
    }

    private static SaveManager.LoadedState savedAt(float scale) {
        SaveManager.LoadedState st = new SaveManager.LoadedState();
        st.distanceScale = scale;
        return st;
    }

    @Test
    void aSaveMadeAtTheCurrentScaleIsNotChanged() {
        SaveManager.LoadedState st = savedAt(StarSystemConfig.distanceScale());
        st.shipPos.set(10f, 0f, 20f);

        assertFalse(SavedScale.rescale(st));

        assertEquals(new Vector3f(10f, 0f, 20f), st.shipPos);
    }

    @Test
    void everyPositionIsMultipliedByTheChangeOfScale() {
        SaveManager.LoadedState st = savedAt(StarSystemConfig.distanceScale() / 2f);
        st.shipPos.set(10f, 1f, 20f);
        st.playerStructures.add(new PlayerStructure("S1", "SOL", StructureType.values()[0], new Vector3f(5f, 0f, 7f)));
        Drone drone = new Drone(1, DroneType.find("MINING"), "SOL", new Vector3f(1f, 2f, 3f));
        drone.lastTargetPos.set(4f, 0f, 4f);
        drone.depositStationPos.set(6f, 0f, 8f);
        st.deployedDrones.add(drone);

        assertTrue(SavedScale.rescale(st));

        assertEquals(new Vector3f(20f, 2f, 40f), st.shipPos);
        assertEquals(new Vector3f(10f, 0f, 14f), st.playerStructures.get(0).position);
        assertEquals(new Vector3f(2f, 4f, 6f), drone.position);
        assertEquals(new Vector3f(8f, 0f, 8f), drone.lastTargetPos);
        assertEquals(new Vector3f(12f, 0f, 16f), drone.depositStationPos);
    }

    @Test
    void aSaveFromBeforeTheSettingWasMadeAtTheUsualSize() throws IOException {
        PersistenceFiles.writeProto("OLD", SaveGame.newBuilder().setCurrentSystemId("SOL").build()
            .toBuilder().setCredits(5).build());

        assertEquals(StarSystemConfig.baseDistanceScale(), SaveManager.loadGame("OLD").distanceScale);
    }

    @Test
    void aSaveRecordsTheScaleItWasMadeAt() throws IOException {
        SaveManager.saveGame("MINE", game);

        assertEquals(StarSystemConfig.distanceScale(), SaveManager.loadGame("MINE").distanceScale);
    }

    @Test
    void aStructureInsideAStarAfterRescalingIsMovedOutOfIt() {
        PlayerStructure inStar = new PlayerStructure("S1", "SOL", StructureType.values()[0], new Vector3f(1f, 0f, 1f));
        game.playerStructures.add(inStar);

        SavedScale.clearOfBodies(game);

        assertTrue(BodyClearance.isClear(game.starSystem, inStar.position, inStar.type.radius));
    }

    @Test
    void aStructureInAnotherSystemIsMovedOutOfThatSystemsStar() {
        PlayerStructure away = new PlayerStructure("S1", "SIRIUS", StructureType.values()[0], new Vector3f(1f, 0f, 1f));
        game.playerStructures.add(away);

        SavedScale.clearOfBodies(game);

        GameState there = TestGames.in("SIRIUS");
        assertTrue(BodyClearance.isClear(there.starSystem, away.position, away.type.radius));
    }

    @Test
    void theShipAndDronesInsideBodiesAreMovedOutToo() {
        game.ship.position.set(0f, 0f, 0f);
        Drone drone = ScreenScenes.drone(game, "MINING");
        drone.position.set(0f, 0f, 0f);

        SavedScale.clearOfBodies(game);

        assertTrue(BodyClearance.isClear(game.starSystem, game.ship.position, 2f));
        assertTrue(BodyClearance.isClear(game.starSystem, drone.position, 1f));
    }
}
