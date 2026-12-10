package spaceinc.structures;

import spaceinc.config.BodyRules;
import spaceinc.discovery.SurveyScan;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.world.Bodies;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Surface mines and gas harvesters: where they may go, what they make, and when they fill up. */
class OutpostsTest {
    private final GameState s = TestGames.sol();

    private Bodies.Body target(String name) {
        Bodies.Body body = Bodies.find(s.starSystem, name);
        s.selectedTarget = s.starSystem.describe(body.planet());
        s.ship.position.set(body.position()).add(body.radius() + 5f, 0f, 0f);
        return body;
    }

    private void survey(String name) {
        target(name);
        double seconds = SurveyScan.surveySeconds(s, s.discoveries) + 0.3;
        for (double t = 0.0; t < seconds; t += 0.1) s.discoveries.update(s, true, 0.1);
        target(name);
    }

    private PlayerStructure built(String body, StructureType type) {
        survey(body);
        assertTrue(Outposts.place(s, type).startsWith("PLACED PROTO"), s.statusMsg);
        PlayerStructure ps = Outposts.on(s, "SOL", body, type);
        assertNotNull(ps);
        ps.proto = false;
        return ps;
    }

    @Test
    void anOutpostNeedsATargetedBody() {
        s.selectedTarget = null;

        assertEquals("TARGET A PLANET OR MOON TO BUILD A " + StructureType.SURFACE_MINE.displayName + " ON IT",
            Outposts.place(s, StructureType.SURFACE_MINE));
    }

    @Test
    void anOutpostNeedsASurveyFirst() {
        target("MARS");

        assertEquals("SURVEY MARS FIRST (HOLD V)", Outposts.place(s, StructureType.SURFACE_MINE));
    }

    @Test
    void aHarvesterNeedsAGiantAndAMineNeedsGround() {
        survey("MARS");
        assertEquals("A GAS HARVESTER NEEDS A GAS OR ICE GIANT", Outposts.place(s, StructureType.GAS_HARVESTER));

        survey("JUPITER");
        assertEquals("A SURFACE MINE NEEDS SOLID GROUND, NOT A GIANT", Outposts.place(s, StructureType.SURFACE_MINE));
    }

    @Test
    void anOutpostMustBeBuiltUpClose() {
        survey("MARS");
        Bodies.Body mars = Bodies.find(s.starSystem, "MARS");
        s.ship.position.set(mars.position()).add(mars.radius() + (float) Outposts.BUILD_RANGE + 20f, 0f, 0f);

        assertTrue(Outposts.place(s, StructureType.SURFACE_MINE).startsWith("FLY WITHIN"));
    }

    @Test
    void aMineYieldsTheBodysOresIncludingWhatTheSurveyFound() {
        PlayerStructure mine = built("MARS", StructureType.SURFACE_MINE);

        assertEquals("MARS", mine.body);
        assertTrue(mine.yields.keySet().stream().anyMatch(id -> id.contains("WOLFRAMITE")), mine.yields.toString());
        target("MARS");
        assertEquals("MARS ALREADY HAS A " + StructureType.SURFACE_MINE.displayName,
            Outposts.place(s, StructureType.SURFACE_MINE));
    }

    @Test
    void aHarvesterYieldsItsGiantsGood() {
        PlayerStructure harvester = built("JUPITER", StructureType.GAS_HARVESTER);

        assertEquals(java.util.Map.of("METALLIC_HYDROGEN", 1), harvester.yields);
    }

    @Test
    void anOutpostProducesAtItsRateForItsBodysPurity() {
        PlayerStructure mine = built("MARS", StructureType.SURFACE_MINE);
        BodyRules.Outpost rules = Outposts.rules(StructureType.SURFACE_MINE);

        Outposts.produce(s, mine, 60.0);

        assertTrue(mine.yieldFactor < 1.0, "core Mars ore is poor: " + mine.yieldFactor);
        assertEquals((int) (rules.perMinute() * mine.yieldFactor), Outposts.stored(mine));
        assertTrue(Outposts.status(mine).startsWith("STATUS: MINING MARS"));
    }

    @Test
    void anOutpostStopsWhenItsStoreIsFull() {
        PlayerStructure harvester = built("JUPITER", StructureType.GAS_HARVESTER);
        BodyRules.Outpost rules = Outposts.rules(StructureType.GAS_HARVESTER);
        double minutes = rules.store() / (rules.perMinute() * harvester.yieldFactor) + 5.0;

        Outposts.produce(s, harvester, minutes * 60.0);
        Outposts.produce(s, harvester, 600.0);

        assertEquals(rules.store(), Outposts.stored(harvester));
        assertTrue(Outposts.status(harvester).startsWith("STATUS: STORE FULL"));
    }

    @Test
    void anUnfinishedOutpostMakesNothingAndFinishingItIsNews() {
        survey("MARS");
        Outposts.place(s, StructureType.SURFACE_MINE);
        PlayerStructure mine = Outposts.on(s, "SOL", "MARS", StructureType.SURFACE_MINE);

        s.outposts.update(s, 60.0);
        assertEquals(0, Outposts.stored(mine));

        mine.proto = false;
        s.outposts.update(s, 0.1);
        assertTrue(s.statusMsg.endsWith("IS ONLINE"), s.statusMsg);
    }

    @Test
    void anOutpostRidesOnItsBody() {
        PlayerStructure mine = built("MARS", StructureType.SURFACE_MINE);
        Bodies.Body mars = Bodies.find(s.starSystem, "MARS");
        mars.position().add(50f, 0f, 0f);

        s.outposts.update(s, 0.1);

        assertEquals(mars.radius() * Outposts.SURFACE, mine.position.distance(mars.position()), 1e-3);
    }
}
