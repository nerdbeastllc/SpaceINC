package spaceinc.drones;

import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The mining round DroneController flies: out to the target, mine, deliver and go back. */
class DroneMiningTest {
    private static final float MINE_SECONDS = 1.25f;

    private GameState game;
    private ShipInventory cargo;
    private Drone miner;
    private Vector3f rockAt;

    @BeforeEach
    void newGame() {
        game = AutomationKit.game();
        cargo = AutomationKit.roomy(game.ship.inventory);
        miner = AutomationKit.drone(game, "MINING");
        rockAt = new Vector3f(game.ship.position).add(40f, 0f, 0f);
    }

    private void mine(MineralRegistry.OreDeposit... deposits) {
        miner.assignMiningTarget(AutomationKit.rock("ROCK", rockAt, List.of(deposits)));
    }

    private boolean reaches(Drone.State state) {
        return AutomationKit.flyUntil(game, 60, () -> miner.state == state);
    }

    private int held(String oreKey) {
        return miner.cargoHold.getOrDefault(MineralRegistry.requireOre(oreKey), 0);
    }

    /** Fills the hold and sends the drone home with it. */
    private void sendHomeWith(String oreKey, int units) {
        miner.cargoHold.put(MineralRegistry.requireOre(oreKey), units);
        miner.state = Drone.State.RETURN_TO_SHIP;
    }

    @Test
    void theDroneFliesOutAndStartsMiningNearTheTarget() {
        mine(AutomationKit.deposit("HEMATITE", 100));

        assertTrue(reaches(Drone.State.ORBIT_MINING));
        assertTrue(miner.position.distance(rockAt) <= 4.2f);
    }

    @Test
    void oneUnitIsMinedEveryCycle() {
        mine(AutomationKit.deposit("HEMATITE", 100));
        reaches(Drone.State.ORBIT_MINING);

        AutomationKit.fly(game, MINE_SECONDS * 3 + 0.1);

        assertEquals(3, miner.getTotalCargoCount());
    }

    @Test
    void theOreMinedMatchesTheDepositShares() {
        mine(AutomationKit.deposit("HEMATITE", 75), AutomationKit.deposit("QUARTZ", 25));

        assertTrue(reaches(Drone.State.RETURN_TO_SHIP));

        assertEquals(6, held("HEMATITE"));
        assertEquals(2, held("QUARTZ"));
    }

    @Test
    void aDepositListedAtZeroPercentStillCountsAsATrace() {
        mine(AutomationKit.deposit("HEMATITE", 7), AutomationKit.deposit("QUARTZ", 0));

        reaches(Drone.State.RETURN_TO_SHIP);

        assertEquals(1, held("QUARTZ"));
    }

    @Test
    void aTargetWithoutKnownDepositsYieldsHematite() {
        mine();

        reaches(Drone.State.RETURN_TO_SHIP);

        assertEquals(miner.cargoCapacity, held("HEMATITE"));
    }

    @Test
    void aMissingDepositListAlsoYieldsHematite() {
        mine();
        miner.targetDeposits = null;

        reaches(Drone.State.RETURN_TO_SHIP);

        assertEquals(miner.cargoCapacity, held("HEMATITE"));
    }

    @Test
    void aFullHoldIsDeliveredAndTheDroneGoesBackToWork() {
        mine(AutomationKit.deposit("QUARTZ", 100));

        boolean delivered = AutomationKit.flyUntil(game, 120, () -> TestGames.count(cargo, "ORE_QUARTZ") > 0);

        assertAll(
            () -> assertTrue(delivered),
            () -> assertEquals(8, TestGames.count(cargo, "ORE_QUARTZ")),
            () -> assertTrue(miner.cargoHold.isEmpty()),
            () -> assertEquals(Drone.State.TRANSIT_TO_TARGET, miner.state));
    }

    @Test
    void aDroneWithoutATargetFollowsTheShipAfterDelivering() {
        sendHomeWith("QUARTZ", 3);

        assertTrue(reaches(Drone.State.FOLLOW_SHIP));
        assertEquals(3, TestGames.count(cargo, "ORE_QUARTZ"));
        assertEquals("DRONE #1 DEPOSITED 3X RAW ORE TO SHIP CARGO", game.statusMsg);
    }

    @Test
    void aDroneReturningEmptyHandedPostsNoDeposit() {
        miner.state = Drone.State.RETURN_TO_SHIP;

        assertTrue(reaches(Drone.State.FOLLOW_SHIP));
        assertEquals("", game.statusMsg);
    }

    @Test
    void emptyEntriesInTheHoldAreDropped() {
        sendHomeWith("QUARTZ", 0);

        reaches(Drone.State.FOLLOW_SHIP);

        assertTrue(miner.cargoHold.isEmpty() && cargo.items.isEmpty());
    }

