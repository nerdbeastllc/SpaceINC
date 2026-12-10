package spaceinc.items;

import spaceinc.config.DepositRules;
import spaceinc.config.ItemCatalog;
import spaceinc.world.AsteroidType;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Elements, ores and which ores each body contains. Element and ore definitions live in
 * config/items.yaml; which ores each body holds, in config/deposits.yaml.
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

    private static OreDeposit deposit(String oreKey, int percent, int purityPercent) {
        return new OreDeposit(requireOre(oreKey), percent, purityPercent);
    }

    public static List<OreDeposit> forStar(boolean isCoreFederation) {
        DepositRules.Star star = DepositRules.get().stars();
        int purity = isCoreFederation ? star.corePurity() : star.frontierPurity();
        return star.ores().stream().map(o -> deposit(o.ore(), o.percent(), purity)).toList();
    }

    /** A named planet's own ores, else a giant's gas and ice, else ores drawn by the planet's name. */
    public static List<OreDeposit> forPlanet(String name, int planetType, boolean isCoreFederation) {
        DepositRules rules = DepositRules.get();
        List<OreDeposit> named = named(name);
        if (named != null) return named;
        DepositRules.Giants giants = rules.giants();
        if (giants.types().contains(planetType)) {
            int purity = isCoreFederation ? giants.corePurity() : giants.frontierPurity();
            return giants.ores().stream().map(o -> deposit(o.ore(), o.percent(), purity + o.bonus())).toList();
        }
        return SeededDeposits.draw(name.hashCode(), rules.planets(), isCoreFederation);
    }

    /** A named moon's own ores, else ores drawn by its name from its type's pool. */
    public static List<OreDeposit> forMoon(String name, int planetType, boolean isCoreFederation) {
        List<OreDeposit> named = named(name);
        if (named != null) return named;
        return SeededDeposits.draw(name.hashCode(), DepositRules.get().moonDraw(planetType), isCoreFederation);
    }

    public static List<OreDeposit> forAsteroid(int index, AsteroidType type, boolean isCoreFederation) {
        DepositRules rules = DepositRules.get();
        DepositRules.Draw draw = rules.asteroids().getOrDefault(type.name(), rules.asteroids().get(AsteroidType.STONY.name()));
        long seed = index * 7919L + (type.ordinal() + 1L) * 313L;
        return SeededDeposits.draw(seed, draw, isCoreFederation);
    }

    /** A body's own ores from config, or null when it has none. */
    private static List<OreDeposit> named(String name) {
        List<DepositRules.Fixed> fixed = DepositRules.get().named().get(name);
        if (fixed == null) return null;
        return fixed.stream().map(o -> deposit(o.ore(), o.percent(), o.purity())).toList();
    }
}
