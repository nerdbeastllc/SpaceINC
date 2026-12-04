package spaceinc.structures;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.BlueprintSpec;
import spaceinc.items.ShipInventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Simulates active Factory Station and Orbital Factory manufacturing graphs.
 */
public final class FactoryController {
    private FactoryController() {}

    public static List<ShipInventory.ItemSpec> getAvailableMaterials(ShipInventory hangar) {
        Map<String, ShipInventory.ItemSpec> found = new LinkedHashMap<>();
        if (hangar != null) {
            for (ShipInventory.CargoItem item : hangar.items) {
                if (item.count > 0 && isFactoryMaterial(item.kind)) {
                    found.putIfAbsent(item.id, item.spec);
                }
            }
        }
        return new ArrayList<>(found.values());
    }

    private static boolean isFactoryMaterial(String kind) {
        return "ELEMENT".equals(kind) || "SUBCOMPONENT".equals(kind);
    }

    public static List<BlueprintSpec> getAvailableBlueprints(GameState s, ShipInventory hangar) {
        Map<String, BlueprintSpec> found = new LinkedHashMap<>();
        collectBlueprints(s.ship.inventory, found);
        collectBlueprints(hangar, found);
        return new ArrayList<>(found.values());
    }

    private static void collectBlueprints(ShipInventory inv, Map<String, BlueprintSpec> out) {
        if (inv == null) return;
        for (ShipInventory.CargoItem item : inv.items) {
            if (item.count <= 0) continue;
            BlueprintSpec bp = ItemCatalog.get().blueprints.get(item.id);
            if (bp != null) out.putIfAbsent(bp.blueprintItem().id, bp);
        }
    }

    public static void updateFactories(GameState s, float dt) {
        for (Map.Entry<String, FactoryGraph> entry : s.stationFactories.entrySet()) {
            FactoryGraph graph = entry.getValue();
            ShipInventory hangar = findFactoryHangar(s, entry.getKey());
            if (graph.running && hangar != null) {
                stepGraph(graph, hangar, dt);
            }
        }
    }

    static ShipInventory findFactoryHangar(GameState s, String id) {
        ShipInventory inv = s.stationHangars.get(id);
        if (inv != null) return inv;
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.id.equals(id) && ps.isWorking()) return ps.inventory;
        }
        return null;
    }

    private static void stepGraph(FactoryGraph g, ShipInventory hangar, float dt) {
        for (FactoryNode node : g.nodes) {
            if (node.kind != FactoryNodeKind.ASSEMBLER) continue;
            BlueprintSpec bp = liveBlueprint(g, node);
            if (bp == null) {
                node.activeJob = false;
                node.progress = 0f;
                continue;
            }
            if (!node.activeJob) tryStartJob(g, node, bp, hangar);
            if (node.activeJob && advanceJob(node, bp, hangar, dt)) g.jobsDone++;
        }
    }

    /**
     * The blueprint an assembler works from, or null if it can't make anything: not an
     * assembler, no known blueprint, or nothing wired to take what it makes.
     */
    static BlueprintSpec liveBlueprint(FactoryGraph g, FactoryNode node) {
        if (node.kind != FactoryNodeKind.ASSEMBLER || node.blueprintId == null) return null;
        BlueprintSpec bp = ItemCatalog.get().blueprints.get(node.blueprintId);
        return (bp != null && hasOutputConnection(g, node.id)) ? bp : null;
    }

    private static void tryStartJob(FactoryGraph g, FactoryNode asm, BlueprintSpec bp, ShipInventory hangar) {
        List<FactoryNode> inputs = connectedInputs(g, asm.id);
        if (!canSupplyBlueprint(inputs, bp, hangar)) return;
        for (BlueprintSpec.Ingredient ing : bp.inputs()) {
            removeItemUnits(hangar, ing.item().id, ing.count());
        }
        asm.activeJob = true;
        asm.progress = 0f;
    }

    /** @return true if the job finished and its output went into the hangar */
    private static boolean advanceJob(FactoryNode asm, BlueprintSpec bp, ShipInventory hangar, float dt) {
        asm.progress += dt / Math.max(0.5f, bp.buildTimeSec());
        if (asm.progress < 1.0f) return false;
        if (hangar.addOrStack(bp.outputItem(), bp.outputCount())) {
            asm.activeJob = false;
            asm.progress = 0f;
            return true;
        }
        asm.progress = 1.0f;
        return false;
    }

    private static boolean hasOutputConnection(FactoryGraph g, int asmId) {
        for (FactoryGraph.Wire w : g.wires) {
            if (w.fromNodeId != asmId) continue;
            FactoryNode to = g.findNode(w.toNodeId);
            if (to != null && to.kind == FactoryNodeKind.OUTPUT) return true;
        }
        return false;
    }

    static List<FactoryNode> connectedInputs(FactoryGraph g, int asmId) {
        List<FactoryNode> list = new ArrayList<>();
        for (FactoryGraph.Wire w : g.wires) {
            if (w.toNodeId != asmId) continue;
            FactoryNode from = g.findNode(w.fromNodeId);
            if (from != null && from.kind == FactoryNodeKind.INPUT) list.add(from);
        }
        return list;
    }

    private static boolean canSupplyBlueprint(List<FactoryNode> inputs, BlueprintSpec bp, ShipInventory hangar) {
        Map<String, Integer> counts = itemCounts(hangar);
        for (BlueprintSpec.Ingredient ing : bp.inputs()) {
            String reqId = ing.item().id;
            if (!isWired(inputs, reqId) || counts.getOrDefault(reqId, 0) < ing.count()) return false;
        }
        return true;
    }

    /** True if one of these input nodes lets the item through: its own filter, or "any material". */
    static boolean isWired(List<FactoryNode> inputs, String itemId) {
        return inputs.stream().anyMatch(n -> n.filterItemId == null || itemId.equals(n.filterItemId));
    }

    private static Map<String, Integer> itemCounts(ShipInventory inv) {
        Map<String, Integer> map = new HashMap<>();
        for (ShipInventory.CargoItem item : inv.items) {
            map.merge(item.id, item.count, Integer::sum);
        }
        return map;
    }

    public static void removeItemUnits(ShipInventory inv, String itemId, int qty) {
        int left = qty;
        for (ShipInventory.CargoItem item : new ArrayList<>(inv.items)) {
            if (!item.id.equals(itemId) || left <= 0) continue;
            int take = Math.min(left, item.count);
            inv.removeUnits(item, take);
            left -= take;
        }
    }
}
