package spaceinc.save;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.config.CombatRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.ship.PlayerWreck;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import spaceinc.proto.CombatState;
import spaceinc.proto.HostileState;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HostileSavesTest {
    private final GameState s = TestGames.sol();

    @Test
    void aHostileGoesIntoTheSaveAndBack() {
        Hostile h = HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, new Vector3f(5f, 1f, -7f));
        h.hitpoints.takeHit(50.0, CombatRules.Multipliers.EVEN, h.capacity());
        h.loot.put(MineralRegistry.requireOre("HEMATITE"), 2);

        Hostile back = HostileSaves.fromProto(HostileSaves.toProto(h), h.profile);

        assertEquals(h.name(), back.name());
        assertEquals(h.position, back.position);
        assertEquals(h.hitpoints.hullDamage(), back.hitpoints.hullDamage(), 1e-4);
        assertEquals(h.loot, back.loot);
        assertTrue(back.isProvoked());
        assertEquals(Hostile.Mode.RAID, back.mode);
    }

    @Test
    void aHostileWhoseHullIsNoLongerConfiguredIsDropped() {
        assertNull(HostileSaves.fromProto(HostileState.newBuilder().setHull("DREADNOUGHT").build(),
            HostileRules.get().profile(1)));
    }

    @Test
    void theThreatClockAndPlayerWrecksAreRestored() {
        s.combat.threat.firstContactDone = true;
        s.combat.threat.nextEncounterAt = 9000.0;
        s.combat.threat.graceUntil.put("VEGA", 700.0);
        s.combat.playerWrecks.add(new PlayerWreck("VEGA", new Vector3f(1f, 2f, 3f),
            List.of(PersistenceSavedGame.stack("ORE_HEMATITE", 4, 0, 0)), 800.0));
        HostileBrainTest.hostile(s, 1, Hostile.Mode.SIGHTING, new Vector3f());
        CombatState saved = HostileSaves.addTo(CombatState.newBuilder(), s.combat).build();

        GameState loaded = TestGames.sol();
        HostileSaves.restore(loaded, saved);

        assertTrue(loaded.combat.threat.firstContactDone);
        assertEquals(9000.0, loaded.combat.threat.nextEncounterAt);
        assertEquals(700.0, loaded.combat.threat.graceUntil.get("VEGA"));
        assertEquals(4, loaded.combat.playerWrecks.all().get(0).units());
        assertEquals(1, loaded.combat.hostiles.all().size());
        assertEquals(s.combat.hostiles.nextId(), loaded.combat.hostiles.nextId());
    }

    @Test
    void anOlderSaveStartsTheClockAsThoughJustArrived() {
        GameState loaded = TestGames.in("RIGEL");
        loaded.playClock.restore(3000.0);
        loaded.combat.threat.firstContactDone = true;

        HostileSaves.restore(loaded, CombatState.getDefaultInstance());

        assertFalse(loaded.combat.threat.firstContactDone);
        assertEquals(3000.0 + HostileRules.get().timing().frontierFirstMinutes() * 60.0,
            loaded.combat.threat.nextEncounterAt, 1e-6);
        assertTrue(loaded.combat.hostiles.isEmpty());
    }
}
