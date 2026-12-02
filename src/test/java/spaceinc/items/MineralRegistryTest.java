package spaceinc.items;

import spaceinc.world.AsteroidType;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class MineralRegistryTest {
    private static final Set<String> ROCKY = Set.of("HEMATITE", "ILMENITE", "CHALCOPYRITE", "BAUXITE",
        "PENTLANDITE", "SPODUMENE", "BERYL", "ELECTRUM", "SPERRYLITE", "CHROMITE", "WOLFRAMITE", "CASSITERITE",
        "QUARTZ", "MONAZITE", "URANINITE", "DOLOMITE");
    private static final Set<String> VOLCANIC = Set.of("BRIMSTONE", "ILMENITE", "WOLFRAMITE", "MONAZITE",
        "CHALCOPYRITE", "FLUORITE", "URANINITE");
    private static final Set<String> ICY = Set.of("WATER_ICE", "HALITE", "GRAPHITE", "QUARTZ", "SPODUMENE",
        "FLUORITE", "DOLOMITE");
    private static final Set<String> STONY = Set.of("QUARTZ", "SPODUMENE", "BERYL", "BAUXITE", "DOLOMITE",
        "FLUORITE", "MONAZITE", "URANINITE", "GRAPHITE", "BRIMSTONE");
    private static final Set<String> METALLIC = Set.of("HEMATITE", "ILMENITE", "PENTLANDITE", "CHROMITE",
        "WOLFRAMITE", "CHALCOPYRITE", "ELECTRUM", "SPERRYLITE", "CASSITERITE");

    /** Each deposit as "ORE percent purity". */
    private static List<String> describe(List<MineralRegistry.OreDeposit> deposits) {
        return deposits.stream().map(d -> d.ore.key + " " + d.percent + " " + d.purityPercent).toList();
    }

    @Nested
    class Ores {
        @Test
        void areListedInConfigOrder() {
            List<MineralRegistry.OreType> ores = new ArrayList<>(MineralRegistry.ores());
            List<MineralRegistry.OreType> sorted = ores.stream().sorted().toList();

            assertEquals(ores, sorted);
            assertEquals("SPODUMENE", ores.getFirst().key);
            assertEquals("SALVAGE", ores.getLast().key);
        }

        @Test
        void areFoundByKeyAndByItem() {
            MineralRegistry.OreType ice = MineralRegistry.findOre("WATER_ICE");

            assertSame(ice, MineralRegistry.requireOre("WATER_ICE"));
            assertSame(ice, MineralRegistry.oreForItem("ORE_WATER_ICE"));
            assertEquals("WATER ICE", ice.displayName);
            assertEquals("H, O, C", ice.elementListText);
        }

        @ParameterizedTest
        @ValueSource(strings = {"EL_FE", "WATER_ICE", "ORE_NOTHING"})
        void otherItemsAreNotOre(String id) {
            assertNull(MineralRegistry.oreForItem(id));
        }

        @Test
        void anUnknownKeyIsNullWhenAskedAndAnErrorWhenRequired() {
            assertNull(MineralRegistry.findOre("UNOBTAINIUM"));

            IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> MineralRegistry.requireOre("UNOBTAINIUM"));
            assertEquals("config/items.yaml has no ore named UNOBTAINIUM", e.getMessage());
        }

        @Test
        void anOresElementsCannotBeChanged() {
            MineralRegistry.OreType ore = MineralRegistry.requireOre("BAUXITE");

            assertThrows(UnsupportedOperationException.class, () -> ore.elements.clear());
        }

        @ParameterizedTest
        @CsvSource({"EL_O, OXYGEN", "EL_FE, IRON"})
        void everyElementCanComeFromSomeOre(String id, String name) {
            assertTrue(MineralRegistry.ores().stream().flatMap(o -> o.elements.stream())
                .anyMatch(e -> e.item.id.equals(id) && e.item.name.equals(name)));
        }
    }

    @Nested
    class NamedBodies {
        static Stream<Arguments> bodies() {
            return Stream.of(
                body("EARTH", List.of("HEMATITE 32 18", "BAUXITE 26 21", "WATER_ICE 24 24", "CHALCOPYRITE 18 15")),
                body("MERCURY", List.of("HEMATITE 44 22", "ILMENITE 28 16", "PENTLANDITE 18 14", "ELECTRUM 10 12")),
                body("VENUS", List.of("BRIMSTONE 40 20", "QUARTZ 28 18", "BAUXITE 20 15", "FLUORITE 12 14")),
                body("MARS", List.of("HEMATITE 42 21", "QUARTZ 24 19", "WATER_ICE 20 16", "SPODUMENE 14 13")));
        }

        private static Arguments body(String name, List<String> deposits) {
            return arguments(name, deposits);
        }

        @ParameterizedTest
        @MethodSource("bodies")
        void theInnerPlanetsHaveTheirOwnOres(String name, List<String> deposits) {
            assertEquals(deposits, describe(MineralRegistry.forPlanet(name, 1, false)));
        }

        @Test
        void titanHasItsOwnOres() {
            assertEquals(List.of("GRAPHITE 42 22", "WATER_ICE 36 20", "GAS_HARVEST 22 16"),
                describe(MineralRegistry.forMoon("TITAN", 7, false)));
        }

        @ParameterizedTest
        @CsvSource({"true, 18", "false, 82"})
        void starsGiveGasThatIsPurerOnTheFrontier(boolean core, int purity) {
            assertEquals(List.of("GAS_HARVEST 96 " + purity, "WATER_ICE 4 " + purity),
                describe(MineralRegistry.forStar(core)));
        }

        @ParameterizedTest
        @CsvSource({"1, true, 18, 14, 16", "5, false, 72, 68, 70"})
        void gasGiantsGiveGasIceAndCarbon(int type, boolean core, int gas, int ice, int graphite) {
            assertEquals(List.of("GAS_HARVEST 78 " + gas, "WATER_ICE 14 " + ice, "GRAPHITE 8 " + graphite),
                describe(MineralRegistry.forPlanet("GIANT", type, core)));
        }
    }

    /** Bodies whose ores are drawn from a pool by a seed taken from their name or number. */
    @Nested
    class SeededBodies {
        private static final int SAMPLES = 300;

        static Stream<Arguments> kinds() {
            return Stream.of(
                kind("rocky planet", 4, ROCKY, (i, core) -> MineralRegistry.forPlanet("P" + i, 2, core)),
                kind("volcanic moon", 4, VOLCANIC, (i, core) -> MineralRegistry.forMoon("M" + i, 6, core)),
                kind("icy moon", 3, ICY, (i, core) -> MineralRegistry.forMoon("M" + i, 7, core)),
                kind("rocky moon", 3, ROCKY, (i, core) -> MineralRegistry.forMoon("M" + i, 2, core)),
                kind("stony asteroid", 3, STONY,
                    (i, core) -> MineralRegistry.forAsteroid(i, AsteroidType.STONY, core)),
                kind("metallic asteroid", 3, METALLIC,
                    (i, core) -> MineralRegistry.forAsteroid(i, AsteroidType.METALLIC, core)),
                kind("comet", 3, ICY, (i, core) -> MineralRegistry.forAsteroid(i, AsteroidType.ICY_COMET, core)));
        }

        private interface Body {
            List<MineralRegistry.OreDeposit> deposits(int number, boolean core);
        }

        private static Arguments kind(String name, int ores, Set<String> pool, Body body) {
            return arguments(name, ores, pool, body);
        }

        private static Stream<List<MineralRegistry.OreDeposit>> sample(IntFunction<List<MineralRegistry.OreDeposit>> of) {
            return IntStream.range(0, SAMPLES).mapToObj(of);
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("kinds")
        void holdDifferentOresFromTheRightPool(String name, int ores, Set<String> pool, Body body) {
            Set<String> seen = new java.util.HashSet<>();
            sample(i -> body.deposits(i, false)).forEach(deposits -> {
                assertEquals(ores, deposits.stream().map(d -> d.ore).distinct().count());
                deposits.forEach(d -> seen.add(d.ore.key));
            });

            assertEquals(pool, seen);
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("kinds")
        void shareOutExactlyOneHundredPercent(String name, int ores, Set<String> pool, Body body) {
            assertTrue(sample(i -> body.deposits(i, false)).allMatch(deposits ->
                deposits.stream().mapToInt(d -> d.percent).sum() == 100
                    && deposits.stream().allMatch(d -> d.percent >= 5)));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("kinds")
        void arePoorInTheCoreAndRichOnTheFrontier(String name, int ores, Set<String> pool, Body body) {
            assertTrue(sample(i -> body.deposits(i, true)).flatMap(List::stream)
                .allMatch(d -> d.purityPercent >= 12 && d.purityPercent <= 26));
            assertTrue(sample(i -> body.deposits(i, false)).flatMap(List::stream)
                .allMatch(d -> d.purityPercent >= 65 && d.purityPercent <= 95));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("kinds")
        void areTheSameEveryTime(String name, int ores, Set<String> pool, Body body) {
            assertEquals(describe(body.deposits(41, false)), describe(body.deposits(41, false)));
        }

        @ParameterizedTest
        @EnumSource(AsteroidType.class)
        void differFromOneAsteroidToTheNext(AsteroidType type) {
            assertNotEquals(describe(MineralRegistry.forAsteroid(1, type, false)),
                describe(MineralRegistry.forAsteroid(2, type, false)));
        }
    }
}
