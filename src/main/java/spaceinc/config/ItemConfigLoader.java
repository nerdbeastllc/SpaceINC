package spaceinc.config;

import spaceinc.combat.weapons.DamageType;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.drones.DroneType;
import spaceinc.economy.MarketCatalog;
import spaceinc.items.BlueprintSpec;
import spaceinc.items.ElementRarity;
import spaceinc.items.MineralRegistry;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.items.RefineryModSpec;
import spaceinc.items.ShipInventory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Builds the {@link ItemCatalog} from YAML and rejects mistakes at startup.
 */
final class ItemConfigLoader {
    private static final List<String> MOD_STAT_KEYS = List.of(
        "damage", "fireRate", "range", "shieldHp", "shieldRegen", "hullHp",
        "cruiseSpeed", "boostSpeed", "accel", "turnRate",
        "cargoMass", "cargoVolume", "droneSpeed", "miningYield", "oxygenReduction", "pointDefence",
        "surveyRange", "surveySpeed"
    );

    private final ItemCatalog catalog = new ItemCatalog();
    private final Map<String, YamlSection> categories;
    private final YamlSection root;

    private ItemConfigLoader(YamlSection root) {
        this.root = root;
        this.categories = root.namedBlocks("categories");
    }

    static ItemCatalog load(String resource) {
        return new ItemConfigLoader(YamlSection.fromResource(resource)).read();
    }

    private ItemCatalog read() {
        catalog.economy = EconomyConfigLoader.read(root.block("economy"));
        catalog.logistics = root.has("logistics") ? LogisticsRules.read(root.block("logistics")) : LogisticsRules.DEFAULT;
        catalog.defaultSellPrice = root.wholeNumber("defaultSellPrice", 0);
        catalog.defaultTileColor = root.numbers("defaultTileColor", 3);
        categories.forEach(this::readCategory);
        root.namedBlocks("elements").forEach(this::readElement);
        root.namedBlocks("ores").forEach(this::readOre);
        root.namedBlocks("drones").forEach(this::readDrone);
        if (root.has("mods")) root.namedBlocks("mods").forEach(this::readMod);
        if (root.has("refineryMods")) root.namedBlocks("refineryMods").forEach(this::readRefineryMod);
        if (root.has("subcomponents")) root.namedBlocks("subcomponents").forEach(this::readSubcomponent);
        if (root.has("blueprints")) root.namedBlocks("blueprints").forEach(this::readBlueprint);
        root.namedBlocks("goods").forEach(this::readGood);
        root.blocks("market").forEach(d -> readListing(d, catalog.market));
        if (root.has("factoryMarket")) root.blocks("factoryMarket").forEach(d -> readListing(d, catalog.factoryMarket));
        if (root.has("freePlayFactoryMarket")) {
            root.blocks("freePlayFactoryMarket").forEach(d -> readListing(d, catalog.freePlayFactoryMarket));
        }
        root.blocks("starterCargo").forEach(this::readStarterStack);
        readCombat();
        return catalog;
    }

    /** Survival, combat, hostiles, threat and the rest of the fighting, which read the items above. */
    private void readCombat() {
        catalog.survival = SurvivalConfigLoader.read(root.block("survival"), catalog.items.keySet());
        catalog.combat = root.has("combat") ? CombatConfigLoader.read(root.block("combat")) : CombatRules.DEFAULT;
        catalog.hostiles = root.has("hostiles")
            ? HostileConfigLoader.read(root.block("hostiles"), catalog.weapons.keySet()) : HostileRules.DEFAULT;
        catalog.droneCombat = root.has("droneCombat")
            ? DroneCombatConfigLoader.read(root.block("droneCombat"), catalog.weapons.keySet()) : DroneCombatRules.DEFAULT;
        catalog.threat = root.has("threat")
            ? ThreatConfigLoader.read(root.block("threat"), catalog.hostiles.hulls().keySet())
            : ThreatRules.DEFAULT;
        catalog.structureCombat = root.has("structureCombat")
            ? StructureCombatConfigLoader.read(root.block("structureCombat"), catalog.items.keySet())
            : StructureCombatRules.DEFAULT;
        catalog.frontier = root.has("frontier") ? FrontierConfigLoader.read(root.block("frontier"),
            new FrontierConfigLoader.Known(catalog.hostiles.hulls().keySet(), catalog.weapons.keySet(), catalog.items.keySet(),
                catalog.hostiles.factions().keySet()))
            : FrontierRules.DEFAULT;
        catalog.defence = root.has("defence") ? DefenceConfigLoader.read(root.block("defence"),
            new DefenceConfigLoader.Known(catalog.hostiles.hulls().keySet(), catalog.weapons.keySet(),
                catalog.items.keySet(), catalog.hostiles.factions().keySet()))
            : DefenceRules.DEFAULT;
        catalog.sounds = root.has("sounds") ? SoundConfigLoader.read(root.block("sounds")) : SoundRules.DEFAULT;
    }

