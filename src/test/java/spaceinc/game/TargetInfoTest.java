package spaceinc.game;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.items.ShipInventory;
import spaceinc.ship.Ship;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.WorldTestSupport;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TargetInfoTest {
    private final Vector3f at = new Vector3f(1f, 2f, 3f);

    @Test
    void aPlainTargetIsSomethingInSpace() {
        TargetInfo info = new TargetInfo("ROCK", "STONE", List.of(), "NONE", 2f, () -> at);

        assertAll(
            () -> assertEquals("ROCK", info.name),
            () -> assertEquals("STONE", info.category),
            () -> assertEquals(2f, info.radius),
            () -> assertNull(info.jumpTargetSystemId),
            () -> assertNull(info.marketStation),
            () -> assertTrue(info.isInSpace()),
            () -> assertSame(at, info.getPosition()));
    }

    @Test
    void aGateTargetNamesWhereItLeads() {
        TargetInfo info = new TargetInfo("GATE", "GATE", List.of(), "NONE", 2f, "VEGA", () -> at);

        assertEquals("VEGA", info.jumpTargetSystemId);
        assertNull(info.marketStation);
    }

    @Test
    void aDroneTargetFollowsTheDrone() {
        Drone drone = new Drone(7, DroneType.fromItemId("DRONE_MINING"), "SOL", at);

        TargetInfo info = TargetInfo.forDrone(drone);
        drone.position.x = 40f;

        assertEquals(drone.type.displayName + " #7", info.name);
        assertEquals("AUTONOMOUS MINING DRONE", info.category);
        assertEquals("PLAYER FLEET", info.faction);
        assertSame(drone, info.drone);
        assertEquals(40f, info.getPosition().x);
        assertTrue(info.isInSpace());
    }

    @Test
    void anUnfinishedStructureSaysItIsUnderConstruction() {
        PlayerStructure site = new PlayerStructure("S1", "SOL", StructureType.STORAGE_DEPOT, at);

        TargetInfo info = TargetInfo.forStructure(site);

        assertEquals("PROTO STRUCTURE (UNDER CONSTRUCTION)", info.category);
        assertEquals(StructureType.STORAGE_DEPOT.displayName, info.name);
        assertEquals(StructureType.STORAGE_DEPOT.radius, info.radius);
        assertSame(site, info.playerStructure);
        assertEquals(at, info.getPosition());
    }

    @Test
    void aFinishedStructureIsDescribedByItsType() {
        PlayerStructure built = new PlayerStructure("S1", "SOL", StructureType.ORBITAL_FACTORY, at);
        built.proto = false;

        TargetInfo info = TargetInfo.forStructure(built);

        assertEquals(StructureType.ORBITAL_FACTORY.description, info.category);
        assertEquals("PLAYER EMPIRE", info.faction);
        assertTrue(info.isInSpace());
    }

    @Test
    void theShipIsNotSomewhereToFlyTo() {
        Ship ship = new Ship();

        TargetInfo info = TargetInfo.forPlayerShip(ship);

        assertEquals("PLAYER CORVETTE", info.name);
        assertTrue(info.isPlayerShip);
        assertFalse(info.isInSpace());
        assertSame(ship.position, info.getPosition());
    }

    @Test
    void cargoIsNotSomewhereToFlyTo() {
        Ship ship = new Ship();
        ShipInventory.CargoItem ore = WorldTestSupport.stack(ship.inventory, "ORE_HEMATITE");

        TargetInfo info = TargetInfo.forCargoItem(ore, ship);

        assertEquals(ore.name + " (X10)", info.name);
        assertEquals("CARGO // ORE", info.category);
        assertEquals("PLAYER CARGO", info.faction);
        assertSame(ore, info.cargoItem);
        assertFalse(info.isInSpace());
        assertSame(ship.position, info.getPosition());
    }
}
