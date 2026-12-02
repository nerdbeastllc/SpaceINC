package spaceinc.save;

import spaceinc.structures.FactoryGraph;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import spaceinc.proto.FactoryGraphState;
import spaceinc.proto.PlayerStructureState;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class SaveStructureHelperTest {
    @Test
    void aFactoryKeepsItsNodesAndWiredPorts() {
        FactoryGraph g = FactoryGraph.createDefault();
        g.running = false;
        g.nodes.get(1).filterItemId = "EL_C";

        FactoryGraph back = SaveStructureHelper.fromFactoryProto(SaveStructureHelper.toFactoryProto(g));

        assertEquals(PersistenceSavedPart.factory(g), PersistenceSavedPart.factory(back));
        assertEquals(List.of(0, 1, 0), back.wires.stream().map(w -> w.toPort).toList());
    }

    @Test
    void anUnsetFilterAndBlueprintAreNotWritten() {
        FactoryGraphState saved = SaveStructureHelper.toFactoryProto(FactoryGraph.createDefault());

        assertFalse(saved.getNodesList().stream()
            .anyMatch(n -> !n.getFilterItemId().isEmpty() || !n.getBlueprintId().isEmpty()));
    }

    @Test
    void aStructureUnderConstructionKeepsWhatHasBeenDelivered() {
        PlayerStructure ps = new PlayerStructure("PSTRUCT_7", "SIRIUS", StructureType.SHIELD_ARRAY,
            new Vector3f(1f, 2f, 3f));
        ps.deliver("SUB_SHIELD_COIL", 10);
        ps.inventory.items.add(PersistenceSavedGame.stack("EL_O", 2, 1, 1));

        PlayerStructureState saved = SaveStructureHelper.toStructureProto(ps);
        PlayerStructure back = SaveStructureHelper.fromStructureProto(saved);

        assertEquals(Map.of("SUB_SHIELD_COIL", 10), saved.getDeliveredMap());
        assertEquals(PersistenceSavedPart.structure(ps), PersistenceSavedPart.structure(back));
    }
}
