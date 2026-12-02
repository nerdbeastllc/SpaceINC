package spaceinc.config;

import spaceinc.drones.DroneType;
import spaceinc.items.BlueprintSpec;
import spaceinc.items.ElementRarity;
import spaceinc.items.MineralRegistry;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.items.ShipInventory;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemConfigLoaderTest {
    private static final String FULL = EconomyYaml.REQUIRED + EconomyYaml.OPTIONAL;

    private static ItemCatalog load(String text) {
        return EconomyYaml.read(text, ItemConfigLoader::load);
    }

    /** Mass and volume of an item. */
    private static List<Double> size(ItemCatalog catalog, String id) {
        ShipInventory.ItemSpec item = catalog.items.get(id);
        return List.of(item.unitMassKg, item.unitVolumeM3);
    }

    @Nested
    class AGoodConfig {
        private final ItemCatalog catalog = load(FULL);

        @Test
        void everyDefinitionBecomesAnItemWithItsId() {
            assertEquals(List.of("EL_H", "EL_O", "EL_XE", "ORE_ICE", "DRONE_DIGGER", "MOD_PLATE", "SUB_PART",
                "BP_PART", "TRINKET"), List.copyOf(catalog.items.keySet()));
            assertTrue(catalog.items.values().stream().allMatch(item -> item.stackable));
        }

        @ParameterizedTest
        @CsvSource({"EL_H, ELEMENT, HYDROGEN, H", "ORE_ICE, ORE, ICE ORE, IC", "DRONE_DIGGER, DRONE, DIGGER, DG",
            "MOD_PLATE, MOD_SHIELD, PLATE, PL", "SUB_PART, SUBCOMPONENT, PART, PT",
            "BP_PART, BLUEPRINT, BP: PART, BP", "TRINKET, JUNK, TRINKET, TR"})
        void eachItemHasItsKindNameAndCode(String id, String kind, String name, String code) {
            ShipInventory.ItemSpec item = catalog.items.get(id);

            assertEquals(List.of(kind, name, code), List.of(item.kind, item.name, item.shortCode));
        }

        @ParameterizedTest(name = "{0}: {1} kg, {2} m3")
        @CsvSource({"EL_H, 0.5, 0.25", "EL_XE, 0.9, 0.25", "ORE_ICE, 4.0, 1.5", "DRONE_DIGGER, 3.0, 2.0"})
        void anItemsOwnMeasuresWinOverItsCategorys(String id, double massKg, double volumeM3) {
            assertEquals(List.of(massKg, volumeM3), size(catalog, id));
        }

        @Test
        void anOreListsTheElementsItYields() {
            MineralRegistry.OreType ice = catalog.ores.get("ICE");

            assertEquals(List.of(catalog.elements.get("H"), catalog.elements.get("O")), ice.elements);
            assertEquals("H, O", ice.elementListText);
        }

        @ParameterizedTest
        @CsvSource({"H, COMMON", "O, COMMON", "XE, UNCOMMON"})
        void rarityMayBeWrittenInEitherCase(String symbol, ElementRarity rarity) {
            assertEquals(rarity, catalog.elements.get(symbol).rarity);
        }

        @Test
        void dronesKeepTheirAbilitiesAndLook() {
            DroneType digger = catalog.drones.get("DIGGER");

            assertTrue(digger.canMine && digger.canBuild && !digger.canCombat);
            assertEquals(DroneType.Model.MINING, digger.model);
            assertEquals(List.of(1.0f, 0.0f, 0.5f), List.of(digger.accentR, digger.accentG, digger.accentB));
        }

        @Test
        void modsKeepOnlyTheStatsTheyList() {
            ModSpec plate = catalog.mods.get("MOD_PLATE");

            assertEquals(ModSlotType.SHIELD, plate.slotType());
            assertEquals("ARMOR", plate.summary());
            assertEquals(java.util.Map.of("hullHp", 10.0), plate.stats());
        }

        @Test
        void blueprintsSayWhatTheyMakeFromWhat() {
            ShipInventory.ItemSpec part = catalog.subcomponents.get("SUB_PART");
            BlueprintSpec expected = new BlueprintSpec(catalog.items.get("BP_PART"), part, 2, 3.5f,
                List.of(new BlueprintSpec.Ingredient(catalog.items.get("EL_H"), 6)));

            assertEquals(expected, catalog.blueprints.get("BP_PART"));
        }

        @Test
        void marketListingsCarryTheirPrices() {
            List<String> listed = catalog.market.stream()
                .map(m -> m.item.id + " " + m.buyPrice + "/" + m.sellPrice + " " + m.isForSale()).toList();

            assertEquals(List.of("EL_H 10/4 true", "ORE_ICE 0/0 false"), listed);
            assertEquals(100, catalog.factoryMarket.getFirst().buyPrice);
        }

        @Test
        void starterCargoIsPlacedInItsSlot() {
            ShipInventory.StarterStack stack = catalog.starterCargo.getFirst();

            assertEquals("EL_O 3 1,2", stack.item.id + " " + stack.count + " " + stack.col + "," + stack.row);
        }

        @Test
        void aCategoryWithoutAColourUsesTheDefaultOne() {
            assertArrayEquals(new float[]{0.4f, 0.5f, 0.6f}, catalog.tileColor("ELEMENT"));
            assertArrayEquals(new float[]{0.1f, 0.2f, 0.3f}, catalog.tileColor("ORE"));
        }

        @Test
        void theRulesOfTheGameAreReadAlongTheWay() {
            assertEquals(List.of(7, 5, 4), List.of(catalog.defaultSellPrice, catalog.economy.startingCredits(),
                catalog.survival.lowOxygenUnits()));
        }
    }

    @Test
    void modsPartsBlueprintsAndTheFactoryMarketAreOptional() {
        ItemCatalog catalog = load(EconomyYaml.REQUIRED);

        assertTrue(catalog.mods.isEmpty() && catalog.subcomponents.isEmpty());
        assertTrue(catalog.blueprints.isEmpty() && catalog.factoryMarket.isEmpty());
        assertFalse(catalog.items.isEmpty());
    }

    @Test
    void aBlueprintMayHaveSevenIngredients() {
        String seven = "- { item: EL_H, count: 6 }\n" + "      - { item: EL_O, count: 1 }\n".repeat(6);

        ItemCatalog catalog = load(EconomyYaml.change(FULL, "- { item: EL_H, count: 6 }\n", seven));

        assertEquals(7, catalog.blueprints.get("BP_PART").inputs().size());
    }

    @Test
    void aBlueprintMayNotHaveEightIngredients() {
        String eight = "- { item: EL_H, count: 6 }\n" + "      - { item: EL_O, count: 1 }\n".repeat(7);

        assertRefused(EconomyYaml.change(FULL, "- { item: EL_H, count: 6 }\n", eight),
            "blueprints.PART.inputs must have between 1 and 7 ingredients");
    }

    private static void assertRefused(String text, String complaint) {
        String message = assertThrows(IllegalStateException.class, () -> load(text)).getMessage();

        assertTrue(message.contains(complaint), message);
    }

    /** One mistake at a time: the text to change, what to put instead, and the complaint. */
    @ParameterizedTest(name = "{2}")
    @CsvSource(delimiter = '|', textBlock = """
        rarity: common          | rarity: scarce          | H.rarity has scarce, which is not one of [common, uncommon, rare]
        yields: [H, O]          | yields: [H, ZZ]         | ICE.yields names unknown element ZZ
        abilities: [mine, BUILD] | abilities: [fly]       | DIGGER.abilities has fly, which is not one of
        model: mining           | model: saucer           | DIGGER.model has saucer, which is not one of
        slotType: shield        | slotType: engine        | PLATE.slotType has engine, which is not one of
        hullHp: 10              | hullHp: lots            | PLATE.hullHp must be a number
        summary: "ARMOR",       | summary: "",            | PLATE.summary must be text
        output: SUB_PART        | output: SUB_NONE        | PART.output names unknown item SUB_NONE
        outputCount: 2          | outputCount: 0          | PART.outputCount must be a whole number of at least 1
        buildTimeSec: 3.5       | buildTimeSec: 0         | PART.buildTimeSec must be a number above 0
        item: EL_H, count: 6    | item: EL_ZZ, count: 6   | inputs[0].item names unknown item EL_ZZ
        item: EL_H, count: 6    | item: EL_H, count: 0    | inputs[0].count must be a whole number of at least 1
        item: EL_H, buy: 10     | item: EL_ZZ, buy: 10    | market[0].item names unknown item EL_ZZ
        item: ORE_ICE, sell: 0  | item: EL_H, sell: 0     | market[1].item lists EL_H twice
        buy: 10,                | buy: 0,                 | market[0].buy must be a whole number of at least 1
        item: ORE_ICE, sell: 0  | item: ORE_ICE, sell: -1 | market[1].sell must be a whole number of at least 0
        slot: [1, 2]            | slot: [6, 0]            | starterCargo[0].slot is outside the cargo grid or already used
        slot: [1, 2]            | slot: [0, 12]           | starterCargo[0].slot is outside the cargo grid or already used
        slot: [1, 2]            | slot: [-1, 0]           | starterCargo[0].slot is outside the cargo grid or already used
        slot: [1, 2]            | slot: [0, -1]           | starterCargo[0].slot is outside the cargo grid or already used
        slot: [1, 2]            | slot: [1]               | starterCargo[0].slot must list 2 numbers
        count: 3,               | count: 0,               | starterCargo[0].count must be a whole number of at least 1
        defaultSellPrice: 7     | defaultSellPrice: -7    | defaultSellPrice must be a whole number of at least 0
        [0.1, 0.2, 0.3]         | [0.1, 0.2]              | defaultTileColor must list 3 numbers
        category: JUNK, massKg: 1.5, | category: JUNK,    | TRINKET.massKg is missing
        ORE: { massKg: 4.0,     | ORE: { massKg: -4.0,    | categories.ORE.massKg must be a number above 0
        goods:                  | wares:                  | goods is missing
        """)
    void aMistakeStopsTheGameWithAnExplanation(String from, String to, String complaint) {
        assertRefused(EconomyYaml.change(FULL, from, to), complaint);
    }

    @Test
    void logisticsRulesAreReadOrDefaulted() {
        assertEquals(3, load(FULL).logistics.bufferJobs());
        assertEquals(LogisticsRules.DEFAULT, load(EconomyYaml.REQUIRED).logistics);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 11})
    void aBufferOutsideOneToTenIsRefused(int jobs) {
        assertRefused(EconomyYaml.change(FULL, "bufferJobs: 3", "bufferJobs: " + jobs), "bufferJobs must be");
    }

    private static final String HAULER = "drones:\n"
        + "  HAULER: { name: \"HAULER\", code: \"HL\", massKg: 9.0, volumeM3: 4.0, abilities: [haul], model: logistics,"
        + " color: [0.1, 0.2, 0.3], cargoMassKg: 120.0, cargoVolumeM3: 60.0 }\n";

    @Test
    void aHaulingDroneCarriesWhatItsHoldAllows() {
        ItemCatalog catalog = load(FULL.replace("drones:\n", HAULER));
        DroneType hauler = catalog.drones.get("HAULER");

        assertTrue(hauler.canHaul && !hauler.canMine);
        assertEquals(DroneType.Model.LOGISTICS, hauler.model);
        assertEquals(new DroneType.Hold(120.0, 60.0), hauler.hold);
        assertEquals(DroneType.Hold.NONE, catalog.drones.get("DIGGER").hold);
    }

    @Test
    void aHaulingDroneMustSayWhatItsHoldCarries() {
        assertRefused(FULL.replace("drones:\n", HAULER.replace(", cargoVolumeM3: 60.0", "")),
            "HAULER.cargoVolumeM3");
    }

    @Test
    void twoStartingStacksCannotShareASlot() {
        String twice = FULL.replace("starterCargo:\n", "starterCargo:\n  - { item: EL_H, count: 1, slot: [1, 2] }\n");

        assertRefused(twice, "starterCargo[1].slot is outside the cargo grid or already used");
    }

    @Test
    void anItemIdCanOnlyBeDefinedOnce() {
        assertRefused(EconomyYaml.change(FULL, "TRINKET: {", "EL_H: {"), "goods.EL_H.id duplicates item EL_H");
    }

    @ParameterizedTest
    @ValueSource(strings = {"[]", "none"})
    void aBlueprintNeedsAListOfIngredients(String inputs) {
        String text = EconomyYaml.change(FULL, "inputs:\n      - { item: EL_H, count: 6 }", "inputs: " + inputs);

        assertRefused(text, "blueprints.PART.inputs must");
    }
}
