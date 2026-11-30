package spaceinc;

import java.util.List;

/**
 * Unlimited-use manufacturing blueprint loaded from config/items.yaml.
 */
record BlueprintSpec(
    ShipInventory.ItemSpec blueprintItem,
    ShipInventory.ItemSpec outputItem,
    int outputCount,
    float buildTimeSec,
    List<Ingredient> inputs
) {
    record Ingredient(ShipInventory.ItemSpec item, int count) {}
}
