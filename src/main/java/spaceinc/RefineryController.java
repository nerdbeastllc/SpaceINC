package spaceinc;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Simulates active station refinery pipelines (INPUT -> REFINERY -> OUTPUT).
 */
public final class RefineryController {
    private static final float CYCLE_SECONDS = 20.0f;

    private RefineryController() {}

    public static int countAvailableOre(ShipInventory hangar, MineralRegistry.OreType filter) {
        if (hangar == null) return 0;
        int total = 0;
        for (ShipInventory.CargoItem item : hangar.items) {
            if (!"ORE".equals(item.kind) || item.count <= 0) continue;
            MineralRegistry.OreType ore = oreFromItemId(item.id);
            if (ore != null && (filter == null || ore == filter)) total += item.count;
        }
        return total;
    }

    public static List<MineralRegistry.OreType> getAvailableOres(ShipInventory hangar) {
        Set<MineralRegistry.OreType> found = EnumSet.noneOf(MineralRegistry.OreType.class);
        if (hangar != null) {
            for (ShipInventory.CargoItem item : hangar.items) {
                addOreIfPresent(found, item);
            }
        }
        return new ArrayList<>(found);
    }

    private static void addOreIfPresent(Set<MineralRegistry.OreType> found, ShipInventory.CargoItem item) {
        if (!"ORE".equals(item.kind) || item.count <= 0) return;
        MineralRegistry.OreType ore = oreFromItemId(item.id);
        if (ore != null) found.add(ore);
    }

    public static void updateRefineries(GameState s, float dt) {
        for (Map.Entry<String, RefineryGraph> entry : s.stationRefineries.entrySet()) {
            RefineryGraph graph = entry.getValue();
            if (!graph.running) continue;
            ShipInventory hangar = s.stationHangars.get(entry.getKey());
            if (hangar != null) stepGraph(graph, hangar, dt);
        }
    }

    private static void stepGraph(RefineryGraph graph, ShipInventory hangar, float dt) {
        for (RefineryNode node : graph.nodes) {
            if (node.kind == RefineryNodeKind.REFINERY) {
                stepRefineryNode(graph, node, hangar, dt);
            }
        }
    }

    private static void stepRefineryNode(RefineryGraph graph, RefineryNode refinery, ShipInventory hangar, float dt) {
        RefineryNode input = findConnectedUpstream(graph, refinery.id, RefineryNodeKind.INPUT);
        RefineryNode output = findConnectedDownstream(graph, refinery.id, RefineryNodeKind.OUTPUT);
        if (input == null || output == null) return;

        if (refinery.processingOre == null) {
            refinery.processingOre = pullOreFromHangar(hangar, input.filterOre);
            refinery.progress = 0f;
            if (refinery.processingOre == null) return;
        }

        refinery.progress = Math.min(1.0f, refinery.progress + dt / CYCLE_SECONDS);
        if (refinery.progress >= 1.0f && depositRefinedElements(graph, refinery.processingOre, hangar)) {
            refinery.processingOre = null;
            refinery.progress = 0f;
        }
    }

    private static RefineryNode findConnectedUpstream(RefineryGraph graph, int toId, RefineryNodeKind kind) {
        for (RefineryGraph.Wire w : graph.wires) {
            if (w.toNodeId != toId) continue;
            RefineryNode n = graph.findNode(w.fromNodeId);
            if (n != null && n.kind == kind) return n;
        }
        return null;
    }

    private static RefineryNode findConnectedDownstream(RefineryGraph graph, int fromId, RefineryNodeKind kind) {
        for (RefineryGraph.Wire w : graph.wires) {
            if (w.fromNodeId != fromId) continue;
            RefineryNode n = graph.findNode(w.toNodeId);
            if (n != null && n.kind == kind) return n;
        }
        return null;
    }

    private static MineralRegistry.OreType pullOreFromHangar(ShipInventory hangar, MineralRegistry.OreType filter) {
        for (ShipInventory.CargoItem item : hangar.items) {
            if (!"ORE".equals(item.kind)) continue;
            MineralRegistry.OreType ore = oreFromItemId(item.id);
            if (ore == null) continue;
            if (filter != null && ore != filter) continue;
            hangar.removeUnits(item, 1);
            return ore;
        }
        return null;
    }

    private static boolean depositRefinedElements(RefineryGraph graph, MineralRegistry.OreType ore, ShipInventory hangar) {
        int yield = graph.getYieldPerElement();
        for (MineralRegistry.Element el : ore.elements) {
            ShipInventory.ItemSpec spec = elementToSpec(el);
            if (!hangar.canFit(yield * spec.unitMassKg, yield * spec.unitVolumeM3)) return false;
            if (!hangar.addOrStack(spec, yield)) return false;
        }
        return true;
    }

    private static ShipInventory.ItemSpec elementToSpec(MineralRegistry.Element el) {
        return new ShipInventory.ItemSpec(
            "EL_" + el.symbol, "REFINED " + el.fullName.toUpperCase(), el.symbol, "ELEMENT", true, 2.00, 0.25);
    }

    private static MineralRegistry.OreType oreFromItemId(String id) {
        if ("ORE_HEM".equals(id)) return MineralRegistry.OreType.HEMATITE;
        if ("ORE_CHA".equals(id)) return MineralRegistry.OreType.CHALCOPYRITE;
        if ("ORE_SPO".equals(id)) return MineralRegistry.OreType.SPODUMENE;
        if (!id.startsWith("ORE_")) return null;
        try {
            return MineralRegistry.OreType.valueOf(id.substring(4));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
