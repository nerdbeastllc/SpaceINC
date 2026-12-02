package spaceinc.combat.threat;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrain;
import spaceinc.config.FrontierRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.CombatKeys;
import spaceinc.ui.hud.ThreatBanner;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrontierEventsTest {
    /** Vega is tier 2, where the Syndicate first demands tribute. */
    private final GameState s = TestGames.in("VEGA");
    private final ThreatDirector threat = s.combat.threat;

    private TributeDemand demand() {
        s.credits = 100_000;
        FrontierEvents.demandTribute(s);
        return threat.demands.get("VEGA");
    }

    @Test
    void theSyndicateDemandsAShareOfTheCredits() {
        TributeDemand demand = demand();

        assertEquals("SYNDICATE", demand.faction);
        assertEquals(5000, demand.amount);
        assertTrue(s.statusMsg.startsWith("CRIMSON SYNDICATE DEMANDS 5000 CR TRIBUTE"), s.statusMsg);
        assertEquals(demand.text(), threat.outlook(s));
        assertEquals(demand.text(), ThreatBanner.text(s));
    }

    @Test
    void aSmallPurseIsAskedTheLeast() {
        s.credits = 2000;
        FrontierEvents.demandTribute(s);

        assertEquals(FrontierRules.get().tribute().least(), threat.demands.get("VEGA").amount);
    }

    @Test
    void payingBuysAnHourOfPeaceFromThatFaction() {
        demand();

        assertTrue(FrontierEvents.pay(s));

        assertEquals(95_000, s.credits);
        assertTrue(threat.demands.isEmpty());
        assertTrue(threat.isPaidOff(s, "SYNDICATE"));
        assertNull(FrontierEvents.tributeTaker(s));
        assertEquals("SCAVENGERS", ThreatEvents.faction(s).key());
        s.playClock.restore(s.playClock.seconds() + FrontierRules.get().tribute().quietMinutes() * 60.0 + 1.0);
        assertFalse(threat.isPaidOff(s, "SYNDICATE"));
    }

    @Test
    void aTributeCannotBePaidWithoutTheCredits() {
        demand();
        s.credits = 10;

        assertFalse(FrontierEvents.pay(s));

        assertNotNull(threat.demands.get("VEGA"));
        assertTrue(s.statusMsg.startsWith("NOT ENOUGH CREDITS"), s.statusMsg);
    }

    @Test
    void theKeyPPaysTheTribute() {
        demand();

        assertTrue(CombatKeys.press(s, org.lwjgl.glfw.GLFW.GLFW_KEY_P));

        assertTrue(threat.demands.isEmpty());
    }

    @Test
    void anUnansweredDemandBringsARaid() {
        demand();

        assertTrue(FrontierEvents.update(s, FrontierRules.get().tribute().answerSeconds() + 1.0));

        assertTrue(threat.demands.isEmpty());
        assertFalse(s.combat.hostiles.isEmpty());
        assertTrue(s.combat.hostiles.all().stream().allMatch(h -> h.faction.key().equals("SYNDICATE")));
        assertTrue(s.statusMsg.startsWith("TRIBUTE REFUSED: CRIMSON SYNDICATE RAID"), s.statusMsg);
    }

    @Test
    void aTowCallsOffTheDemand() {
        demand();

        threat.grantGrace("VEGA", s.playClock.seconds());

        assertTrue(threat.demands.isEmpty());
    }

    @Test
    void anAmbushWaitsForTheShipToLeaveWarp() {
        GameState rigel = TestGames.in("RIGEL");
        rigel.combat.threat.ambushIn = -1.0;
        rigel.ship.setWarping(true);

        FrontierEvents.ambush(rigel);
        FrontierEvents.update(rigel, 1.0);
        assertTrue(rigel.combat.hostiles.isEmpty());

        rigel.ship.setWarping(false);
        FrontierEvents.update(rigel, 0.1);

        List<Hostile> came = rigel.combat.hostiles.all();
        assertFalse(came.isEmpty());
        assertTrue(rigel.statusMsg.startsWith("AMBUSH: "), rigel.statusMsg);
        assertTrue(came.stream().anyMatch(h -> h.role() == HostileRules.Role.TACKLER), "tier 4 ambushes bring a tackler");
        double nearest = came.stream().mapToDouble(h -> h.position.distance(rigel.ship.position)).min().orElseThrow();
        assertTrue(nearest > 30.0 && nearest < 100.0, "ambush at " + nearest + " km");
    }

    @Test
    void aPatrolRoamsRoundTheDrones() {
        List<Hostile> came = FrontierEvents.patrol(s);

        assertFalse(came.isEmpty());
        assertTrue(came.stream().allMatch(h -> h.mode == Hostile.Mode.ROAM && h.home != null));
        assertTrue(came.stream().allMatch(Hostile::isThreat));
        assertTrue(s.statusMsg.contains("PATROL"), s.statusMsg);
    }

    @Test
    void aRoamingPatrolLeavesAfterItsTime() {
        Hostile h = FrontierEvents.patrol(s).get(0);
        h.age = HostileBrain.ROAM_SECONDS;

        HostileBrain.think(s, h);

        assertEquals(Hostile.Doing.LEAVE, h.doing);
    }

    @Test
    void theFrontierHasSeveralFactions() {
        assertEquals("2 FACTIONS ACTIVE", ThreatDirector.active(s));
        assertEquals("SCAVENGERS ACTIVE", ThreatDirector.active(TestGames.sol()));
    }
}
