package spaceinc;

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

    public RefineryNode(int id, RefineryNodeKind kind, float x, float y) {
        this.id = id;
        this.kind = kind;
        this.x = x;
        this.y = y;
    }

    public String getFilterLabel() {
        return (filterOre == null) ? "ANY ORE" : filterOre.displayName;
    }

    public void cycleFilterOre() {
        MineralRegistry.OreType[] ores = MineralRegistry.OreType.values();
        if (filterOre == null) {
            filterOre = ores[0];
        } else if (filterOre.ordinal() == ores.length - 1) {
            filterOre = null;
        } else {
            filterOre = ores[filterOre.ordinal() + 1];
        }
    }
}
