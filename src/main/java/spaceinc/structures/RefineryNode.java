package spaceinc.structures;

import spaceinc.items.MineralRegistry;

/**
 * Single node in a station's refinery automation graph.
 */
public class RefineryNode {
    public final int id;
    public final RefineryNodeKind kind;
    public float x;
    public float y;
    public MineralRegistry.OreType filterOre = null; // null = any ore (INPUT only)
    public MineralRegistry.OreType processingOre = null;
    public float progress = 0f;
    /** The refinery modification in a MODIFIER node's one slot, as an item id, or null if empty. */
    public String modItemId = null;

    public RefineryNode(int id, RefineryNodeKind kind, float x, float y) {
        this.id = id;
        this.kind = kind;
        this.x = x;
        this.y = y;
    }

    public String getFilterLabel() {
        return (filterOre == null) ? "ANY ORE" : filterOre.displayName;
    }
}
