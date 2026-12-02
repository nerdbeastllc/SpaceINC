package spaceinc.combat.threat;

import spaceinc.config.ThreatRules;
import spaceinc.game.GameState;
import spaceinc.structures.FactoryGraph;
import spaceinc.structures.FactoryNodeKind;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SystemHeatTest {
    private final GameState s = TestGames.sol();
    private final SystemHeat heat = s.combat.heat;

    private PlayerStructure build(StructureType type, boolean finished) {
        PlayerStructure ps = new PlayerStructure("P" + s.playerStructures.size(), "SOL", type, new Vector3f());
        ps.proto = !finished;
        s.playerStructures.add(ps);
        return ps;
    }

    @Test
    void heatStaysBetweenNothingAndAHundred() {
        heat.add("SOL", 250.0);
        assertEquals(SystemHeat.MAX, heat.of("SOL"));

        heat.add("SOL", -500.0);
        assertEquals(0.0, heat.of("SOL"));
    }

    @Test
    void itCoolsByTheHourTowardNothing() {
        heat.add("SOL", 30.0);

        heat.update(s, 3600.0);

        assertEquals(30.0 - ThreatRules.get().heat().decayPerHour(), heat.of("SOL"), 1e-9);
    }

    @Test
    void finishedStructuresHoldItAboveAFloor() {
        build(StructureType.PLAYER_STATION, true);
        build(StructureType.STORAGE_DEPOT, true);
        build(StructureType.ORBITAL_FACTORY, false);
        build(StructureType.WEAPON_BATTERY, true);

        heat.update(s, 1.0);

        assertEquals(15.0, heat.of("SOL"), 1e-9);
        heat.update(s, 10 * 3600.0);
        assertEquals(15.0, heat.of("SOL"), 1e-9);
    }

    @Test
    void theFloorIsCapped() {
        for (int i = 0; i < 10; i++) build(StructureType.PLAYER_STATION, true);

        assertEquals(ThreatRules.get().heat().floorCap(), SystemHeat.floor(s, "SOL"));
    }

    @Test
    void aKillCoolsTheSystemButNotBelowTheFloor() {
        build(StructureType.PLAYER_STATION, true);
        heat.add("SOL", 20.0);

        heat.cool(s, "SOL", 3.0);
        assertEquals(17.0, heat.of("SOL"), 1e-9);

        heat.cool(s, "SOL", 30.0);
        assertEquals(10.0, heat.of("SOL"), 1e-9);
    }

    @Test
    void aWorkingFactoryWarmsItsSystem() {
        PlayerStructure factory = build(StructureType.ORBITAL_FACTORY, true);
        FactoryGraph graph = s.getFactoryFor(factory.id);
        graph.running = true;
        graph.nodes.stream().filter(n -> n.kind == FactoryNodeKind.ASSEMBLER).findFirst()
            .orElseThrow().activeJob = true;

        heat.update(s, 60.0);

        double expected = 8.0 + ThreatRules.get().heat().gains().factoryPerMinute();
        assertTrue(heat.of("SOL") > 8.0 && heat.of("SOL") <= expected + 1e-9, "heat " + heat.of("SOL"));
    }

    @Test
    void heatIsRestoredFromASave() {
        heat.restore(Map.of("VEGA", 33.0, "SOL", 140.0));

        assertEquals(33.0, heat.of("VEGA"));
        assertEquals(SystemHeat.MAX, heat.of("SOL"));
    }
}
