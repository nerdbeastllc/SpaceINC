package spaceinc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ThreadLocalRandom;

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
            MineralRegistry.OreType ore = MineralRegistry.oreForItem(item.id);
            if (ore != null && (filter == null || ore == filter)) total += item.count;
        }
        return total;
    }

    public static List<MineralRegistry.OreType> getAvailableOres(ShipInventory hangar) {
        Set<MineralRegistry.OreType> found = new TreeSet<>();
        if (hangar != null) {
            for (ShipInventory.CargoItem item : hangar.items) {
                addOreIfPresent(found, item);
            }
        }
        return new ArrayList<>(found);
    }

    private static void addOreIfPresent(Set<MineralRegistry.OreType> found, ShipInventory.CargoItem item) {
        if (!"ORE".equals(item.kind) || item.count <= 0) return;
        MineralRegistry.OreType ore = MineralRegistry.oreForItem(item.id);
        if (ore != null) found.add(ore);
    }

    /** One station's refinery during one frame. */
    private record Station(GameState game, String ownerId, RefineryGraph graph, ShipInventory hangar, float dt) {}

    public static void updateRefineries(GameState s, float dt) {
        for (Map.Entry<String, RefineryGraph> entry : s.stationRefineries.entrySet()) {
            RefineryGraph graph = entry.getValue();
            if (!graph.running) continue;
            ShipInventory hangar = findHangar(s, entry.getKey());
            if (hangar != null) stepGraph(new Station(s, entry.getKey(), graph, hangar, dt));
        }
    }

    private static ShipInventory findHangar(GameState s, String id) {
        ShipInventory inv = s.stationHangars.get(id);
        if (inv != null) return inv;
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.id.equals(id) && !ps.proto) return ps.inventory;
        }
        return null;
    }

    private static void stepGraph(Station station) {
        for (RefineryNode node : station.graph().nodes) {
            if (node.kind == RefineryNodeKind.REFINERY) {
                stepRefineryNode(station, node);
            }
        }
    }

    private static void stepRefineryNode(Station station, RefineryNode refinery) {
        RefineryNode input = findConnectedUpstream(station.graph(), refinery.id, RefineryNodeKind.INPUT);
        RefineryNode output = findConnectedDownstream(station.graph(), refinery.id, RefineryNodeKind.OUTPUT);
        if (input == null || output == null) return;
        if (refinery.processingOre == null && !startOre(station, refinery, input.filterOre)) return;

        refinery.progress = Math.min(1.0f, refinery.progress + station.dt() / CYCLE_SECONDS);
        if (refinery.progress >= 1.0f && depositRefinedElements(station, refinery.processingOre)) {
            refinery.processingOre = null;
            refinery.progress = 0f;
        }
    }

    /** Takes the next ore and charges the refining fee (free at player structures); false when no ore or credits. */
    private static boolean startOre(Station station, RefineryNode refinery, MineralRegistry.OreType filter) {
        GameState game = station.game();
        int fee = isPlayerStructure(game, station.ownerId()) ? 0 : ItemCatalog.get().economy.refining().feePerOre();
        if (game.credits < fee) return false;
        refinery.processingOre = pullOreFromHangar(station.hangar(), filter);
        refinery.progress = 0f;
        if (refinery.processingOre == null) return false;
        game.credits -= fee;
        return true;
    }

    private static boolean isPlayerStructure(GameState s, String id) {
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.id.equals(id)) return true;
        }
        return false;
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

    /**
     * Takes one unit of the filtered ore from the hangar or, with no filter, of an ore
     * picked at random from the kinds there. Returns null if there is none to take.
     */
    private static MineralRegistry.OreType pullOreFromHangar(ShipInventory hangar, MineralRegistry.OreType filter) {
        MineralRegistry.OreType wanted = (filter != null) ? filter : randomOre(hangar);
        if (wanted == null) return null;
        for (ShipInventory.CargoItem item : hangar.items) {
            if (!"ORE".equals(item.kind) || MineralRegistry.oreForItem(item.id) != wanted) continue;
            hangar.removeUnits(item, 1);
            return wanted;
        }
        return null;
    }

    /** Every kind is as likely as any other, however much of it there is. */
    private static MineralRegistry.OreType randomOre(ShipInventory hangar) {
        List<MineralRegistry.OreType> kinds = getAvailableOres(hangar);
        return kinds.isEmpty() ? null : kinds.get(ThreadLocalRandom.current().nextInt(kinds.size()));
    }

    private static boolean depositRefinedElements(Station station, MineralRegistry.OreType ore) {
        ShipInventory hangar = station.hangar();
        for (MineralRegistry.Element el : ore.elements) {
            ShipInventory.ItemSpec spec = el.item;
            int yield = station.graph().getYield(el.rarity);
            if (!hangar.canFit(yield * spec.unitMassKg, yield * spec.unitVolumeM3)) return false;
            if (!hangar.addOrStack(spec, yield)) return false;
        }
        return true;
    }
}
