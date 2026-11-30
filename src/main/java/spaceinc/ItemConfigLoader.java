package spaceinc;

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
        "cargoMass", "cargoVolume", "droneSpeed", "miningYield"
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
        catalog.defaultSellPrice = root.wholeNumber("defaultSellPrice", 0);
        catalog.defaultTileColor = root.numbers("defaultTileColor", 3);
        categories.forEach(this::readCategory);
        root.namedBlocks("elements").forEach(this::readElement);
        root.namedBlocks("ores").forEach(this::readOre);
        root.namedBlocks("drones").forEach(this::readDrone);
        if (root.has("mods")) root.namedBlocks("mods").forEach(this::readMod);
        root.namedBlocks("goods").forEach(this::readGood);
        root.blocks("market").forEach(this::readListing);
        root.blocks("starterCargo").forEach(this::readStarterStack);
        return catalog;
    }

    private void readCategory(String name, YamlSection def) {
        if (def.has("color")) catalog.categoryColors.put(name, def.numbers("color", 3));
    }

    private void readElement(String symbol, YamlSection def) {
        Label label = new Label("EL_" + symbol, def.text("name"), symbol, "ELEMENT");
        catalog.elements.put(symbol, new MineralRegistry.Element(symbol, register(label, def)));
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
        catalog.drones.put(key, new DroneType(register(label, def), abilities, look));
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
        catalog.mods.put(item.id, new ModSpec(item, slotType, def.text("summary"), Map.copyOf(stats)));
    }

    private void readGood(String id, YamlSection def) {
        register(new Label(id, def.text("name"), def.text("code"), def.text("category")), def);
    }

    private void readListing(YamlSection def) {
        ShipInventory.ItemSpec item = knownItem(def);
        boolean listed = catalog.market.stream().anyMatch(m -> m.item == item);
        if (listed) throw def.error("item", "lists " + item.id + " twice");
        catalog.market.add(new MarketCatalog.MarketListing(
            item, def.wholeNumber("buy", 1), def.wholeNumber("sell", 0)));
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
