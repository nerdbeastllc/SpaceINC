package spaceinc.economy;

import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What raw ore is worth refined, and how a raw sale says so. */
class RefinedValueTest {
    private static final String HEMATITE = "ORE_HEMATITE";

    private static GameState atExchange() {
        GameState s = TestGames.sol();
        StarSystem.MarketStation exchange = s.starSystem.marketStations.stream().filter(st -> !st.isFactory)
            .findFirst().orElseThrow();
        s.activeStation = exchange;
        return s;
    }

    @Test
    void refinedHematiteIsWorthSeveralTimesRawHematite() {
        GameState s = atExchange();
        String station = s.activeStation.id;

        int refined = RefinedValue.perUnit(s, station, HEMATITE);
        int raw = s.marketDemand.nextUnitPrice(station, HEMATITE);

        assertTrue(refined > 4 * raw, refined + " refined against " + raw + " raw");
    }

    @Test
    void somethingThatIsNotOreHasNoRefinedValue() {
        GameState s = atExchange();

        assertEquals(0, RefinedValue.perUnit(s, s.activeStation.id, "EL_FE"));
        assertEquals(0, RefinedValue.perUnit(s, s.activeStation.id, "SUB_HULL_PLATE"));
    }

    @Test
    void sellingRawOreSaysWhatItWouldHaveMadeRefined() {
        GameState s = atExchange();
        ShipInventory hangar = s.getHangarFor(s.activeStation);
        TestGames.give(hangar, HEMATITE, 40);
        int refinedEach = RefinedValue.perUnit(s, s.activeStation.id, HEMATITE);

        MarketSales.sell(s, hangar, hangar.items.stream().filter(i -> i.id.equals(HEMATITE)).findFirst().orElseThrow(), 40);

        assertTrue(s.statusMsg.startsWith("SOLD 40X "), s.statusMsg);
        assertTrue(s.statusMsg.endsWith("REFINED, ABOUT " + refinedEach * 40 + " CR"), s.statusMsg);
    }

    @Test
    void sellingAnythingElseSaysOnlyWhatItMade() {
        GameState s = atExchange();
        ShipInventory hangar = s.getHangarFor(s.activeStation);
        TestGames.give(hangar, "EL_FE", 10);

        MarketSales.sell(s, hangar, hangar.items.stream().filter(i -> i.id.equals("EL_FE")).findFirst().orElseThrow(), 10);

        assertTrue(s.statusMsg.startsWith("SOLD 10X ") && !s.statusMsg.contains("REFINED"), s.statusMsg);
    }
}
