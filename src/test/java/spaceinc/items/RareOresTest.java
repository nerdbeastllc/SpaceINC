package spaceinc.items;

import spaceinc.config.DepositRules;
import spaceinc.world.AsteroidType;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.function.BiFunction;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/** Rare ores are mostly a frontier find, and a small part of any core body that has one. */
class RareOresTest {
    private static final int SAMPLES = 2000;

    static Stream<Arguments> kinds() {
        return Stream.of(
            kind("rocky planet", (i, core) -> MineralRegistry.forPlanet("P" + i, 2, core)),
            kind("volcanic moon", (i, core) -> MineralRegistry.forMoon("M" + i, 6, core)),
            kind("metallic asteroid", (i, core) -> MineralRegistry.forAsteroid(i, AsteroidType.METALLIC, core)),
            kind("stony asteroid", (i, core) -> MineralRegistry.forAsteroid(i, AsteroidType.STONY, core)));
    }

    private static Arguments kind(String name, BiFunction<Integer, Boolean, List<MineralRegistry.OreDeposit>> body) {
        return arguments(name, body);
    }

    private static boolean isRare(MineralRegistry.OreDeposit d) {
        return DepositRules.get().rare().ores().contains(d.ore.key);
    }

    private static Stream<List<MineralRegistry.OreDeposit>> sample(
            BiFunction<Integer, Boolean, List<MineralRegistry.OreDeposit>> body, boolean core) {
        return IntStream.range(0, SAMPLES).mapToObj(i -> body.apply(i, core));
    }

    /** Percent points of rare ore, summed over the sample: how much rare ore mining there would yield. */
    private static long rareShare(BiFunction<Integer, Boolean, List<MineralRegistry.OreDeposit>> body, boolean core) {
        return sample(body, core).flatMap(List::stream).filter(RareOresTest::isRare).mapToLong(d -> d.percent).sum();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("kinds")
    void coreBodiesYieldUnderAFifthOfTheRareOreFrontierBodiesDo(String name,
            BiFunction<Integer, Boolean, List<MineralRegistry.OreDeposit>> body) {
        long core = rareShare(body, true);
        long frontier = rareShare(body, false);

        assertTrue(core > 0, "rare ores still turn up in the core");
        assertTrue(core * 5 < frontier, "core " + core + " against frontier " + frontier);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("kinds")
    void aRareOreIsAtMostATenthOfACoreBodyWhoseSharesStillAddUp(String name,
            BiFunction<Integer, Boolean, List<MineralRegistry.OreDeposit>> body) {
        int cap = DepositRules.get().rare().coreMaxPercent();

        sample(body, true).forEach(deposits -> {
            assertEquals(100, deposits.stream().mapToInt(d -> d.percent).sum());
            assertTrue(deposits.stream().filter(RareOresTest::isRare).allMatch(d -> d.percent <= cap));
        });
    }

    @Test
    void frontierBodiesDrawRareOresAsOftenAsCommonOnes() {
        assertEquals(1.0, DepositRules.get().rare().keepChance(false));
        assertEquals(0.2, DepositRules.get().rare().keepChance(true), 1e-9);
    }

    @Test
    void theNamedWorldsComeFromConfig() {
        assertEquals(List.of("EARTH", "MARS", "MERCURY", "TITAN", "VENUS"),
            DepositRules.get().named().keySet().stream().sorted().toList());
    }
}
