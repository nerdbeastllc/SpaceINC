package spaceinc.config;

import spaceinc.game.GameState;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;
import spaceinc.world.StarSystemConfig;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** config/wells.yaml, as the game reads it. */
class WellConfigLoaderTest {
    private final WellRules rules = WellRules.get();

    @Test
    void theCoreCountsAsOneWellAndFourAreLiving() {
        assertEquals(9, rules.wells().size());
        assertEquals(1, rules.wells().stream().filter(w -> w.kind() == WellRules.Kind.CORE).count());
        assertEquals(4, rules.wells().stream().filter(WellRules.Well::isLiving).count());
        assertEquals(WellRules.Kind.CORE, rules.in("SOL").kind());
        assertNull(rules.in("VEGA"));
    }

    @Test
    void aGateIsBuiltFromWellGlassAtRankFive() {
        assertEquals(5, rules.gate().rank());
        assertEquals(60, rules.gate().parts().get("ORE_WELL_GLASS"));
        assertEquals(rules.gate().parts(), StructureType.JUMP_GATE.cost);
        assertTrue(rules.gate().living().standing().get("SCAVENGERS") < 0);
    }

    @Test
    void livingWellsHaveTheLargestFields() {
        assertTrue(rules.glass().units().get(WellRules.Kind.LIVING) > rules.glass().units().get(WellRules.Kind.EMPTY));
    }

    /** A well inside a planet's orbit or among the core gates would be run into. */
    @Test
    void everyWellLiesBeyondItsSystemsPlanetsAndGates() {
        float clearance = StarSystemConfig.jumpGateStyle().radius();
        for (WellRules.Well well : rules.wells()) {
            GameState s = TestGames.in(well.system());
            float r = well.position().length();
            for (StarSystem.Planet p : s.starSystem.planets) assertTrue(r > p.orbitRadius + clearance, well.system() + " " + p.name);
            for (StarSystem.JumpGate g : s.starSystem.jumpGates) {
                assertTrue(g.position.distance(well.position()) > 3 * clearance, well.system() + " gate to " + g.targetSystemId);
            }
        }
    }
}
