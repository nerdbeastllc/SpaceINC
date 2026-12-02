package spaceinc.drones;

import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.testsupport.AutomationKit;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DroneTest {
    private Drone miner;

    @BeforeEach
    void newDrone() {
        miner = new Drone(1, DroneType.find("MINING"), "SOL", new Vector3f(1f, 2f, 3f));
    }

    private TargetInfo mineAt(Vector3f at) {
        TargetInfo rock = AutomationKit.rock("ROCK", at, List.of(AutomationKit.deposit("HEMATITE", 100)));
        miner.assignMiningTarget(rock);
        return rock;
    }

    @Test
    void aNewDroneFollowsTheShipFromItsOwnCopyOfThePosition() {
        Vector3f spawn = new Vector3f(4f, 5f, 6f);
        Drone d = new Drone(7, DroneType.find("MINING"), "SOL", spawn);
        spawn.set(0f);

        assertEquals(new Vector3f(4f, 5f, 6f), d.position);
        assertEquals(Drone.State.FOLLOW_SHIP, d.state);
        assertFalse(d.hasJob());
    }

    @Test
    void dronesStartAtDifferentPointsAroundTheShip() {
        Drone other = new Drone(2, miner.type, "SOL", new Vector3f());

        assertNotEquals(miner.orbitAngle, other.orbitAngle);
        assertTrue(other.orbitAngle >= 0f && other.orbitAngle < (float) (Math.PI * 2.0));
    }

    @ParameterizedTest
    @CsvSource({
        "FOLLOW_SHIP,        PLAYER_SHIP, ,     true",
        "WAITING_FOR_PLAYER, PLAYER_SHIP, ,     true",
        "RECALLING,          STATION,     ,     true",
        "RETURN_TO_SHIP,     PLAYER_SHIP, ,     true",
        "RETURN_TO_SHIP,     STATION,     ,     false",
        "TRANSIT_TO_SUPPLY,  PLAYER_SHIP, ,     true",
        "TRANSIT_TO_SUPPLY,  PLAYER_SHIP, DOCK, false",
        "TRANSIT_TO_TARGET,  PLAYER_SHIP, ,     false",
        "ORBIT_MINING,       PLAYER_SHIP, ,     false",
        "ORBIT_BUILDING,     PLAYER_SHIP, ,     false",
    })
    void knowsWhetherItIsHeadingForTheShip(Drone.State state, Drone.DepositMode mode, String supplier,
                                           boolean expected) {
        miner.state = state;
        miner.depositMode = mode;
        miner.supplyStationId = supplier;

        assertEquals(expected, miner.isHeadingToShip());
    }

    @Test
    void aMiningOrderSendsTheDroneToTheTarget() {
        miner.buildStructureId = "PSTRUCT_1";
        miner.ratioCredits.put(MineralRegistry.requireOre("HEMATITE"), 5);

        TargetInfo rock = mineAt(new Vector3f(10f, 0f, 0f));

        assertAll(
            () -> assertEquals(Drone.State.TRANSIT_TO_TARGET, miner.state),
            () -> assertEquals("ROCK", miner.targetName),
            () -> assertEquals(rock.deposits, miner.targetDeposits),
            () -> assertEquals(new Vector3f(10f, 0f, 0f), miner.lastTargetPos),
            () -> assertNull(miner.buildStructureId),
            () -> assertTrue(miner.ratioCredits.isEmpty()));
    }

    @Test
    void aTargetWithoutDepositListGivesAnEmptyOne() {
        miner.assignMiningTarget(AutomationKit.rock("BARE", new Vector3f(), null));

        assertTrue(miner.targetDeposits.isEmpty());
    }

    @Test
    void theTargetPositionFollowsAMovingTarget() {
        Vector3f at = new Vector3f(10f, 0f, 0f);
        mineAt(at);
        at.set(20f, 0f, 0f);

        assertEquals(new Vector3f(20f, 0f, 0f), miner.resolveTargetPosition());
    }

    @Test
    void withoutALinkTheLastKnownTargetPositionIsKept() {
        miner.lastTargetPos.set(3f, 3f, 3f);

        assertEquals(new Vector3f(3f, 3f, 3f), miner.resolveTargetPosition());
    }

    @Test
    void clearingTheJobKeepsWhatTheDroneCarries() {
        mineAt(new Vector3f());
        miner.addOre(MineralRegistry.requireOre("HEMATITE"));
        miner.itemCargo.put("SUB_HULL_PLATE", 2);
        miner.miningProgress = 1f;

        miner.clearJob();

        assertAll(
            () -> assertFalse(miner.hasJob()),
            () -> assertNull(miner.targetPosSupplier),
            () -> assertEquals(0f, miner.miningProgress),
            () -> assertEquals(1, miner.getTotalCargoCount()),
            () -> assertEquals(2, miner.getBuildCargoCount()));
    }

    @Test
    void aBuildAssignmentCountsAsAJob() {
        miner.buildStructureId = "PSTRUCT_1";

        assertTrue(miner.hasJob());
    }

    @Test
    void theDropoffCanBeAStationAndThenTheShipAgain() {
        StarSystem.MarketStation station = AutomationKit.market(AutomationKit.game());

        miner.assignDepositStation(station);
        assertEquals(Drone.DepositMode.STATION, miner.depositMode);
        assertEquals(station.id, miner.depositStationId);
        assertEquals(station.position, miner.depositStationPos);

        miner.assignDepositShip();
        assertAll(
            () -> assertEquals(Drone.DepositMode.PLAYER_SHIP, miner.depositMode),
            () -> assertNull(miner.depositStationId),
            () -> assertNull(miner.depositStationName));
    }

    @Test
    void theHoldTakesNoMoreThanItsCapacity() {
        MineralRegistry.OreType ore = MineralRegistry.requireOre("HEMATITE");
        for (int i = 0; i < miner.cargoCapacity + 3; i++) miner.addOre(ore);
        miner.addOre(null);

        assertEquals(miner.cargoCapacity, miner.getTotalCargoCount());
    }

    @Test
    void addingNoOreLeavesTheHoldEmpty() {
        miner.addOre(null);

        assertTrue(miner.cargoHold.isEmpty());
    }

    @Test
    void aMinerDescribesItsOre() {
        assertEquals("EMPTY (0/8)", miner.getCargoSummary());
        miner.addOre(MineralRegistry.requireOre("HEMATITE"));
        miner.addOre(MineralRegistry.requireOre("QUARTZ"));

        assertEquals("2/8 RAW ORE", miner.getCargoSummary());
    }

    @Test
    void aBuilderDescribesItsParts() {
        Drone builder = new Drone(2, DroneType.find("BUILDER"), "SOL", new Vector3f());
        assertEquals("EMPTY (0/6)", builder.getCargoSummary());
        builder.itemCargo.put("SUB_HULL_PLATE", 2);
        builder.itemCargo.put("SUB_DECK_PLATING", 3);

        assertEquals("5/6 SUB-COMPONENTS", builder.getCargoSummary());
    }

    @ParameterizedTest
    @CsvSource({"MINING, true, false, false", "COMBAT, false, true, false", "BUILDER, false, false, true"})
    void configuredDroneTypesHaveTheirAbility(String key, boolean mine, boolean combat, boolean build) {
        DroneType type = DroneType.find(key);

        assertEquals(List.of(mine, combat, build), List.of(type.canMine, type.canCombat, type.canBuild));
    }

    @Test
    void aDroneTypeIsFoundByTheItemThatDeploysIt() {
        DroneType type = DroneType.find("BUILDER");

        assertEquals("DRONE_BUILDER", type.toItemSpec().id);
        assertEquals(type, DroneType.fromItemId("DRONE_BUILDER"));
        assertEquals(type.toItemSpec().name, type.displayName);
    }

    @Test
    void unknownKeysAndItemsHaveNoDroneType() {
        assertNull(DroneType.find("TANKER"));
        assertNull(DroneType.fromItemId("ORE_HEMATITE"));
    }
}
