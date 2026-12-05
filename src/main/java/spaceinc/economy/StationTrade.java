package spaceinc.economy;

import spaceinc.config.ReputationRules;
import spaceinc.config.StationRules;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.story.StandingBand;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.world.StarSystem;

/** Who a station will trade with, and what LEDGER hears of a purchase. */
public final class StationTrade {
    /** The category trade goods with a story belong to. */
    static final String GOODS = "GOODS";

    private StationTrade() {}

    /** Why a station will not trade with the company, or null if it will. */
    public static String refusal(GameState s, StarSystem.MarketStation st) {
        String owner = StationRules.get().owner(st.id);
        if (owner == null || s.story.reputation.band(owner) != StandingBand.HOSTILE) return null;
        StoryEvents.raise(s, StoryEvent.STATION_REFUSED, owner);
        return st.name + " REFUSES TO TRADE: THE " + ReputationRules.get().factions().get(owner).name() + " ARE HOSTILE TO YOU";
    }

    /** Something was bought: trade goods are news, to LEDGER. */
    public static void bought(GameState s, StarSystem.MarketStation st, ShipInventory.ItemSpec item) {
        String owner = StationRules.get().owner(st.id);
        if (owner != null && GOODS.equals(item.kind)) StoryEvents.raise(s, StoryEvent.GOODS_BOUGHT, owner);
    }
}
