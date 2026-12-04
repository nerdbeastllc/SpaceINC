package spaceinc.economy;

import spaceinc.config.CommsRules;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.story.StoryEffects;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import java.util.stream.Stream;

/**
 * Selling items from a station hangar. The player always keeps one mining drone:
 * drones are the only way to mine, so selling the last one would end all income.
 */
public final class MarketSales {
    private MarketSales() {}

    /** Sells as many of the wanted units of a hangar stack as the player may part with. */
    public static void sell(GameState s, ShipInventory hangar, ShipInventory.CargoItem item, int wanted) {
        int quantity = Math.min(wanted, sellableUnits(s, item));
        if (quantity <= 0) {
            s.setStatus("CANNOT SELL YOUR LAST MINING DRONE");
            return;
        }
        int earned = s.marketDemand.sell(s.activeStation.id, item.id, quantity);
        boolean core = s.starSystem.isCoreFederation;
        if (core) earned = (int) Math.round(earned * StoryEffects.corePriceFactor(s.story.reputation));
        hangar.removeUnits(item, quantity);
        s.credits += earned;
        StoryEvents.raise(s, StoryEvent.ITEM_SOLD);
        if (earned >= CommsRules.get().bigSaleCredits()) StoryEvents.raise(s, StoryEvent.BIG_SALE, StoryEvent.place(core));
        String kept = (quantity < wanted) ? ". KEPT YOUR LAST MINING DRONE" : "";
        s.setStatus("SOLD " + quantity + "X " + item.name + " FOR " + earned + " CR" + kept);
    }

    private static int sellableUnits(GameState s, ShipInventory.CargoItem item) {
        if (!isMiningDrone(item.id)) return item.count;
        return Math.min(item.count, miningDronesOwned(s) - 1);
    }

    /** Mining drones deployed anywhere, or stored in the ship, a station hangar or a structure. */
    private static int miningDronesOwned(GameState s) {
        int deployed = (int) s.deployedDrones.stream().filter(d -> d.type.canMine).count();
        Stream<ShipInventory> stores = Stream.of(
                Stream.of(s.ship.inventory),
                s.stationHangars.values().stream(),
                s.playerStructures.stream().map(structure -> structure.inventory))
            .flatMap(group -> group);
        return deployed + stores.flatMap(store -> store.items.stream())
            .filter(stored -> isMiningDrone(stored.id))
            .mapToInt(stored -> stored.count)
            .sum();
    }

    private static boolean isMiningDrone(String itemId) {
        DroneType type = DroneType.fromItemId(itemId);
        return type != null && type.canMine;
    }
}
