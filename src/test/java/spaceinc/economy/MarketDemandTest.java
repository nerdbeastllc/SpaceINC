package spaceinc.economy;

import spaceinc.config.EconomyRules;
import spaceinc.config.ItemCatalog;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarketDemandTest {
    private static final double CLOSE = 1e-9;
    private static final String IRIDIUM = "EL_IR";

    private static final EconomyRules.Demand RULES = ItemCatalog.get().economy.demand();

    private final MarketDemand demand = new MarketDemand(RULES);

    private static int listed(String itemId) {
        return MarketCatalog.sellPriceFor(itemId);
    }

    @Test
    void aStationFirstPaysTheListedPrice() {
        assertEquals(1.0, demand.priceShare("A", IRIDIUM));
        assertEquals(listed(IRIDIUM), demand.nextUnitPrice("A", IRIDIUM));
        assertEquals(listed(IRIDIUM), demand.sell("A", IRIDIUM, 1));
    }

    @Test
    void eachSaleLowersThePriceByItsShareOfTheStationsAppetite() {
        demand.sell("A", IRIDIUM, 1);

        double level = listed(IRIDIUM) / RULES.depthCredits();
        assertEquals(1.0 - (1.0 - RULES.floor()) * level, demand.priceShare("A", IRIDIUM), CLOSE);
        assertTrue(demand.nextUnitPrice("A", IRIDIUM) < listed(IRIDIUM));
    }

    @ParameterizedTest
    @CsvSource({"B, EL_IR", "A, EL_PT"})
    void otherStationsAndOtherItemsKeepTheirPrices(String station, String item) {
        demand.sell("A", IRIDIUM, 20);

        assertEquals(listed(item), demand.nextUnitPrice(station, item));
    }

    @Test
    void thePriceNeverFallsBelowTheFloor() {
        demand.sell("A", IRIDIUM, 500);

        assertEquals(RULES.floor(), demand.priceShare("A", IRIDIUM), CLOSE);
        assertEquals(Math.round(listed(IRIDIUM) * RULES.floor()), demand.nextUnitPrice("A", IRIDIUM));
    }

    @Test
    void sellingInBulkPaysTheSameAsOneAtATime() {
        MarketDemand oneByOne = new MarketDemand(RULES);
        int apart = 0;
        for (int i = 0; i < 60; i++) apart += oneByOne.sell("A", "EL_AG", 1);

        int together = demand.sell("A", "EL_AG", 60);

        assertEquals(apart, together, 30);
        assertEquals(oneByOne.priceShare("A", "EL_AG"), demand.priceShare("A", "EL_AG"), CLOSE);
    }

    @Test
    void sellingNothingPaysNothingAndLeavesNoTrace() {
        assertEquals(0, demand.sell("A", IRIDIUM, 0));
        assertTrue(demand.snapshot().isEmpty());
    }

    @Test
    void halfTheRecoveryTimeWinsBackHalfTheLoss() {
        demand.sell("A", IRIDIUM, 500);

        demand.recover(RULES.recoverySeconds() * 0.5);

        assertEquals((1.0 + RULES.floor()) * 0.5, demand.priceShare("A", IRIDIUM), CLOSE);
    }

    @Test
    void aRecoveredPriceIsForgotten() {
        demand.sell("A", IRIDIUM, 500);
        demand.sell("B", "EL_FE", 1);

        demand.recover(RULES.recoverySeconds() * 0.5);
        assertEquals(1, demand.snapshot().size());
        demand.recover(RULES.recoverySeconds() * 0.5);

        assertTrue(demand.snapshot().isEmpty());
        assertEquals(1.0, demand.priceShare("A", IRIDIUM));
    }

    @Test
    void recoveryInSmallStepsAddsUp() {
        demand.sell("A", IRIDIUM, 500);

        for (int i = 0; i < 9000; i++) demand.recover(0.05);

        assertEquals((1.0 + RULES.floor()) * 0.5, demand.priceShare("A", IRIDIUM), 1e-6);
    }

    @Test
    void aSnapshotHoldsEveryUnrecoveredPrice() {
        demand.sell("A", IRIDIUM, 500);
        demand.sell("B", "EL_FE", 500);

        assertEquals(Set.of(new MarketDemand.Glut("A", IRIDIUM, 1.0),
                new MarketDemand.Glut("B", "EL_FE", Math.min(1.0, 500 * listed("EL_FE") / RULES.depthCredits()))),
            Set.copyOf(demand.snapshot().stream()
                .map(g -> new MarketDemand.Glut(g.stationId(), g.itemId(), Math.round(g.level() * 1e6) / 1e6))
                .toList()));
    }

    @Test
    void restoringReplacesEveryPrice() {
        demand.sell("A", IRIDIUM, 5);

        demand.restore(List.of(new MarketDemand.Glut("B", "EL_AU", 0.5)));

        assertEquals(1.0, demand.priceShare("A", IRIDIUM));
        assertEquals(List.of(new MarketDemand.Glut("B", "EL_AU", 0.5)), demand.snapshot());
    }

    @ParameterizedTest
    @CsvSource({"0.5, 0.5, 1", "1.0, 1.0, 1", "7.0, 1.0, 1", "0.0, 0.0, 0", "-2.0, 0.0, 0"})
    void restoredLevelsAreKeptWithinBounds(double saved, double level, int kept) {
        demand.restore(List.of(new MarketDemand.Glut("A", IRIDIUM, saved)));

        assertEquals(kept, demand.snapshot().size());
        assertEquals(1.0 - (1.0 - RULES.floor()) * level, demand.priceShare("A", IRIDIUM), CLOSE);
    }

    @Test
    void anItemThatSellsForNothingNeverGluts() {
        MarketDemand free = new MarketDemand(new EconomyRules.Demand(0.5, 100.0, 60.0));

        free.sell("A", "EL_FE", 100);

        assertEquals(0.5, free.priceShare("A", "EL_FE"), CLOSE);
    }
}
