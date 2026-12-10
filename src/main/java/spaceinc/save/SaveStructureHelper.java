package spaceinc.save;

import spaceinc.config.ItemCatalog;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.structures.FactoryGraph;
import spaceinc.structures.FactoryNode;
import spaceinc.structures.FactoryNodeKind;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;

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
        b.setHullDamage((float) ps.hitpoints.hullDamage()).setShieldDamage((float) ps.hitpoints.shieldDamage())
            .setOffline(ps.offline).putAllRepairRemaining(ps.repairRemaining);
        if (ps.body != null) {
            b.setBody(ps.body).setBodyAngle(ps.bodyAngle).putAllYields(ps.yields).setYieldFactor((float) ps.yieldFactor).setProduced(ps.produced).setMade(ps.made);
        }
        SettlementSaves.add(b, ps);
        if (ps.gateTo != null) b.setGateTo(ps.gateTo);
        for (int i = 0; i < ps.guns.slotCount(ModSlotType.WEAPON); i++) {
            ModSpec gun = ps.guns.get(ModSlotType.WEAPON, i);
            b.addGuns(gun == null ? "" : gun.item().id);
        }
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
        restoreCombat(ss, ps);
        restoreOutpost(ss, ps);
        SettlementSaves.restore(ss, ps);
        ps.gateTo = ss.getGateTo().isEmpty() ? null : ss.getGateTo();
        return ps;
    }

    /** An outpost's body, place on it and output; an item config no longer defines is dropped. */
    private static void restoreOutpost(PlayerStructureState ss, PlayerStructure ps) {
        if (ss.getBody().isEmpty()) return;
        ps.body = ss.getBody();
        ps.bodyAngle = ss.getBodyAngle();
        ss.getYieldsMap().forEach((id, share) -> {
            if (share > 0 && ItemCatalog.get().items.containsKey(id)) ps.yields.put(id, share);
        });
        ps.yieldFactor = ss.getYieldFactor() > 0f ? ss.getYieldFactor() : 1.0;
        ps.produced = Math.max(0.0, ss.getProduced());
        ps.made = Math.max(0L, ss.getMade());
    }

    /** Its damage, repair and guns; a gun config no longer defines is dropped. */
    private static void restoreCombat(PlayerStructureState ss, PlayerStructure ps) {
        ps.hitpoints.restore(ss.getShieldDamage(), ss.getHullDamage());
        ps.hitpoints.clampTo(ps.capacity());
        ps.offline = ss.getOffline() && !ps.proto;
        ss.getRepairRemainingMap().forEach((id, left) -> {
            if (left > 0) ps.repairRemaining.put(id, left);
        });
        for (int i = 0; i < ss.getGunsCount(); i++) {
            ModSpec gun = ItemCatalog.get().mods.get(ss.getGuns(i));
            if (gun != null) ps.guns.fit(ModSlotType.WEAPON, i, gun);
        }
    }
}