    private void readCategory(String name, YamlSection def) {
        if (def.has("color")) catalog.categoryColors.put(name, def.numbers("color", 3));
    }

    private void readElement(String symbol, YamlSection def) {
        Label label = new Label("EL_" + symbol, def.text("name"), symbol, "ELEMENT");
        ElementRarity rarity = option(ElementRarity.values(), "rarity", def.text("rarity"), def);
        catalog.elements.put(symbol, new MineralRegistry.Element(symbol, register(label, def), rarity));
    }

    private void readOre(String key, YamlSection def) {
        String name = def.text("name");
        Label label = new Label("ORE_" + key, name + " ORE", def.text("code"), "ORE");
        MineralRegistry.OreType ore = new MineralRegistry.OreType(
            name, readYields(def), register(label, def), catalog.ores.size());
        catalog.ores.put(key, ore);
    }

    private List<MineralRegistry.Element> readYields(YamlSection def) {
        List<MineralRegistry.Element> yields = new ArrayList<>();
        for (String symbol : def.texts("yields")) {
            MineralRegistry.Element element = catalog.elements.get(symbol);
            if (element == null) throw def.error("yields", "names unknown element " + symbol);
            yields.add(element);
        }
        return yields;
    }

    private void readDrone(String key, YamlSection def) {
        Label label = new Label("DRONE_" + key, def.text("name"), def.text("code"), "DRONE");
        Set<DroneType.Ability> abilities = EnumSet.noneOf(DroneType.Ability.class);
        for (String word : def.texts("abilities")) {
            abilities.add(option(DroneType.Ability.values(), "abilities", word, def));
        }
        DroneType.Look look = new DroneType.Look(
            option(DroneType.Model.values(), "model", def.text("model"), def), def.numbers("color", 3));
        catalog.drones.put(key, new DroneType(register(label, def), abilities, look, readHold(abilities, def)));
    }

    /** A hauling drone must say what its hold carries; other drones carry nothing this way. */
    private static DroneType.Hold readHold(Set<DroneType.Ability> abilities, YamlSection def) {
        if (!abilities.contains(DroneType.Ability.HAUL)) return DroneType.Hold.NONE;
        return new DroneType.Hold(def.positiveNumber("cargoMassKg"), def.positiveNumber("cargoVolumeM3"));
    }

    private void readMod(String key, YamlSection def) {
        ModSlotType slotType = option(ModSlotType.values(), "slotType", def.text("slotType"), def);
        String category = "MOD_" + slotType.name();
        Label label = new Label("MOD_" + key, def.text("name"), def.text("code"), category);
        ShipInventory.ItemSpec item = register(label, def);
        Map<String, Double> stats = new LinkedHashMap<>();
        for (String statKey : MOD_STAT_KEYS) {
            if (def.has(statKey)) stats.put(statKey, def.optionalNumber(statKey, 0.0));
        }
        ModSpec mod = new ModSpec(item, slotType, def.text("summary"), Map.copyOf(stats));
        catalog.mods.put(item.id, mod);
        if (slotType == ModSlotType.WEAPON) {
            DamageType type = def.has("damageType")
                ? option(DamageType.values(), "damageType", def.text("damageType"), def) : DamageType.ENERGY;
            catalog.weapons.put(item.id, WeaponSpec.read(mod, type, def));
        }
    }

    private void readRefineryMod(String key, YamlSection def) {
        Label label = new Label("RMOD_" + key, def.text("name"), def.text("code"), "REFINERY_MOD");
        ShipInventory.ItemSpec item = register(label, def);
        RefineryModSpec.Effect effect = option(RefineryModSpec.Effect.values(), "effect", def.text("effect"), def);
        catalog.refineryMods.put(item.id,
            new RefineryModSpec(item, effect, def.positiveNumber("multiplier"), def.text("summary")));
    }

