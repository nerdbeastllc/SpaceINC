package spaceinc.save;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.Outpost;
import spaceinc.combat.hostiles.Outposts;
import spaceinc.combat.threat.PendingRaid;
import spaceinc.combat.threat.ThreatDirector;
import spaceinc.combat.threat.TributeDemand;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import spaceinc.proto.HostileState;
import spaceinc.proto.ThreatState;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrontierSavesTest {
    private final GameState s = TestGames.sol();

    @Test
    void aHostileKeepsItsFactionSquadAndHome() {
        HostileRules rules = HostileRules.get();
        Hostile h = s.combat.hostiles.spawn(rules.hull("CARRIER"), rules.profile(5), Hostile.Mode.ROAM, new Vector3f(5f, 0f, 5f));
        h.faction = rules.faction("VOID");
        h.squad = 6;
        h.launched = true;
        h.home = new Vector3f(1f, 2f, 3f);

        Hostile loaded = HostileSaves.fromProto(HostileSaves.toProto(h), rules.profile(5));

        assertEquals("VOID", loaded.faction.key());
        assertEquals(6, loaded.squad);
        assertTrue(loaded.launched);
        assertEquals(h.home, loaded.home);
        assertEquals(Hostile.Mode.ROAM, loaded.mode);
    }

    @Test
    void anOldOrUnknownSaveFallsBack() {
        HostileState old = HostileState.newBuilder().setId(3).setHull("SKIFF").setMode("SOMETHING").setFaction("GONE").build();

        Hostile loaded = HostileSaves.fromProto(old, HostileRules.get().profile(1));

        assertEquals(Hostile.Mode.RAID, loaded.mode);
        assertEquals(HostileRules.get().firstFaction(), loaded.faction);
        assertEquals(null, loaded.home);
    }

    @Test
    void tributeQuietAndOutpostsAreKept() {
        ThreatDirector threat = s.combat.threat;
        threat.demands.put("VEGA", new TributeDemand("SYNDICATE", 1200, 20.0));
        threat.tributeUntil.put(ThreatDirector.tributeKey("SIRIUS", "SYNDICATE"), 900.0);
        threat.pending.put("RIGEL", new PendingRaid(30.0, 100.0, 1.0, "VOID"));
        s.combat.heat.quiet(s, "RIGEL", 5000.0);
        s.combat.outposts.restore(Map.of("EPSILON", new Outposts.Saved(10.0, 20.0, true)), Map.of("RIGEL", 8000.0));

        ThreatState saved = HostileSaves.toProto(s.combat);
        GameState other = TestGames.sol();
        HostileSaves.fromProto(saved, other.combat);

        assertEquals(1200, other.combat.threat.demands.get("VEGA").amount);
        assertEquals("SYNDICATE", other.combat.threat.demands.get("VEGA").faction);
        assertEquals(threat.tributeUntil, other.combat.threat.tributeUntil);
        assertEquals("VOID", other.combat.threat.pending.get("RIGEL").faction);
        assertEquals(Map.of("RIGEL", 5000.0), other.combat.heat.quietUntil());
        assertEquals(Map.of("EPSILON", new Outposts.Saved(10.0, 20.0, true)), other.combat.outposts.standingToSave());
        assertEquals(Map.of("RIGEL", 8000.0), other.combat.outposts.rebuildAt());
    }

    @Test
    void aSavedOutpostIsDamagedWhenThePlayerReturns() {
        GameState rigel = TestGames.in("RIGEL");
        rigel.combat.outposts.restore(Map.of("RIGEL", new Outposts.Saved(100.0, 300.0, true)), Map.of());

        Outpost outpost = rigel.combat.outposts.here(rigel);

        assertEquals(100.0, outpost.hitpoints().shieldDamage());
        assertEquals(300.0, outpost.hitpoints().hullDamage());
        assertTrue(outpost.warlordCalled);
    }
}
