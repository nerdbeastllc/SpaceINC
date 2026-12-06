package spaceinc.story;

import spaceinc.combat.threat.ThreatDirector;
import spaceinc.config.CampaignRules;
import spaceinc.config.ItemCatalog;
import spaceinc.config.MissionRules;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;

import java.util.List;
import java.util.Map;

/** What a mission's choices and its finish do to the game: credits, standing, raids withdrawn, the Archive, a blueprint. */
final class MissionOutcome {
    private MissionOutcome() {}

    /** An option chosen. @return what the status line says */
    static String choose(GameState s, MissionRules.Option option) {
        s.credits += option.credits();
        apply(s, option.outcome());
        return "CHOSEN: " + option.label() + give(s, option.blueprint());
    }

    private static void apply(GameState s, CampaignRules.Outcome outcome) {
        outcome.standing().forEach((faction, by) -> StoryEvents.standing(s, faction, by));
        for (Map.Entry<String, List<String>> e : outcome.withdraw().entrySet()) {
            for (String systemId : e.getValue()) {
                s.combat.threat.tributeUntil.put(ThreatDirector.tributeKey(systemId, e.getKey()), Double.POSITIVE_INFINITY);
            }
        }
    }

    /** A mission done: its reward. @return what the status line says */
    static String reward(GameState s, MissionRules.Mission mission) {
        MissionRules.Reward r = mission.reward();
        s.credits += r.credits();
        r.standing().forEach((faction, by) -> StoryEvents.standing(s, faction, by));
        if (r.archive() != null) s.discoveries.archive.unlock(s, r.archive());
        if (r.rank() > 0) s.company.ranking.reach(s, r.rank());
        String said = String.format("MISSION COMPLETE: %s", mission.name());
        if (r.credits() > 0) said += String.format(" · +%,d CR", r.credits());
        return said + give(s, r.blueprint());
    }

    private static String give(GameState s, String itemId) {
        ShipInventory.ItemSpec spec = itemId == null ? null : ItemCatalog.get().items.get(itemId);
        if (spec == null) return "";
        return s.ship.inventory.addOrStack(spec, 1) ? " · FOUND: " + spec.name : " · NO ROOM FOR " + spec.name;
    }
}