    private void readSubcomponent(String key, YamlSection def) {
        Label label = new Label("SUB_" + key, def.text("name"), def.text("code"), "SUBCOMPONENT");
        ShipInventory.ItemSpec item = register(label, def);
        catalog.subcomponents.put(item.id, item);
    }

    private void readBlueprint(String key, YamlSection def) {
        Label label = new Label("BP_" + key, def.text("name"), def.text("code"), "BLUEPRINT");
        ShipInventory.ItemSpec bpItem = register(label, def);
        String outId = def.text("output");
        ShipInventory.ItemSpec outItem = catalog.items.get(outId);
        if (outItem == null) throw def.error("output", "names unknown item " + outId);
        int outCount = def.wholeNumber("outputCount", 1);
        float buildSec = (float) def.positiveNumber("buildTimeSec");
        List<BlueprintSpec.Ingredient> inputs = readBlueprintInputs(def);
        catalog.blueprints.put(bpItem.id, new BlueprintSpec(bpItem, outItem, outCount, buildSec, inputs));
    }

    private List<BlueprintSpec.Ingredient> readBlueprintInputs(YamlSection def) {
        List<BlueprintSpec.Ingredient> list = new ArrayList<>();
        for (YamlSection in : def.blocks("inputs")) {
            list.add(new BlueprintSpec.Ingredient(knownItem(in), in.wholeNumber("count", 1)));
        }
        if (list.isEmpty() || list.size() > 7) {
            throw def.error("inputs", "must have between 1 and 7 ingredients");
        }
        return List.copyOf(list);
    }

    private void readGood(String id, YamlSection def) {
        register(new Label(id, def.text("name"), def.text("code"), def.text("category")), def);
    }

    private void readListing(YamlSection def, List<MarketCatalog.MarketListing> target) {
        ShipInventory.ItemSpec item = knownItem(def);
        boolean listed = target.stream().anyMatch(m -> m.item == item);
        if (listed) throw def.error("item", "lists " + item.id + " twice");
        int buy = def.has("buy") ? def.wholeNumber("buy", 1) : 0;
        target.add(new MarketCatalog.MarketListing(item, buy, def.wholeNumber("sell", 0)));
    }

    private void readStarterStack(YamlSection def) {
        ShipInventory.ItemSpec item = knownItem(def);
        float[] slot = def.numbers("slot", 2);
        ShipInventory.StarterStack stack = new ShipInventory.StarterStack(
            item, def.wholeNumber("count", 1), (int) slot[0], (int) slot[1]);
        if (!stack.fitsGridBeside(catalog.starterCargo)) {
            throw def.error("slot", "is outside the cargo grid or already used");
        }
        catalog.starterCargo.add(stack);
    }

    private ShipInventory.ItemSpec knownItem(YamlSection def) {
        String id = def.text("item");
        ShipInventory.ItemSpec item = catalog.items.get(id);
        if (item == null) throw def.error("item", "names unknown item " + id);
        return item;
    }

    private ShipInventory.ItemSpec register(Label label, YamlSection def) {
        YamlSection category = categories.get(label.category);
        ShipInventory.ItemSpec spec = new ShipInventory.ItemSpec(
            label.id, label.name, label.code, label.category, true,
            measure("massKg", def, category), measure("volumeM3", def, category));
        if (catalog.items.putIfAbsent(spec.id, spec) != null) {
            throw def.error("id", "duplicates item " + spec.id);
        }
        if (def.has("description")) catalog.descriptions.put(spec.id, def.text("description"));
        return spec;
    }

    /** An item's own value wins over its category's. */
    private static double measure(String key, YamlSection def, YamlSection category) {
        YamlSection source = (def.has(key) || category == null) ? def : category;
        return source.positiveNumber(key);
    }

    private static <E extends Enum<E>> E option(E[] options, String key, String word, YamlSection def) {
        for (E candidate : options) {
            if (candidate.name().equals(word.toUpperCase(Locale.ROOT))) return candidate;
        }
        String allowed = Arrays.toString(options).toLowerCase(Locale.ROOT);
        throw def.error(key, "has " + word + ", which is not one of " + allowed);
    }

    private static final class Label {
        final String id, name, code, category;

        Label(String id, String name, String code, String category) {
            this.id = id;
            this.name = name;
            this.code = code;
            this.category = category;
        }
    }
}
