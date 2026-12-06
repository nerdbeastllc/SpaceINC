package spaceinc.config;

import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.drones.DroneType;
import spaceinc.economy.MarketCatalog;
import spaceinc.items.BlueprintSpec;
import spaceinc.items.MineralRegistry;
import spaceinc.items.ModSpec;
import spaceinc.items.RefineryModSpec;
import spaceinc.items.ShipInventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every item definition in the game, read once from config/items.yaml.
 */
public final class ItemCatalog {
    private static final ItemCatalog INSTANCE = ItemConfigLoader.load("/config/items.yaml");

    /** All items by item id. */
    public final Map<String, ShipInventory.ItemSpec> items = new LinkedHashMap<>();
    /** Elements by symbol, ores and drones by config key, all in file order. */
    final Map<String, MineralRegistry.Element> elements = new LinkedHashMap<>();
    public final Map<String, MineralRegistry.OreType> ores = new LinkedHashMap<>();
    public final Map<String, DroneType> drones = new LinkedHashMap<>();
    public final Map<String, ModSpec> mods = new LinkedHashMap<>();
    /** The weapon mods' combat figures, by item id. */
    public final Map<String, WeaponSpec> weapons = new LinkedHashMap<>();
    public final Map<String, RefineryModSpec> refineryMods = new LinkedHashMap<>();
    final Map<String, ShipInventory.ItemSpec> subcomponents = new LinkedHashMap<>();
    public final Map<String, BlueprintSpec> blueprints = new LinkedHashMap<>();
    /** What an item does, by item id, for the items that have a "description". */
    public final Map<String, String> descriptions = new HashMap<>();
    public final List<MarketCatalog.MarketListing> market = new ArrayList<>();
    public final List<MarketCatalog.MarketListing> factoryMarket = new ArrayList<>();
    /** Sold at fabrication yards in FREE PLAY only, after the factory market. */
    public final List<MarketCatalog.MarketListing> freePlayFactoryMarket = new ArrayList<>();
    public final List<ShipInventory.StarterStack> starterCargo = new ArrayList<>();
    final Map<String, float[]> categoryColors = new HashMap<>();
    float[] defaultTileColor;
    public int defaultSellPrice;
    public EconomyRules economy;
    LogisticsRules logistics;
    public SurvivalRules survival;
    CombatRules combat;
    HostileRules hostiles;
    DroneCombatRules droneCombat;
    ThreatRules threat;
    StructureCombatRules structureCombat;
    FrontierRules frontier;
    DefenceRules defence;
    SoundRules sounds;

    public static ItemCatalog get() {
        return INSTANCE;
    }

    public float[] tileColor(String category) {
        return categoryColors.getOrDefault(category, defaultTileColor);
    }
}
