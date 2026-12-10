package spaceinc.structures;

import spaceinc.config.EconomyRules;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.world.StarSystem;

/**
 * Where the refinery window is open: an NPC station, which charges a fee per cycle, or the player's
 * own base station, which refines free, runs more refineries and starts at a better efficiency.
 *
 * @param id     the station or structure id its refinery layout is kept under
 * @param name   shown in the window's title
 * @param hangar where its ore comes from and its elements go
 * @param owned  true at a player structure
 */
public record RefinerySite(String id, String name, ShipInventory hangar, boolean owned) {

    public static RefinerySite of(GameState s, StarSystem.MarketStation station) {
        return new RefinerySite(station.id, station.name, s.getHangarFor(station), false);
    }

    public static RefinerySite of(PlayerStructure ps) {
        return new RefinerySite(ps.id, ps.type.displayName, ps.inventory, true);
    }

    /** Opens the refinery window here. */
    public void open(GameState s) {
        s.refinerySite = this;
        s.refineryOpen = true;
        s.refineryView.reset();
        s.setStatus("OPENED " + name + " REFINERY");
    }

    /** The refinery layout here, made on first use; a player station's starts at its own efficiency. */
    public RefineryGraph graph(GameState s) {
        return s.stationRefineries.computeIfAbsent(id, k -> newGraph());
    }

    private RefineryGraph newGraph() {
        RefineryGraph graph = RefineryGraph.createDefault();
        if (owned) graph.baseEfficiency = (float) ItemCatalog.get().economy.refining().playerEfficiency();
        return graph;
    }

    /** The window's terms line: how many refineries, what a cycle costs, and how much is lost. */
    public String terms(GameState s, RefineryGraph graph) {
        EconomyRules.Refining rules = ItemCatalog.get().economy.refining();
        String cost = owned ? "NO FEE" : "COST: " + rules.feePerOre() + " CR / CYCLE";
        return "UP TO " + RefineryLimit.maxFor(s, id) + " REFINERIES HERE   " + cost + "   EFFICIENCY "
            + graph.getEfficiencyPercent() + "%  LOSS " + graph.getLossPercent() + "%   OUTPUT PER ORE BY RARITY";
    }
}
