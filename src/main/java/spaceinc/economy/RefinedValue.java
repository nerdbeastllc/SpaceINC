package spaceinc.economy;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.structures.RefineryGraph;

/**
 * What one raw ore is worth once refined: each element's yield at the station's refinery, at
 * what the station pays for it now, less the refining fee. Shown beside raw ore in the sell list
 * and after a raw sale, so the player can see that refining multiplies its value.
 */
public final class RefinedValue {
    private RefinedValue() {}

    /** Credits a station pays for what one unit of this item refines into, or 0 if it is not ore. */
    public static int perUnit(GameState s, String stationId, String itemId) {
        MineralRegistry.OreType ore = MineralRegistry.oreForItem(itemId);
        if (ore == null) return 0;
        RefineryGraph graph = s.stationRefineries.getOrDefault(stationId, RefineryGraph.createDefault());
        int total = 0;
        for (MineralRegistry.Element el : ore.elements) {
            total += graph.getYield(el.rarity) * s.marketDemand.nextUnitPrice(stationId, el.item.id);
        }
        return Math.max(0, total - ItemCatalog.get().economy.refining().feePerOre());
    }
}
