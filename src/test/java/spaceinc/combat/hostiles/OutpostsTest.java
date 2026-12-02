package spaceinc.combat.hostiles;

import spaceinc.combat.Hitpoints;
import spaceinc.combat.threat.SystemHeat;
import spaceinc.combat.threat.ThreatEvents;
import spaceinc.config.FrontierRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutpostsTest {
    /** Rigel is tier 4, lawless enough for an outpost. */
    private final GameState s = TestGames.in("RIGEL");
    private final Outpost outpost = s.combat.outposts.here(s);

    private void shipAt(float km) {
        s.ship.position.set(outpost.position()).add(km, 0f, 0f);
    }

    @Test
    void lawlessSystemsHaveAnOutpost() {
        assertNotNull(outpost);
        assertTrue(s.combat.targets(s).contains(outpost));
        assertNull(TestGames.sol().combat.outposts.here(TestGames.sol()));
    }

    @Test
    void itStandsInTheSamePlaceEachTime() {
        float fromStar = outpost.position().distance(s.starSystem.starPos);

        assertEquals(Outposts.place(s, "RIGEL"), outpost.position());
        assertEquals(FrontierRules.get().outpost().distanceKm(), fromStar, 25.0);
        assertEquals(Outposts.owner(s, "RIGEL"), outpost.faction);
        assertTrue(outpost.faction.flies(4));
    }

    @Test
    void itsGunsFireOnAShipInReach() {
        shipAt(5f);

        assertEquals(outpost.mounts.size(), OutpostGuns.fire(s, outpost, 100.0));
    }

    @Test
    void itsGunsHoldWithNothingInReach() {
        shipAt((float) outpost.reach() + 50f);

        assertEquals(0, OutpostGuns.fire(s, outpost, 100.0));
    }

    @Test
    void itsWarlordComesOutOnceWhenTheShipDrawsNear() {
        shipAt((float) FrontierRules.get().outpost().guardKm() - 10f);

        Hostile warlord = OutpostGuns.callWarlord(s, outpost);

        assertNotNull(warlord);
        assertEquals(HostileRules.Role.WARLORD, warlord.role());
        assertEquals(outpost.faction, warlord.faction);
        assertNull(OutpostGuns.callWarlord(s, outpost));
    }

    @Test
    void theWarlordStaysAwayFromAFarShip() {
        shipAt((float) FrontierRules.get().outpost().guardKm() + 10f);

        assertNull(OutpostGuns.callWarlord(s, outpost));
        assertFalse(outpost.warlordCalled);
    }

    @Test
    void raidsComeFromTheOutpost() {
        Vector3f target = ThreatEvents.raidTarget(s);
        double expected = Math.atan2(outpost.position().z - target.z, outpost.position().x - target.x);

        assertEquals(expected, ThreatEvents.raidAngle(s), 1e-9);
    }

    @Test
    void destroyingItPaysAndQuietsTheSystemUntilItIsRebuilt() {
        int credits = s.credits;
        int blueprints = blueprintsInHold();
        s.combat.heat.add("RIGEL", 40.0);
        Hitpoints.Capacity max = outpost.capacity();
        outpost.hitpoints().restore(max.shield(), max.hull());

        s.combat.outposts.update(s, 0.1);

        FrontierRules.Outpost rules = FrontierRules.get().outpost();
        assertEquals(credits + rules.loot().bounty(), s.credits);
        assertEquals(blueprints + 1, blueprintsInHold());
        assertEquals(rules.loot().salvage(), s.combat.wrecks.inSystem("RIGEL").get(0).salvage());
        assertTrue(s.statusMsg.contains("OUTPOST DESTROYED"), s.statusMsg);
        assertNull(s.combat.outposts.here(s));
        assertTrue(s.combat.heat.isQuiet("RIGEL"));
        assertEquals(SystemHeat.floor(s, "RIGEL"), s.combat.heat.of("RIGEL"));
        s.combat.heat.add("RIGEL", 30.0);
        assertEquals(SystemHeat.floor(s, "RIGEL"), s.combat.heat.of("RIGEL"));

        s.playClock.restore(s.playClock.seconds() + rules.respawnHours().get(1) * 3600.0 + 1.0);
        Outpost rebuilt = s.combat.outposts.here(s);
        assertNotNull(rebuilt);
        assertNotSame(outpost, rebuilt);
        assertFalse(rebuilt.isDestroyed());
    }

    private int blueprintsInHold() {
        return FrontierRules.get().drops().blueprints().stream()
            .mapToInt(id -> TestGames.count(s.ship.inventory, id)).sum();
    }
}
