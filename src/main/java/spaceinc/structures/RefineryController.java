package spaceinc.structures;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.items.RefineryModSpec;
import spaceinc.items.ShipInventory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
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
            if (ps.id.equals(id) && ps.isWorking()) return ps.inventory;
        }
        return null;
    }

    private static void stepGraph(Station station) {
        int max = RefineryLimit.maxFor(station.game(), station.ownerId());
        for (RefineryNode node : station.graph().nodes) {
            if (node.kind == RefineryNodeKind.REFINERY && station.graph().isWithinLimit(node, max)) {
                stepRefineryNode(station, node);
            }
        }
    }

    private static void stepRefineryNode(Station station, RefineryNode refinery) {
        RefineryNode input = findConnectedUpstream(station.graph(), refinery.id, RefineryNodeKind.INPUT);
        RefineryNode output = findConnectedDownstream(station.graph(), refinery.id, RefineryNodeKind.OUTPUT);
        if (input == null || output == null) return;
        if (refinery.processingOre == null && !startOre(station, refinery, input.filterOre)) return;

        double speed = station.graph().multiplierFor(refinery, RefineryModSpec.Effect.SPEED);
        refinery.progress = Math.min(1.0f, refinery.progress + (float) (station.dt() * speed / CYCLE_SECONDS));
        if (refinery.progress >= 1.0f && depositRefinedElements(station, refinery)) {
            refinery.processingOre = null;
            refinery.progress = 0f;
        }
    }

    /** Takes the next ore and charges the refining fee (free at player structures); false when no ore or credits. */
    private static boolean startOre(Station station, RefineryNode refinery, MineralRegistry.OreType filter) {
        GameState game = station.game();
        int fee = cycleFee(game, station.graph(), refinery, station.ownerId());
        if (game.credits < fee) return false;
        refinery.processingOre = pullOreFromHangar(station.hangar(), filter);
        refinery.progress = 0f;
        if (refinery.processingOre == null) return false;
        game.credits -= fee;
        return true;
    }

    /** What one refining cycle costs at this refinery, with any modification. */
    public static int cycleFee(GameState game, RefineryGraph graph, RefineryNode refinery, String ownerId) {
        if (isPlayerStructure(game, ownerId)) return 0;
        int base = ItemCatalog.get().economy.refining().feePerOre();
        return (int) Math.ceil(base * graph.multiplierFor(refinery, RefineryModSpec.Effect.COST) - 1e-9);
    }

    private static boolean isPlayerStructure(GameState s, String id) {
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.id.equals(id)) return true;
        }
        return false;
    }

    /** True if some refinery in the layout has an input wired into it and an output wired out of it. */
    public static boolean isWired(RefineryGraph graph) {
        for (RefineryNode node : graph.nodes) {
            if (node.kind != RefineryNodeKind.REFINERY) continue;
            if (findConnectedUpstream(graph, node.id, RefineryNodeKind.INPUT) != null
                && findConnectedDownstream(graph, node.id, RefineryNodeKind.OUTPUT) != null) return true;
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

    private static boolean depositRefinedElements(Station station, RefineryNode refinery) {
        double boost = station.graph().multiplierFor(refinery, RefineryModSpec.Effect.YIELD);
        Map<ShipInventory.ItemSpec, Integer> elements = new LinkedHashMap<>();
        for (MineralRegistry.Element el : refinery.processingOre.elements) {
            int yield = (int) Math.round(station.graph().getYield(el.rarity) * boost);
            elements.merge(el.item, yield, Integer::sum);
        }
        // All or nothing: a cycle that must wait for room has deposited none of its yield.
        return station.hangar().addOrStackAll(elements);
    }
}
