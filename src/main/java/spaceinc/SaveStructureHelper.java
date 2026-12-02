package spaceinc;

import org.joml.Vector3f;
import spaceinc.proto.FactoryGraphState;
import spaceinc.proto.FactoryNodeState;
import spaceinc.proto.FactoryWireState;
import spaceinc.proto.PlayerStructureState;

import java.util.Map;

/**
 * Protobuf serialization helpers for FactoryGraphs and PlayerStructures.
 */
final class SaveStructureHelper {
    private SaveStructureHelper() {}

    static FactoryGraphState toFactoryProto(FactoryGraph g) {
        FactoryGraphState.Builder b = FactoryGraphState.newBuilder()
            .setRunning(g.running)
            .setNextNodeId(g.nextNodeId)
            .setBufferJobs(g.bufferJobs);
        for (FactoryNode n : g.nodes) b.addNodes(toNodeProto(n));
        for (FactoryGraph.Wire w : g.wires) {
            b.addWires(FactoryWireState.newBuilder()
                .setFromNodeId(w.fromNodeId).setToNodeId(w.toNodeId).setToPort(w.toPort).build());
        }
        return b.build();
    }

    private static FactoryNodeState toNodeProto(FactoryNode n) {
        FactoryNodeState.Builder b = FactoryNodeState.newBuilder()
            .setId(n.id).setKind(n.kind.name()).setX(n.x).setY(n.y)
            .setProgress(n.progress).setActiveJob(n.activeJob);
        if (n.filterItemId != null) b.setFilterItemId(n.filterItemId);
        if (n.blueprintId != null) b.setBlueprintId(n.blueprintId);
        return b.build();
    }

    static FactoryGraph fromFactoryProto(FactoryGraphState gs) {
        FactoryGraph g = new FactoryGraph();
        g.running = gs.getRunning();
        g.nextNodeId = Math.max(1, gs.getNextNodeId());
        g.bufferJobs = Math.max(0, gs.getBufferJobs());
        for (FactoryNodeState ns : gs.getNodesList()) g.nodes.add(fromNodeProto(ns));
        for (FactoryWireState ws : gs.getWiresList()) {
            g.wires.add(new FactoryGraph.Wire(ws.getFromNodeId(), ws.getToNodeId(), ws.getToPort()));
        }
        return g;
    }

    private static FactoryNode fromNodeProto(FactoryNodeState ns) {
        FactoryNodeKind kind = FactoryNodeKind.valueOf(ns.getKind().isEmpty() ? "ASSEMBLER" : ns.getKind());
        FactoryNode n = new FactoryNode(Math.max(1, ns.getId()), kind, ns.getX(), ns.getY());
        if (!ns.getFilterItemId().isEmpty()) n.filterItemId = ns.getFilterItemId();
        if (!ns.getBlueprintId().isEmpty()) n.blueprintId = ns.getBlueprintId();
        n.progress = ns.getProgress();
        n.activeJob = ns.getActiveJob();
        return n;
    }

    static PlayerStructureState toStructureProto(PlayerStructure ps) {
        PlayerStructureState.Builder b = PlayerStructureState.newBuilder()
            .setId(ps.id).setSystemId(ps.systemId).setType(ps.type.name())
            .setX(ps.position.x).setY(ps.position.y).setZ(ps.position.z)
            .setProto(ps.proto)
            .setInventory(SaveManager.buildInventoryProto(ps.inventory.items));
        b.putAllDelivered(ps.delivered);
        return b.build();
    }

    static PlayerStructure fromStructureProto(PlayerStructureState ss) {
        StructureType type = StructureType.valueOf(ss.getType());
        PlayerStructure ps = new PlayerStructure(
            ss.getId(), ss.getSystemId(), type, new Vector3f(ss.getX(), ss.getY(), ss.getZ()));
        ps.proto = ss.getProto();
        for (Map.Entry<String, Integer> e : ss.getDeliveredMap().entrySet()) {
            ps.delivered.put(e.getKey(), Math.max(0, e.getValue()));
        }
        if (ss.hasInventory()) {
            ps.inventory.items.addAll(SaveManager.parseItems(ss.getInventory()));
        }
        return ps;
    }
}
