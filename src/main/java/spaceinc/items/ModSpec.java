package spaceinc.items;

import java.util.Map;

/**
 * Ship modification definition loaded from config/items.yaml.
 */
public record ModSpec(
    ShipInventory.ItemSpec item,
    ModSlotType slotType,
    String summary,
    Map<String, Double> stats
) {
    public double stat(String key) {
        return stats.getOrDefault(key, 0.0);
    }

    public boolean isShieldGenerator() {
        return slotType == ModSlotType.SHIELD && stat("shieldHp") > 0.0;
    }
}
