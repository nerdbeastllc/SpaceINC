package spaceinc.structures;

import spaceinc.config.ItemCatalog;
import spaceinc.items.BlueprintSpec;
import spaceinc.items.ShipInventory;

/**
 * Single node in a factory automation graph.
 */
public class FactoryNode {
    public final int id;
    public final FactoryNodeKind kind;
    public float x;
    public float y;
    public String filterItemId = null;  // INPUT: EL_* or SUB_* id, null = ANY
    public String blueprintId = null;   // ASSEMBLER: BP_* id
    public float progress = 0f;
    public boolean activeJob = false;

    public FactoryNode(int id, FactoryNodeKind kind, float x, float y) {
        this.id = id;
        this.kind = kind;
        this.x = x;
        this.y = y;
    }

    public String getFilterLabel() {
        if (filterItemId == null) return "ANY MAT";
        ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(filterItemId);
        return (spec != null) ? spec.name : filterItemId;
    }

    public String getBlueprintLabel() {
        if (blueprintId == null) return "SELECT BLUEPRINT";
        BlueprintSpec bp = ItemCatalog.get().blueprints.get(blueprintId);
        return (bp != null) ? bp.blueprintItem().name : blueprintId;
    }
}
