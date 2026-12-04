package spaceinc.combat.threat;

import spaceinc.config.ThreatRules;
import spaceinc.drones.Drone;
import spaceinc.economy.MarketCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.items.ShipInventory;
import spaceinc.ship.ShipFitting;
import spaceinc.structures.PlayerStructure;

import java.util.Map;

/**
 * What the player is worth, as hostiles and the company's rank judge it: credits, and half the sale value of their
 * cargo, hangars, drones, fitted mods and finished structures. Richer players draw bigger
 * encounters, but only slowly, on a log scale.
 */
public final class NetWorth {
    /** Goods count at this share of their sale value. */
    static final double GOODS_SHARE = 0.5;

    private NetWorth() {}

    public static double of(GameState s) {
        return s.credits + GOODS_SHARE * goods(s);
    }

    /** 1 for a poor player, rising by the configured weight for each tenfold of wealth, up to the cap. */
    static double factor(GameState s) {
        ThreatRules.Wealth w = ThreatRules.get().pacing().wealth();
        double factor = 1.0 + w.weight() * Math.log10(1.0 + Math.max(0.0, of(s)) / w.per());
        return Math.min(w.max(), factor);
    }

    private static double goods(GameState s) {
        double value = valueOf(s.ship.inventory);
        for (ShipInventory hangar : s.stationHangars.values()) value += valueOf(hangar);
        for (Drone d : s.deployedDrones) value += MarketCatalog.sellPriceFor(d.type.toItemSpec().id);
        value += fittedMods(s.ship.fitting);
        for (PlayerStructure ps : s.playerStructures) value += structure(ps);
        return value;
    }

    static double valueOf(ShipInventory inventory) {
        double value = 0.0;
        for (ShipInventory.CargoItem item : inventory.items) value += (double) MarketCatalog.sellPriceFor(item.id) * item.count;
        return value;
    }

    private static double fittedMods(ShipFitting fitting) {
        double value = 0.0;
        for (ModSlotType type : ModSlotType.values()) {
            for (int i = 0; i < fitting.slotCount(type); i++) {
                ModSpec mod = fitting.get(type, i);
                if (mod != null) value += MarketCatalog.sellPriceFor(mod.item().id);
            }
        }
        return value;
    }

    /** A finished structure counts for its materials and what is stored in it; one being built only for what is stored. */
    private static double structure(PlayerStructure ps) {
        double value = valueOf(ps.inventory);
        if (ps.proto) return value;
        for (Map.Entry<String, Integer> part : ps.type.cost.entrySet()) {
            value += (double) MarketCatalog.sellPriceFor(part.getKey()) * part.getValue();
        }
        return value;
    }
}
