package spaceinc.items;

import java.util.List;

/**
 * Unlimited-use manufacturing blueprint loaded from config/items.yaml.
 */
public record BlueprintSpec(
    ShipInventory.ItemSpec blueprintItem,
    ShipInventory.ItemSpec outputItem,
    int outputCount,
    float buildTimeSec,
    List<Ingredient> inputs
) {
    public record Ingredient(ShipInventory.ItemSpec item, int count) {}
}
