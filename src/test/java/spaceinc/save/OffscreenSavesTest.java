package spaceinc.save;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.drones.OffscreenRound;
import spaceinc.game.GameLoader;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.proto.DeployedDroneState;
import spaceinc.proto.OreShare;
import spaceinc.proto.SaveGame;
import spaceinc.testsupport.PersistenceFiles;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A drone working in a system the player is away from keeps its round through a save and a load. */
class OffscreenSavesTest {
    @BeforeEach
    void noSaves() {
        TestSandbox.empty();
    }

    private static Drone loadDrone(DeployedDroneState.Builder drone) throws IOException {
        PersistenceFiles.writeProto("OLD", SaveGame.newBuilder().addDeployedDrones(drone).build());
        return SaveManager.loadGame("OLD").deployedDrones.getFirst();
    }

    private static DeployedDroneState.Builder miner() {
        return DeployedDroneState.newBuilder().setId(3).setType("MINING").setSystemId("SOL")
            .setState(Drone.State.ORBIT_MINING.name()).setTargetName("MARS");
    }

    private static OreShare.Builder share(String ore, int percent) {
        return OreShare.newBuilder().setOre(ore).setPercent(percent).setPurityPercent(55);
    }

    @Test
    void anAwayMinersRoundAndOreMixComeBackAfterALoad() throws IOException {
        GameState game = TestGames.in("ALDEBARAN");
        Drone d = new Drone(3, DroneType.find("MINING"), "SOL", new Vector3f());
        d.state = Drone.State.RETURN_TO_SHIP;
        d.targetName = "MARS";
        d.targetDeposits = List.of(new MineralRegistry.OreDeposit(MineralRegistry.requireOre("QUARTZ"), 100, 80));
        d.offscreen = new OffscreenRound(90f, 30f);
        game.deployedDrones.add(d);
        SaveManager.saveGame("AWAY", game);

        GameState loaded = TestGames.sol();
        GameLoader.load(loaded, "AWAY");
        Drone back = loaded.deployedDrones.getFirst();

        assertEquals(List.of(90f, 30f), List.of(back.offscreen.legKm, back.offscreen.kmLeft()));
        MineralRegistry.OreDeposit ore = back.targetDeposits.getFirst();
        assertEquals(List.of("QUARTZ", 100, 80), List.of(ore.ore.key, ore.percent, ore.purityPercent));
    }

    @Test
    void anAwayBuildersRoundComesBackWithNoOreMix() throws IOException {
        Drone d = loadDrone(DeployedDroneState.newBuilder().setId(5).setType("BUILDER").setSystemId("SOL")
            .setState(Drone.State.TRANSIT_TO_SUPPLY.name()).setBuildStructureId("PSTRUCT_1")
            .setOffscreen(true).setOffscreenLegKm(70f).setOffscreenKmLeft(20f));

        assertEquals(List.of(70f, 20f), List.of(d.offscreen.legKm, d.offscreen.kmLeft()));
        assertEquals(List.of(), d.targetDeposits);
    }

    @Test
    void aMinersRoundMarkedOnlyByItsOresStillLoads() throws IOException {
        Drone d = loadDrone(miner().setOffscreenLegKm(50f).setOffscreenKmLeft(10f).addOffscreenOres(share("HEMATITE", 100)));

        assertEquals(10f, d.offscreen.kmLeft());
    }

    @Test
    void anAwayRoundIsMarkedAsOne() throws IOException {
        GameState game = TestGames.in("ALDEBARAN");
        Drone d = new Drone(3, DroneType.find("REPAIR"), "SOL", new Vector3f());
        d.offscreen = new OffscreenRound(0f, 0f);
        game.deployedDrones.add(d);
        SaveManager.saveGame("AWAY", game);

        assertTrue(PersistenceFiles.readProto("AWAY").getDeployedDrones(0).getOffscreen());
    }

    @Test
    void aDroneFromAnOlderSaveIsNotWorkingOffscreen() throws IOException {
        Drone d = loadDrone(miner());

        assertNull(d.offscreen);
    }

    @Test
    void oresThatConfigNoLongerDefinesAreDropped() throws IOException {
        Drone d = loadDrone(miner().setOffscreenLegKm(50f).setOffscreenKmLeft(10f)
            .addOffscreenOres(share("HEMATITE", 60)).addOffscreenOres(share("UNOBTAINIUM", 40)));

        assertEquals(List.of("HEMATITE"), d.targetDeposits.stream().map(o -> o.ore.key).toList());
        assertEquals(10f, d.offscreen.kmLeft());
    }

    @Test
    void aRoundWithNoKnownOreIsDropped() throws IOException {
        Drone d = loadDrone(miner().setOffscreenLegKm(50f).addOffscreenOres(share("UNOBTAINIUM", 100)));

        assertNull(d.offscreen);
    }

    @Test
    void aDroneInTheSceneSavesNoRound() throws IOException {
        GameState game = TestGames.sol();
        Drone d = new Drone(3, DroneType.find("MINING"), "SOL", new Vector3f());
        d.targetDeposits = List.of(new MineralRegistry.OreDeposit(MineralRegistry.requireOre("QUARTZ"), 100, 80));
        game.deployedDrones.add(d);
        SaveManager.saveGame("HERE", game);

        DeployedDroneState saved = PersistenceFiles.readProto("HERE").getDeployedDrones(0);

        assertEquals(0, saved.getOffscreenOresCount());
    }
}
