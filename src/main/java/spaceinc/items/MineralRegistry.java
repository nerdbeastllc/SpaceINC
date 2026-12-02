package spaceinc.items;

import spaceinc.config.ItemCatalog;
import spaceinc.world.AsteroidType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Elements, ores and which ores each body contains. Element and ore definitions
 * live in config/items.yaml.
 */
public final class MineralRegistry {

    /** A refined element. */
    public static final class Element {
        public final String symbol;
        public final ShipInventory.ItemSpec item;
        public final ElementRarity rarity;

        public Element(String symbol, ShipInventory.ItemSpec item, ElementRarity rarity) {
            this.symbol = symbol;
            this.item = item;
            this.rarity = rarity;
        }
    }

    /** A minable ore. Ores sort in the order config lists them. */
    public static final class OreType implements Comparable<OreType> {
        private static final String ID_PREFIX = "ORE_";

        /** Config key, also the ore name stored in saved games. */
        public final String key;
        public final String displayName;
        public final List<Element> elements;
        public final String elementListText;
        public final ShipInventory.ItemSpec item;
        private final int order;

        public OreType(String displayName, List<Element> elements, ShipInventory.ItemSpec item, int order) {
            this.key = item.id.substring(ID_PREFIX.length());
            this.displayName = displayName;
            this.elements = List.copyOf(elements);
            this.elementListText = elements.stream().map(e -> e.symbol).collect(Collectors.joining(", "));
            this.item = item;
            this.order = order;
        }

        @Override
        public int compareTo(OreType other) {
            return Integer.compare(order, other.order);
        }
    }

    public static class OreDeposit {
        public final OreType ore;
        public final int percent;
        public final int purityPercent;

        public OreDeposit(OreType ore, int percent, int purityPercent) {
            this.ore = ore;
            this.percent = percent;
            this.purityPercent = purityPercent;
        }
    }

    private static final OreType[] ROCKY_ORES = pool(
        "HEMATITE", "ILMENITE", "CHALCOPYRITE", "BAUXITE",
        "PENTLANDITE", "SPODUMENE", "BERYL", "ELECTRUM",
        "SPERRYLITE", "CHROMITE", "WOLFRAMITE", "CASSITERITE",
        "QUARTZ", "MONAZITE", "URANINITE", "DOLOMITE");

    private static final OreType[] VOLCANIC_ORES = pool(
        "BRIMSTONE", "ILMENITE", "WOLFRAMITE", "MONAZITE",
        "CHALCOPYRITE", "FLUORITE", "URANINITE");

    private static final OreType[] ICY_ORES = pool(
        "WATER_ICE", "HALITE", "GRAPHITE", "QUARTZ",
        "SPODUMENE", "FLUORITE", "DOLOMITE");

    private static final OreType[] STONY_ORES = pool(
        "QUARTZ", "SPODUMENE", "BERYL", "BAUXITE",
        "DOLOMITE", "FLUORITE", "MONAZITE", "URANINITE",
        "GRAPHITE", "BRIMSTONE");

    private static final OreType[] METALLIC_ORES = pool(
        "HEMATITE", "ILMENITE", "PENTLANDITE", "CHROMITE",
        "WOLFRAMITE", "CHALCOPYRITE", "ELECTRUM",
        "SPERRYLITE", "CASSITERITE");

    private static final Map<AsteroidType, OreType[]> ASTEROID_ORE_POOLS = createAsteroidOrePools();

    private static Map<AsteroidType, OreType[]> createAsteroidOrePools() {
        Map<AsteroidType, OreType[]> map = new EnumMap<>(AsteroidType.class);
        map.put(AsteroidType.STONY, STONY_ORES);
        map.put(AsteroidType.METALLIC, METALLIC_ORES);
        map.put(AsteroidType.ICY_COMET, ICY_ORES);
        return map;
    }

    private MineralRegistry() {}

    public static Collection<OreType> ores() {
        return ItemCatalog.get().ores.values();
    }

    /** Returns null when config has no ore with this key. */
    public static OreType findOre(String key) {
        return ItemCatalog.get().ores.get(key);
    }

    /** For ores the game logic names directly: config must define them. */
    public static OreType requireOre(String key) {
        OreType ore = findOre(key);
        if (ore == null) throw new IllegalStateException("config/items.yaml has no ore named " + key);
        return ore;
    }

    /** Returns null when the item is not a raw ore. */
    public static OreType oreForItem(String itemId) {
        for (OreType ore : ores()) {
            if (ore.item.id.equals(itemId)) return ore;
        }
        return null;
    }

