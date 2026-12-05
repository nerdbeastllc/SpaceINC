package spaceinc.save;

import spaceinc.proto.SaveGame;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.wells.GlassField;
import spaceinc.wells.Wells;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Wells, well-glass fields and company gates through a save and back. */
class WellSavesTest {
    @Test
    void wellsComeBackAsTheyWere() {
        Wells.Saved saved = new Wells.Saved(List.of("PROXIMA", "RIGEL"), 10, Map.of("RIGEL", new GlassField.Saved(12, 45.5)));

        SaveGame save = SaveGame.newBuilder().setWells(WellSaves.toProto(saved)).build();

        assertEquals(saved, WellSaves.fromProto(save));
    }

    @Test
    void anOlderSaveHasNoWells() {
        assertEquals(Wells.Saved.NONE, WellSaves.fromProto(SaveGame.getDefaultInstance()));
    }

    @Test
    void aGateKeepsItsFarEnd() {
        PlayerStructure gate = new PlayerStructure("PSTRUCT_4", "PROXIMA", StructureType.JUMP_GATE, new Vector3f(1f, 0f, 2f));
        gate.gateTo = "ALDEBARAN";

        assertEquals("ALDEBARAN", SaveStructureHelper.fromStructureProto(SaveStructureHelper.toStructureProto(gate)).gateTo);
    }

    @Test
    void anythingElseHasNone() {
        PlayerStructure depot = new PlayerStructure("PSTRUCT_5", "SOL", StructureType.STORAGE_DEPOT, new Vector3f());

        assertNull(SaveStructureHelper.fromStructureProto(SaveStructureHelper.toStructureProto(depot)).gateTo);
    }
}
