package spaceinc.story;

import spaceinc.economy.MarketSales;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** LEDGER's refining tip: said once, after the first sale of raw ore. */
class RefiningTipTest {
    private static final String LINE = "vo_ledger_tip_refining_01";
    private final GameState s = TestGames.sol();
    private double clock;

    @BeforeEach
    void begin() {
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.tours.restore(Map.of());
        s.story.induction.restore(new Induction.Saved(Induction.Status.DONE, 0, false));
        s.story.comms.restore(Set.of());
        s.story.log.restore(List.of());
        s.settings.setLedgerTips(true);
        s.credits = 0;
        s.activeStation = s.starSystem.marketStations.stream().filter(st -> !st.isFactory).findFirst().orElseThrow();
    }

    private void sell(String itemId) {
        ShipInventory hangar = s.getHangarFor(s.activeStation);
        TestGames.give(hangar, itemId, 5);
        MarketSales.sell(s, hangar, hangar.items.stream().filter(i -> i.id.equals(itemId)).findFirst().orElseThrow(), 5);
        s.credits = 0;
    }

    private long refiningTipsSaid(double seconds) {
        clock += seconds;
        s.playClock.restore(clock);
        s.story.tips.notice(s);
        for (int i = 0; i < 6; i++) s.story.comms.update(30.0, clock);
        return s.story.log.newestFirst().stream().filter(m -> m.resource().contains(LINE)).count();
    }

    @Test
    void sellingElementsDoesNotBringTheTip() {
        sell("EL_FE");

        assertEquals(0, refiningTipsSaid(2.0));
    }

    @Test
    void theFirstRawOreSaleBringsTheTipExactlyOnce() {
        sell("ORE_HEMATITE");
        assertEquals(1, refiningTipsSaid(2.0));
        assertTrue(s.story.tips.said(s, "refining"));

        sell("ORE_HEMATITE");
        assertEquals(1, refiningTipsSaid(3600.0));
    }
}
