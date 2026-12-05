package spaceinc.directive;

import spaceinc.config.DirectiveRules;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;

import java.util.HashMap;
import java.util.Map;

/**
 * After Take command, each Void outpost is a company works: it makes Void goods while the ship is
 * away (twice as fast with quotas high), and hands over what it has made when the ship comes into its
 * system. A works handed to the Holdouts makes nothing for the company.
 */
final class VoidWorks {
    /** Play time each works last handed over its goods, by system; before that, the ending's time. */
    final Map<String, Double> collected = new HashMap<>();

    /**
     * The ship is in a system whose outpost the Void held: takes what the works there has made.
     *
     * @return what the status line says, or null if there was nothing
     */
    String collect(GameState s, double since) {
        DirectiveRules.PostGame rules = PostGame.rules(s);
        DirectiveRules.Works works = rules == null ? null : rules.works();
        if (works == null || Aftermath.handedOver(s, s.currentSystemId)) return null;
        double now = s.playClock.seconds();
        double from = collected.getOrDefault(s.currentSystemId, since);
        double every = works.everyHours() * 3600.0 / Aftermath.worksRate(s);
        int made = (int) Math.min(works.most(), Math.floor((now - from) / every));
        if (made <= 0) return null;
        collected.put(s.currentSystemId, now);
        ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(works.item());
        return "VOID WORKS" + give(s, spec, made);
    }

    private static String give(GameState s, ShipInventory.ItemSpec spec, int made) {
        return s.ship.inventory.addOrStack(spec, made) ? ": +" + made + " " + spec.name : ": NO ROOM FOR " + spec.name;
    }
}