    @Test
    void aTargetThatMovesAwayIsChased() {
        mine(AutomationKit.deposit("HEMATITE", 100));
        reaches(Drone.State.ORBIT_MINING);
        rockAt.add(50f, 0f, 0f);

        AutomationKit.fly(game, AutomationKit.STEP);

        assertEquals(Drone.State.TRANSIT_TO_TARGET, miner.state);
    }

    @Test
    void withAFullShipTheDroneKeepsItsOreAndWaits() {
        AutomationKit.fill(cargo);
        sendHomeWith("QUARTZ", 8);

        assertTrue(reaches(Drone.State.FOLLOW_SHIP));
        assertEquals("SHIP CARGO FULL - DRONE HOLDING ORE", game.statusMsg);
        AutomationKit.fly(game, 5);

        assertEquals(Drone.State.FOLLOW_SHIP, miner.state);
        assertEquals(8, held("QUARTZ"));
    }

    @Test
    void aWaitingDroneDeliversOnceThereIsRoom() {
        mine(AutomationKit.deposit("QUARTZ", 100));
        AutomationKit.fill(cargo);
        sendHomeWith("QUARTZ", 8);
        reaches(Drone.State.FOLLOW_SHIP);

        cargo.maxMassKg = 1e9;

        assertTrue(reaches(Drone.State.TRANSIT_TO_TARGET));
        assertEquals(8, TestGames.count(cargo, "ORE_QUARTZ"));
    }

    @Test
    void whatFitsIsDeliveredAndTheRestIsKept() {
        sendHomeWith("QUARTZ", 7);
        miner.cargoHold.put(MineralRegistry.requireOre("HEMATITE"), 1);
        cargo.maxMassKg = AutomationKit.item("ORE_HEMATITE").unitMassKg + 0.001;

        reaches(Drone.State.FOLLOW_SHIP);

        assertEquals(1, TestGames.count(cargo, "ORE_HEMATITE"));
        assertEquals(7, miner.getTotalCargoCount());
    }

    @Test
    void oreBoundForAStationGoesToItsHangar() {
        StarSystem.MarketStation station = AutomationKit.market(game);
        miner.assignDepositStation(station);
        sendHomeWith("QUARTZ", 5);

        assertTrue(reaches(Drone.State.FOLLOW_SHIP));

        assertEquals(5, TestGames.count(game.getHangarFor(station), "ORE_QUARTZ"));
        assertTrue(miner.position.distance(station.position) < 4f);
        assertEquals("DRONE #1 DEPOSITED 5X RAW ORE TO " + station.name, game.statusMsg);
    }

    @Test
    void afterAStationDeliveryTheDroneReturnsToItsTarget() {
        mine(AutomationKit.deposit("QUARTZ", 100));
        miner.assignDepositStation(AutomationKit.market(game));
        sendHomeWith("QUARTZ", 5);

        boolean back = AutomationKit.flyUntil(game, 200, () -> miner.cargoHold.isEmpty());

        assertTrue(back);
        assertEquals(Drone.State.TRANSIT_TO_TARGET, miner.state);
    }

    @Test
    void aFullHangarIsReportedAndRetriedLater() {
        ShipInventory hangar = game.getHangarFor(AutomationKit.market(game));
        miner.assignDepositStation(AutomationKit.market(game));
        miner.depositStationName = null;
        AutomationKit.fill(hangar);
        sendHomeWith("QUARTZ", 5);

        assertTrue(AutomationKit.flyUntil(game, 200, () -> miner.state == Drone.State.FOLLOW_SHIP));
        assertEquals("STATION HANGAR FULL - DRONE HOLDING ORE", game.statusMsg);
        hangar.maxMassKg = 1e9;

        assertTrue(AutomationKit.flyUntil(game, 200, () -> miner.cargoHold.isEmpty()));
        assertEquals(5, TestGames.count(hangar, "ORE_QUARTZ"));
    }

    @Test
    void aStationThatIsNotHereIsReachedAtItsLastKnownPlace() {
        miner.depositMode = Drone.DepositMode.STATION;
        miner.depositStationId = "ELSEWHERE";
        miner.depositStationPos.set(rockAt);
        sendHomeWith("QUARTZ", 2);

        assertTrue(reaches(Drone.State.FOLLOW_SHIP));

        assertEquals(2, TestGames.count(game.stationHangars.get("ELSEWHERE"), "ORE_QUARTZ"));
    }

    @Test
    void aStationDropoffWithoutAStationMeansTheShip() {
        miner.depositMode = Drone.DepositMode.STATION;
        sendHomeWith("QUARTZ", 2);

        reaches(Drone.State.FOLLOW_SHIP);

        assertEquals(2, TestGames.count(cargo, "ORE_QUARTZ"));
    }

    @Test
    void aWaitingDroneHeadsHomeAgain() {
        miner.state = Drone.State.WAITING_FOR_PLAYER;
        miner.position.set(rockAt);

        DroneController.updateDrones(game, AutomationKit.STEP);

        assertEquals(Drone.State.RETURN_TO_SHIP, miner.state);
    }
}
