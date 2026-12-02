package spaceinc.combat.weapons;

import spaceinc.config.DefenceRules;
import spaceinc.items.ShipInventory;

/**
 * Where a set of guns draws its ammunition. While ammunition is switched off in the
 * "defence" block every gun fires freely; switched on, a weapon that is given a round
 * spends one unit of it from the store a shot, and holds its fire when there is none.
 */
public interface Magazine {
    /** Guns that never need ammunition. */
    Magazine FREE = weapon -> true;

    /**
     * Takes a round for one shot of this weapon, if it needs one.
     *
     * @return true if it may fire
     */
    boolean load(WeaponSpec weapon);

    /** The magazine of guns that draw on this store: free while ammunition is switched off. */
    static Magazine of(ShipInventory store) {
        DefenceRules.Ammunition rules = DefenceRules.get().ammunition();
        return rules.enabled() ? weapon -> spend(store, rules.roundFor(weapon.id())) : FREE;
    }

    /** Takes one unit of the round from the store; a weapon with no round fires freely. @return true if it may fire */
    static boolean spend(ShipInventory store, String round) {
        if (round == null) return true;
        for (ShipInventory.CargoItem item : store.items) {
            if (item.id.equals(round) && item.count > 0) {
                store.removeUnits(item, 1);
                return true;
            }
        }
        return false;
    }
}
