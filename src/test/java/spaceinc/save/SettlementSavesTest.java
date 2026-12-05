package spaceinc.save;

import spaceinc.config.SettlementRules;
import spaceinc.proto.PlayerStructureState;
import spaceinc.proto.SaveGame;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.Settlement;
import spaceinc.structures.Settlements;
import spaceinc.structures.StructureType;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** A settlement's people and colonists on their way, through a save and back. */
class SettlementSavesTest {
    @Test
    void aSettlementComesBackAsItWas() {
        PlayerStructure ps = new PlayerStructure("PSTRUCT_9", "TAU_CETI", StructureType.SETTLEMENT, new Vector3f(1f, 0f, 2f));
        ps.proto = false;
        ps.body = "TAU CETI F";
        Settlement people = new Settlement("HOLDFAST", true);
        people.restore(SettlementRules.Level.COLONY, 72.5, 900.0, 7200.0, 4);
        people.timeNeeds(100.0);
        ps.settlement = people;

        PlayerStructure back = SaveStructureHelper.fromStructureProto(SaveStructureHelper.toStructureProto(ps));

        Settlement loaded = back.settlement;
        assertEquals("HOLDFAST", loaded.name);
        assertEquals(true, loaded.habitable);
        assertEquals(SettlementRules.Level.COLONY, loaded.level);
        assertEquals(72.5, loaded.mood, 1e-9);
        assertEquals(900.0, loaded.contentSince, 1e-9);
        assertEquals(7200.0, loaded.nextHourAt, 1e-9);
        assertEquals(4, loaded.hitsSeen);
        assertEquals(people.dueAt, loaded.dueAt);
    }

    @Test
    void anOutpostHasNoPeople() {
        PlayerStructure ps = new PlayerStructure("PSTRUCT_1", "SOL", StructureType.SURFACE_MINE, new Vector3f());

        PlayerStructureState saved = SaveStructureHelper.toStructureProto(ps);

        assertNull(SaveStructureHelper.fromStructureProto(saved).settlement);
    }

    @Test
    void colonistsOnTheirWayAreKept() {
        Settlements settlements = new Settlements();
        Settlements.Landing landing = new Settlements.Landing("VEGA", "VEGA II", 1.25f, 4321.0);
        settlements.restore(List.of(landing));
        SaveGame.Builder b = SaveGame.newBuilder();

        SettlementSaves.addLandings(b, settlements);

        assertEquals(List.of(landing), SettlementSaves.landings(b.build()));
    }
}
