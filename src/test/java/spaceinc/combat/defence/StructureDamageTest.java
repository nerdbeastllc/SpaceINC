package spaceinc.combat.defence;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.combat.hostiles.Prey;
import spaceinc.combat.hostiles.StructurePrey;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.save.PersistenceSavedGame;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class StructureDamageTest {
    /** Explosive damage, which shields and hulls take at face value. */
    static final WeaponSpec MISSILE = ItemCatalog.get().weapons.get("MOD_MISSILE_POD");
    private final GameState s = TestGames.sol();

    /** A finished structure of the player's in the current system. */
    public static PlayerStructure built(GameState s, StructureType type, Vector3f at) {
        PlayerStructure ps = new PlayerStructure("PSTRUCT_" + s.nextStructureId++, s.currentSystemId, type, at);
        ps.proto = false;
        s.playerStructures.add(ps);
        return ps;
    }

    private Hostile raider() {
        return HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, new Vector3f(500f, 0f, 500f));
    }

    private boolean hit(PlayerStructure ps, double damage) {
        return StructureDamage.takeHit(s, ps, raider(), new Prey.Strike(MISSILE, damage));
    }

    @Test
    void aHitComesOffTheHull() {
        PlayerStructure depot = built(s, StructureType.STORAGE_DEPOT, new Vector3f());

        assertFalse(hit(depot, 400.0));

        assertEquals(4600.0, depot.hitpoints.hull(depot.capacity()), 1e-9);
        assertTrue(depot.isWorking());
    }

    @Test
    void aShieldArrayInReachTakesTheHitFirst() {
        PlayerStructure depot = built(s, StructureType.STORAGE_DEPOT, new Vector3f());
        PlayerStructure array = built(s, StructureType.SHIELD_ARRAY, new Vector3f(50f, 0f, 0f));

        assertTrue(hit(depot, 400.0));

        assertEquals(5600.0, array.hitpoints.shield(array.capacity()), 1e-9);
        assertEquals(0.0, depot.hitpoints.hullDamage(), 1e-9);
    }

    @Test
    void whatTheArraysShieldCannotHoldReachesTheHull() {
        PlayerStructure depot = built(s, StructureType.STORAGE_DEPOT, new Vector3f());
        PlayerStructure array = built(s, StructureType.SHIELD_ARRAY, new Vector3f(10f, 0f, 0f));
        array.hitpoints.restore(5900.0, 0.0);

        hit(depot, 400.0);

        assertEquals(300.0, depot.hitpoints.hullDamage(), 1e-9);
        assertEquals(0.0, array.hitpoints.hullDamage(), 1e-9);
    }

    @Test
    void anArrayOutOfReachOrOfflineShieldsNothing() {
        PlayerStructure depot = built(s, StructureType.STORAGE_DEPOT, new Vector3f());
        built(s, StructureType.SHIELD_ARRAY, new Vector3f(61f, 0f, 0f));
        PlayerStructure near = built(s, StructureType.SHIELD_ARRAY, new Vector3f(5f, 0f, 0f));
        near.offline = true;

        assertNull(StructureDamage.coveringArray(s, depot));
    }

    @Test
    void theNearestArrayShields() {
        PlayerStructure depot = built(s, StructureType.STORAGE_DEPOT, new Vector3f());
        built(s, StructureType.SHIELD_ARRAY, new Vector3f(40f, 0f, 0f));
        PlayerStructure nearest = built(s, StructureType.SHIELD_ARRAY, new Vector3f(0f, 0f, 20f));

        assertSame(nearest, StructureDamage.coveringArray(s, depot));
    }

    @Test
    void aStructureWithNoHullGoesOfflineAndIsRobbed() {
        PlayerStructure depot = built(s, StructureType.STORAGE_DEPOT, new Vector3f());
        depot.inventory.items.add(PersistenceSavedGame.stack("SUB_HULL_PLATE", 10, 0, 0));
        depot.inventory.items.add(PersistenceSavedGame.stack("EL_O", 4, 1, 0));
        Hostile raider = raider();

        StructureDamage.takeHit(s, depot, raider, new Prey.Strike(MISSILE, 6000.0));

        assertTrue(depot.offline);
        assertFalse(depot.isWorking());
        assertTrue(s.playerStructures.contains(depot));
        assertEquals(8, depot.inventory.items.getFirst().count);
        assertEquals(2, raider.goods.units());
        assertTrue(s.statusMsg.contains("OFFLINE - RAIDERS TOOK 2 ITEMS"), s.statusMsg);
    }

    @Test
    void anOfflineStructureIsNoLongerHunted() {
        PlayerStructure depot = built(s, StructureType.STORAGE_DEPOT, new Vector3f());
        StructurePrey prey = new StructurePrey(depot);
        assertFalse(prey.isGone(s));

        depot.offline = true;

        assertTrue(prey.isGone(s));
    }
}
