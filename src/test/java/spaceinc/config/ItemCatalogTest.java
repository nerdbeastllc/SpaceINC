package spaceinc.config;

import spaceinc.combat.hostiles.KillDrops;
import spaceinc.drones.DroneType;
import spaceinc.economy.MarketCatalog;
import spaceinc.items.BlueprintSpec;
import spaceinc.items.ModSpec;
import spaceinc.items.ShipInventory;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks that the game's own config/items.yaml hangs together. */
class ItemCatalogTest {
    private final ItemCatalog catalog = ItemCatalog.get();

    private static Set<String> listed(List<MarketCatalog.MarketListing> listings) {
        return listings.stream().map(m -> m.item.id).collect(Collectors.toSet());
    }

    @Test
    void theCatalogIsReadOnceAndShared() {
        assertTrue(ItemCatalog.get() == catalog);
    }

    @Test
    void everyDefinitionIsAnItem() {
        Stream<ShipInventory.ItemSpec> defined = Stream.of(
                catalog.elements.values().stream().map(e -> e.item),
                catalog.ores.values().stream().map(o -> o.item),
                catalog.drones.values().stream().map(DroneType::toItemSpec),
                catalog.mods.values().stream().map(ModSpec::item),
                catalog.subcomponents.values().stream(),
                catalog.blueprints.values().stream().map(BlueprintSpec::blueprintItem))
            .flatMap(group -> group);

        assertTrue(defined.allMatch(item -> catalog.items.get(item.id) == item));
    }

    static Collection<ShipInventory.ItemSpec> items() {
        return ItemCatalog.get().items.values();
    }

    @ParameterizedTest
    @MethodSource("items")
    void everyItemHasWeightAndSize(ShipInventory.ItemSpec item) {
        assertTrue(item.unitMassKg > 0 && item.unitVolumeM3 > 0, item.id);
    }

    /** Drones are the exception: each is drawn in the colour config gives that drone. */
    @ParameterizedTest
    @ValueSource(strings = {"ORE", "ELEMENT", "MOD_WEAPON", "MOD_SHIELD", "MOD_PROPULSION", "MOD_UTILITY",
        "SUBCOMPONENT", "BLUEPRINT"})
    void eachKindOfCargoHasItsTileColour(String kind) {
        assertNotNull(catalog.categoryColors.get(kind), kind);
        assertArrayEquals(catalog.categoryColors.get(kind), catalog.tileColor(kind));
    }

    @Test
    void anUnknownKindGetsTheDefaultTileColour() {
        assertArrayEquals(catalog.defaultTileColor, catalog.tileColor("UNHEARD_OF"));
        assertArrayEquals(catalog.defaultTileColor, catalog.tileColor("DRONE"));
    }

    @Test
    void elementsWeighTheSameLittleAmount() {
        assertTrue(catalog.elements.values().stream()
            .allMatch(e -> e.item.unitMassKg == 0.2 && e.item.unitVolumeM3 == 0.1));
    }

    @Test
    void everyElementAndDroneAndModCanBeBought() {
        // Mk II mods are frontier loot: stations buy them but never sell them.
        Stream<String> wanted = Stream.of(
                catalog.elements.values().stream().map(e -> e.item.id),
                catalog.drones.values().stream().map(d -> d.toItemSpec().id),
                catalog.mods.keySet().stream().filter(id -> !id.endsWith(KillDrops.MK2)))
            .flatMap(group -> group);
        Set<String> forSale = listed(catalog.market.stream().filter(MarketCatalog.MarketListing::isForSale).toList());

        assertEquals(List.of(), wanted.filter(id -> !forSale.contains(id)).toList());
    }

    @Test
    void factoriesSellEveryBlueprintButTheFrontiersOwn() {
        Set<String> dropOnly = Set.copyOf(catalog.frontier.drops().blueprints());
        Set<String> sold = catalog.blueprints.keySet().stream().filter(id -> !dropOnly.contains(id))
            .collect(java.util.stream.Collectors.toSet());

        assertEquals(sold, listed(catalog.factoryMarket));
    }

    @Test
    void everyMkIIModCanBeSoldBackToAStation() {
        Set<String> sold = listed(catalog.market);
        for (String id : catalog.mods.keySet()) {
            if (id.endsWith(KillDrops.MK2)) assertTrue(sold.contains(id), id);
        }
    }

    @Test
    void sellingBackToAStationNeverMakesMoney() {
        List<String> profitable = Stream.concat(catalog.market.stream(), catalog.factoryMarket.stream())
            .filter(m -> m.isForSale() && m.sellPrice >= m.buyPrice).map(m -> m.item.id).toList();

        assertEquals(List.of(), profitable);
    }

    @Test
    void everyElementAndSubcomponentABlueprintNeedsCanBeObtained() {
        Set<String> refined = catalog.ores.values().stream()
            .flatMap(ore -> ore.elements.stream()).map(e -> e.item.id).collect(Collectors.toSet());
        Set<String> built = catalog.blueprints.values().stream()
            .map(b -> b.outputItem().id).collect(Collectors.toSet());

        List<String> unobtainable = catalog.blueprints.values().stream()
            .flatMap(b -> b.inputs().stream()).map(in -> in.item().id)
            .filter(id -> !refined.contains(id) && !built.contains(id)).toList();

        assertEquals(List.of(), unobtainable);
    }

    @Test
    void theStarterCargoFitsANewShipAndIncludesAMiningDrone() {
        ShipInventory ship = new ShipInventory();

        assertTrue(ship.canFit(0, 0));
        assertEquals(1, TestGames.count(ship, "DRONE_MINING"));
    }

    @ParameterizedTest
    @EnumSource(StructureType.class)
    void everyStructureIsBuiltFromSubcomponentsThatCanBeMade(StructureType type) {
        Set<String> made = catalog.blueprints.values().stream()
            .map(b -> b.outputItem().id).collect(Collectors.toSet());
        // A jump gate also takes well-glass, which is mined, not made.
        Set<String> parts = type.cost.keySet().stream().filter(id -> !id.startsWith("ORE_")).collect(Collectors.toSet());

        assertTrue(catalog.subcomponents.keySet().containsAll(parts), type.name());
        assertTrue(made.containsAll(parts), type.name());
    }
}
