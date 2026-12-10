package spaceinc.items;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Purity sets how fast ore comes out: poor core rock slower, rich frontier rock faster. */
class OrePurityTest {
    private static MineralRegistry.OreDeposit deposit(String ore, int percent, int purity) {
        return new MineralRegistry.OreDeposit(MineralRegistry.requireOre(ore), percent, purity);
    }

    /** The average rate over many rocky planets in a region. */
    private static double averageRate(boolean core) {
        return IntStream.range(0, 300)
            .mapToDouble(i -> OrePurity.yieldFactor(MineralRegistry.forPlanet("P" + i, 2, core)))
            .average().orElseThrow();
    }

    @ParameterizedTest
    @CsvSource({"50, 1.0", "12, 0.62", "26, 0.76", "65, 1.15", "95, 1.45"})
    void anOreMinesAtHalfPlusItsPurity(int purity, double rate) {
        assertEquals(rate, OrePurity.yieldFactor(purity), 1e-9);
    }

    @Test
    void aMixMinesAtItsOresRatesWeightedByShare() {
        List<MineralRegistry.OreDeposit> mix = List.of(deposit("HEMATITE", 75, 20), deposit("QUARTZ", 25, 80));

        assertEquals(0.75 * 0.7 + 0.25 * 1.3, OrePurity.yieldFactor(mix), 1e-9);
    }

    @Test
    void nothingToMineMinesAtTheUsualRate() {
        assertEquals(1.0, OrePurity.yieldFactor(List.of()));
        assertEquals(1.0, OrePurity.yieldFactor(null));
    }

    @Test
    void coreRockMinesAtAboutTwoThirdsAndFrontierRockAtAboutOneAndAThird() {
        double core = averageRate(true);
        double frontier = averageRate(false);

        assertEquals(0.69, core, 0.03);
        assertEquals(1.30, frontier, 0.03);
        assertEquals(1.9, frontier / core, 0.1);
    }

    @Test
    void theTargetCardShowsTheRateToOneDecimal() {
        assertEquals("YIELD x1.3", OrePurity.yieldText(List.of(deposit("QUARTZ", 100, 82))));
        assertEquals("YIELD x0.7", OrePurity.yieldText(List.of(deposit("QUARTZ", 100, 18))));
    }
}
