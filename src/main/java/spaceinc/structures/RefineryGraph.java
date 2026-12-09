package spaceinc.structures;

import spaceinc.config.ItemCatalog;
import spaceinc.items.ElementRarity;
import spaceinc.items.RefineryModSpec;

import java.util.ArrayList;
import java.util.List;

/**
 * Automation node-and-wire graph owned by a station.
 * Base NPC stations start at 50% efficiency (50% material loss), capped below 100%.
 */
public class RefineryGraph {
    public static final int BASE_MAX_YIELD = 10;
    public static final float MAX_EFFICIENCY_CAP = 0.95f;

    public static class Wire {
        public final int fromNodeId;
        public final int toNodeId;

        public Wire(int fromNodeId, int toNodeId) {
            this.fromNodeId = fromNodeId;
            this.toNodeId = toNodeId;
        }
    }

    public final List<RefineryNode> nodes = new ArrayList<>();
    public final List<Wire> wires = new ArrayList<>();
    public int nextNodeId = 1;
    public float baseEfficiency = 0.50f;
    public boolean running = true;

    public static RefineryGraph createDefault() {
        RefineryGraph g = new RefineryGraph();
        g.addNode(RefineryNodeKind.INPUT, 70f, 150f);
        g.addNode(RefineryNodeKind.REFINERY, 360f, 150f);
        g.addNode(RefineryNodeKind.OUTPUT, 650f, 150f);
        return g;
    }

    public RefineryNode addNode(RefineryNodeKind kind, float x, float y) {
        RefineryNode node = new RefineryNode(nextNodeId++, kind, x, y);
        nodes.add(node);
        return node;
    }

    public void removeNode(int nodeId) {
        nodes.removeIf(n -> n.id == nodeId);
        wires.removeIf(w -> w.fromNodeId == nodeId || w.toNodeId == nodeId);
    }

    public boolean addWire(int fromId, int toId) {
        RefineryNode from = findNode(fromId);
        RefineryNode to = findNode(toId);
        if (!isValidWire(from, to)) return false;
        for (Wire w : wires) {
            if (w.fromNodeId == fromId && w.toNodeId == toId) return false;
        }
        wires.add(new Wire(fromId, toId));
        return true;
    }

    private boolean isValidWire(RefineryNode from, RefineryNode to) {
        if (from == null || to == null || from.id == to.id) return false;
        if (from.kind == RefineryNodeKind.MODIFIER) return isFreeModifierWire(from, to);
        return from.kind.hasOutputPort && to.kind.hasInputPort;
    }

    /** A modifier serves one refinery, and a refinery takes one modifier. */
    private boolean isFreeModifierWire(RefineryNode modifier, RefineryNode refinery) {
        return refinery.kind == RefineryNodeKind.REFINERY && modifierOf(refinery) == null
            && wires.stream().noneMatch(w -> w.fromNodeId == modifier.id);
    }

    private RefineryNode modifierOf(RefineryNode refinery) {
        for (Wire w : wires) {
            RefineryNode from = findNode(w.fromNodeId);
            if (w.toNodeId == refinery.id && from != null && from.kind == RefineryNodeKind.MODIFIER) return from;
        }
        return null;
    }

    /** The modification fitted to a refinery through its modifier port, or null if it has none. */
    RefineryModSpec modFor(RefineryNode refinery) {
        RefineryNode modifier = modifierOf(refinery);
        return (modifier == null || modifier.modItemId == null)
            ? null : ItemCatalog.get().refineryMods.get(modifier.modItemId);
    }

    /** What a refinery's modification multiplies one thing by: 1 with no modification. */
    public double multiplierFor(RefineryNode refinery, RefineryModSpec.Effect effect) {
        RefineryModSpec mod = modFor(refinery);
        return mod == null ? 1.0 : mod.multiplierFor(effect);
    }

    public RefineryNode findNode(int id) {
        for (RefineryNode n : nodes) {
            if (n.id == id) return n;
        }
        return null;
    }

    public float getEffectiveEfficiency() {
        return Math.max(0.05f, Math.min(MAX_EFFICIENCY_CAP, baseEfficiency));
    }

    public int getEfficiencyPercent() {
        return Math.round(getEffectiveEfficiency() * 100f);
    }

    public int getLossPercent() {
        return 100 - getEfficiencyPercent();
    }

    /** Units of an element recovered from one ore; scarcer elements yield less. */
    public int getYield(ElementRarity rarity) {
        int full = Math.max(1, (int) Math.floor(BASE_MAX_YIELD * getEffectiveEfficiency()));
        double share = ItemCatalog.get().economy.refining().yieldShare().get(rarity);
        return Math.max(1, (int) Math.floor(full * share + 1e-6));
    }

    public int countRefineries() {
        return (int) nodes.stream().filter(n -> n.kind == RefineryNodeKind.REFINERY).count();
    }

    /** An NPC station runs only so many refinery nodes at once (0 = unlimited). */
    boolean isWithinLimit(RefineryNode node) {
        return isWithinLimit(node, ItemCatalog.get().economy.refining().maxRefineries());
    }

    /** True if the node is among the first refinery nodes, up to this many (0 = unlimited). */
    boolean isWithinLimit(RefineryNode node, int max) {
        if (max <= 0) return true;
        return nodes.stream()
            .filter(n -> n.kind == RefineryNodeKind.REFINERY)
            .limit(max)
            .anyMatch(n -> n == node);
    }
}
