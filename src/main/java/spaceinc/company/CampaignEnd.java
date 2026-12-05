package spaceinc.company;

import spaceinc.combat.threat.ThreatDirector;
import spaceinc.config.CampaignRules;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.story.StoryEvents;

import java.util.List;
import java.util.Map;

/**
 * What winning a campaign does: it pays, moves standing, gives its blueprint, and changes the map,
 * stopping a faction's raids and tribute in the systems its outcome names, for good.
 */
final class CampaignEnd {
    private CampaignEnd() {}

    /** @return what the status line says */
    static String apply(GameState s, CampaignRules.Campaign campaign, CampaignRules.Ending ending) {
        s.credits += campaign.pay();
        move(s, campaign.standing());
        withdraw(s, campaign.outcome());
        if (ending != null) {
            move(s, ending.outcome().standing());
            withdraw(s, ending.outcome());
        }
        String found = give(s, campaign.blueprint());
        return String.format("CAMPAIGN WON: %s +%,d CR%s", campaign.name(), campaign.pay(), found);
    }

    private static void move(GameState s, Map<String, Double> standing) {
        standing.forEach((faction, by) -> StoryEvents.standing(s, faction, by));
    }

    /** A faction withdrawn from a system is treated as paid off there for ever: no raids, no tribute. */
    private static void withdraw(GameState s, CampaignRules.Outcome outcome) {
        for (Map.Entry<String, List<String>> e : outcome.withdraw().entrySet()) {
            for (String systemId : e.getValue()) {
                s.combat.threat.tributeUntil.put(ThreatDirector.tributeKey(systemId, e.getKey()), Double.POSITIVE_INFINITY);
            }
        }
    }

    private static String give(GameState s, String itemId) {
        ShipInventory.ItemSpec spec = itemId.isEmpty() ? null : ItemCatalog.get().items.get(itemId);
        if (spec == null) return "";
        return s.ship.inventory.addOrStack(spec, 1) ? ", FOUND: " + spec.name : ", NO ROOM FOR " + spec.name;
    }
}
