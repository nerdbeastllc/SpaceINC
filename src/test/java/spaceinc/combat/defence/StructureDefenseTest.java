package spaceinc.combat.defence;

import spaceinc.combat.allies.DroneDamageTest;
import spaceinc.combat.hostiles.DronePrey;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrain;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.combat.hostiles.Prey;
import spaceinc.combat.hostiles.StructurePrey;
import spaceinc.combat.threat.ThreatEvents;
import spaceinc.config.ItemCatalog;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class StructureDefenseTest {
    public static final ModSpec AUTOCANNON = ItemCatalog.get().mods.get("MOD_AUTOCANNON");
    private final GameState s = TestGames.sol();
    private final PlayerStructure battery = StructureDamageTest.built(s, StructureType.WEAPON_BATTERY, new Vector3f());

    private Hostile raiderAt(float km) {
        return HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, new Vector3f(km, 0f, 0f));
    }

    @Test
    void aBatteryHasTheConfiguredGunSlots() {
        assertEquals(4, battery.guns.slotCount(ModSlotType.WEAPON));
        assertEquals(0, new PlayerStructure("P", "SOL", StructureType.STORAGE_DEPOT, new Vector3f())
            .guns.slotCount(ModSlotType.WEAPON));
    }

    @Test
    void aBatteryFiresItsGunsAtARaiderInReach() {
        battery.guns.fit(ModSlotType.WEAPON, 0, AUTOCANNON);
        battery.guns.fit(ModSlotType.WEAPON, 2, AUTOCANNON);
        Hostile raider = raiderAt(20f);

        assertEquals(2, StructureDefense.fire(s, battery, 1.0));
        assertFalse(raider.isProvoked(), "battery fire does not count as the ship shooting");
    }

    @Test
    void aRaiderOutOfReachIsLeftAlone() {
        battery.guns.fit(ModSlotType.WEAPON, 0, AUTOCANNON);
        raiderAt(200f);

        assertEquals(0, StructureDefense.fire(s, battery, 1.0));
    }

    @Test
    void aBatteryWithNoGunsDoesNothing() {
        raiderAt(5f);

        assertEquals(0, StructureDefense.fire(s, battery, 1.0));
    }

    @Test
    void anOfflineBatteryHoldsFire() {
        battery.guns.fit(ModSlotType.WEAPON, 0, AUTOCANNON);
        battery.offline = true;
        raiderAt(20f);

        StructureDefense.update(s, 1.0);

        assertTrue(battery.mounts.fitted().isEmpty());
    }

    @Test
    void theNearestRaiderThatIsStillAThreatIsTheTarget() {
        Hostile fleeing = raiderAt(5f);
        fleeing.doing = Hostile.Doing.FLEE;
        Hostile next = raiderAt(15f);
        raiderAt(25f);

        assertSame(next, StructureDefense.nearestThreat(s, battery.position, 36.0));
        assertNull(StructureDefense.nearestThreat(s, battery.position, 4.0));
    }

    @Test
    void aShieldArrayRecharges() {
        PlayerStructure array = StructureDamageTest.built(s, StructureType.SHIELD_ARRAY, new Vector3f(9f, 0f, 0f));
        array.hitpoints.restore(1000.0, 0.0);

        StructureDefense.update(s, 1.0);

        assertEquals(960.0, array.hitpoints.shieldDamage(), 1e-9);
    }

    @Test
    void raidersHuntANearerStructureBeforeADrone() {
        DroneDamageTest.deploy(s, "DRONE_MINING", new Vector3f(100f, 0f, 0f));
        Hostile raider = raiderAt(30f);

        Prey prey = HostileBrain.choosePrey(s, raider);

        assertInstanceOf(StructurePrey.class, prey);
        assertSame(battery, ((StructurePrey) prey).structure());
    }

    @Test
    void sightingsOnlyLookAtDrones() {
        Drone drone = DroneDamageTest.deploy(s, "DRONE_MINING", new Vector3f(100f, 0f, 0f));
        Hostile sighting = HostileBrainTest.hostile(s, 1, Hostile.Mode.SIGHTING, new Vector3f(30f, 0f, 0f));

        Prey prey = HostileBrain.choosePrey(s, sighting);

        assertInstanceOf(DronePrey.class, prey);
        assertSame(drone, ((DronePrey) prey).drone());
    }

    @Test
    void anOfflineStructureIsPassedOver() {
        battery.offline = true;

        assertNull(StructureDefense.nearestWorking(s, new Vector3f()));
    }

    @Test
    void raidsHeadForTheStructureNearestTheShip() {
        assertEquals(battery.position, ThreatEvents.raidTarget(s));
    }
}