    private static OreType[] pool(String... keys) {
        return Arrays.stream(keys).map(MineralRegistry::requireOre).toArray(OreType[]::new);
    }

    private static OreDeposit deposit(String oreKey, int percent, int purityPercent) {
        return new OreDeposit(requireOre(oreKey), percent, purityPercent);
    }

    public static List<OreDeposit> forStar(boolean isCoreFederation) {
        int purity = isCoreFederation ? 18 : 82;
        return Arrays.asList(
            deposit("GAS_HARVEST", 96, purity),
            deposit("WATER_ICE", 4, purity)
        );
    }

    public static List<OreDeposit> forPlanet(String name, int planetType, boolean isCoreFederation) {
        int basePurity = isCoreFederation ? 14 : 68;
        if ("EARTH".equals(name)) {
            return Arrays.asList(
                deposit("HEMATITE", 32, 18),
                deposit("BAUXITE", 26, 21),
                deposit("WATER_ICE", 24, 24),
                deposit("CHALCOPYRITE", 18, 15)
            );
        }
        if ("MERCURY".equals(name)) {
            return Arrays.asList(
                deposit("HEMATITE", 44, 22),
                deposit("ILMENITE", 28, 16),
                deposit("PENTLANDITE", 18, 14),
                deposit("ELECTRUM", 10, 12)
            );
        }
        if ("VENUS".equals(name)) {
            return Arrays.asList(
                deposit("BRIMSTONE", 40, 20),
                deposit("QUARTZ", 28, 18),
                deposit("BAUXITE", 20, 15),
                deposit("FLUORITE", 12, 14)
            );
        }
        if ("MARS".equals(name)) {
            return Arrays.asList(
                deposit("HEMATITE", 42, 21),
                deposit("QUARTZ", 24, 19),
                deposit("WATER_ICE", 20, 16),
                deposit("SPODUMENE", 14, 13)
            );
        }
        if (planetType == 1 || planetType == 5) {
            return Arrays.asList(
                deposit("GAS_HARVEST", 78, basePurity + 4),
                deposit("WATER_ICE", 14, basePurity),
                deposit("GRAPHITE", 8, basePurity + 2)
            );
        }
        return generateSeeded(name.hashCode(), ROCKY_ORES, 4, isCoreFederation);
    }

    public static List<OreDeposit> forMoon(String name, int planetType, boolean isCoreFederation) {
        if ("TITAN".equals(name)) {
            return Arrays.asList(
                deposit("GRAPHITE", 42, 22),
                deposit("WATER_ICE", 36, 20),
                deposit("GAS_HARVEST", 22, 16)
            );
        }
        if (planetType == 6) {
            return generateSeeded(name.hashCode(), VOLCANIC_ORES, 4, isCoreFederation);
        }
        if (planetType == 7) {
            return generateSeeded(name.hashCode(), ICY_ORES, 3, isCoreFederation);
        }
        return generateSeeded(name.hashCode(), ROCKY_ORES, 3, isCoreFederation);
    }

    public static List<OreDeposit> forAsteroid(int index, AsteroidType type, boolean isCoreFederation) {
        OreType[] pool = ASTEROID_ORE_POOLS.getOrDefault(type, STONY_ORES);
        long seed = index * 7919L + (type.ordinal() + 1L) * 313L;
        return generateSeeded(seed, pool, 3, isCoreFederation);
    }

    private static List<OreDeposit> generateSeeded(long seed, OreType[] pool, int count, boolean isCoreFederation) {
        Random rng = new Random(seed);
        List<OreType> chosen = new ArrayList<>();
        while (chosen.size() < count && chosen.size() < pool.length) {
            OreType candidate = pool[rng.nextInt(pool.length)];
            if (!chosen.contains(candidate)) {
                chosen.add(candidate);
            }
        }
        int[] weights = new int[chosen.size()];
        int sum = 0;
        for (int i = 0; i < weights.length; i++) {
            weights[i] = 15 + rng.nextInt(45);
            sum += weights[i];
        }
        List<OreDeposit> result = new ArrayList<>();
        int assigned = 0;
        for (int i = 0; i < chosen.size(); i++) {
            int pct = (i == chosen.size() - 1) ? (100 - assigned) : Math.max(5, (weights[i] * 100) / sum);
            assigned += pct;
            int purity = isCoreFederation ? (12 + rng.nextInt(15)) : (65 + rng.nextInt(31));
            result.add(new OreDeposit(chosen.get(i), pct, purity));
        }
        return result;
    }
}
