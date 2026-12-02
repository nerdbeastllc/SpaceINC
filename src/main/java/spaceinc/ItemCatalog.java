package spaceinc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every item definition in the game, read once from config/items.yaml.
 */
final class ItemCatalog {
    private static final ItemCatalog INSTANCE = ItemConfigLoader.load("/config/items.yaml");

    /** All items by item id. */
    final Map<String, ShipInventory.ItemSpec> items = new LinkedHashMap<>();
    /** Elements by symbol, ores and drones by config key, all in file order. */
    final Map<String, MineralRegistry.Element> elements = new LinkedHashMap<>();
    final Map<String, MineralRegistry.OreType> ores = new LinkedHashMap<>();
    final Map<String, DroneType> drones = new LinkedHashMap<>();
    final Map<String, ModSpec> mods = new LinkedHashMap<>();
    /** The weapon mods' combat figures, by item id. */
    final Map<String, WeaponSpec> weapons = new LinkedHashMap<>();
    final Map<String, RefineryModSpec> refineryMods = new LinkedHashMap<>();
    final Map<String, ShipInventory.ItemSpec> subcomponents = new LinkedHashMap<>();
    final Map<String, BlueprintSpec> blueprints = new LinkedHashMap<>();
    /** What an item does, by item id, for the items that have a "description". */
    final Map<String, String> descriptions = new HashMap<>();
    final List<MarketCatalog.MarketListing> market = new ArrayList<>();
    final List<MarketCatalog.MarketListing> factoryMarket = new ArrayList<>();
    final List<ShipInventory.StarterStack> starterCargo = new ArrayList<>();
    final Map<String, float[]> categoryColors = new HashMap<>();
    float[] defaultTileColor;
    int defaultSellPrice;
    EconomyRules economy;
    LogisticsRules logistics;
    SurvivalRules survival;
    CombatRules combat;
    HostileRules hostiles;
    DroneCombatRules droneCombat;
    ThreatRules threat;
    StructureCombatRules structureCombat;
    FrontierRules frontier;
    DefenceRules defence;
    SoundRules sounds;

    static ItemCatalog get() {
        return INSTANCE;
    }

    float[] tileColor(String category) {
        return categoryColors.getOrDefault(category, defaultTileColor);
    }
}
