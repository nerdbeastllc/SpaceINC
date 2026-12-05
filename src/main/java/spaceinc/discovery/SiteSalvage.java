package spaceinc.discovery;

import spaceinc.config.DiscoveryRules;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;

import java.util.LinkedHashMap;
import java.util.Map;

/** The ship salvaging a site: a timed job that stops if the ship leaves range. */
public final class SiteSalvage {
    private Site site;
    private double seconds;

    /** The site being salvaged, or null. */
    public Site site() {
        return site;
    }

    /** How far the salvage has got, from 0 to 1. */
    public double share(DiscoveryRules rules) {
        return site == null ? 0.0 : Math.min(1.0, seconds / rules.salvage().secondsFor(site.def.kind()));
    }

    static boolean inRange(GameState s, Site site, DiscoveryRules rules) {
        return site.position(s.starSystem).distance(s.ship.position) <= rules.salvage().range();
    }

    /** Starts salvaging. @return what the status line says */
    public String start(GameState s, Site target, DiscoveryRules rules) {
        if (target == null || !target.canSalvage()) return "NOTHING TO SALVAGE THERE";
        if (!inRange(s, target, rules)) return String.format("APPROACH <= %.0f KM TO SALVAGE", rules.salvage().range());
        if (!roomFor(s, target.def.loot())) return "MAKE ROOM IN THE HOLD FOR WHAT IS THERE";
        site = target;
        seconds = 0.0;
        return "SALVAGING " + target.def.name() + "...";
    }

    public void cancel() {
        site = null;
        seconds = 0.0;
    }

    void update(GameState s, Discoveries d, double dt) {
        if (site == null) return;
        if (!inRange(s, site, d.rules)) {
            s.setStatus("SALVAGE INTERRUPTED: " + site.def.name());
            cancel();
            return;
        }
        seconds += dt;
        if (seconds < d.rules.salvage().secondsFor(site.def.kind())) return;
        Site done = site;
        cancel();
        Map<ShipInventory.ItemSpec, Integer> items = items(done.def.loot());
        if (!items.isEmpty() && !s.ship.inventory.addOrStackAll(items)) {
            s.setStatus("NO ROOM IN THE HOLD: SALVAGE STOPPED");
            return;
        }
        d.salvaged(s, done, names(items));
    }

    static Map<ShipInventory.ItemSpec, Integer> items(DiscoveryRules.Loot loot) {
        Map<ShipInventory.ItemSpec, Integer> items = new LinkedHashMap<>();
        loot.items().forEach((id, count) -> items.put(ItemCatalog.get().items.get(id), count));
        return items;
    }

    private static boolean roomFor(GameState s, DiscoveryRules.Loot loot) {
        double mass = 0.0;
        double volume = 0.0;
        for (Map.Entry<ShipInventory.ItemSpec, Integer> e : items(loot).entrySet()) {
            mass += e.getKey().unitMassKg * e.getValue();
            volume += e.getKey().unitVolumeM3 * e.getValue();
        }
        return s.ship.inventory.canFit(mass, volume);
    }

    private static String names(Map<ShipInventory.ItemSpec, Integer> items) {
        StringBuilder text = new StringBuilder();
        items.forEach((spec, count) -> text.append(", ").append(count).append(" ").append(spec.name));
        return text.toString();
    }
}
