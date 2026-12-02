package spaceinc.combat.defence;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.Prey;
import spaceinc.config.CombatRules;
import spaceinc.config.StructureCombatRules;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;

import java.util.ArrayList;

/**
 * The player's structures taking hits. A working shield array nearby takes each hit on its
 * shield first. A structure left with no hull goes offline, is never destroyed, and the
 * raider that knocked it out takes a share of its storage.
 */
public final class StructureDamage {
    private StructureDamage() {}

    /**
     * A hit from a hostile.
     *
     * @return true if the hit fell on a shield
     */
    public static boolean takeHit(GameState s, PlayerStructure ps, Hostile by, Prey.Strike strike) {
        CombatRules.Multipliers hits = CombatRules.get().multipliers(strike.weapon().type());
        double damage = strike.damage();
        PlayerStructure array = coveringArray(s, ps);
        if (array != null) damage = array.hitpoints.absorb(damage, hits, array.capacity());
        boolean onShield = array != null;
        if (damage > 0.0) ps.hitpoints.takeHit(damage, hits, ps.capacity());
        if (ps.hitpoints.isDestroyed(ps.capacity())) knockOut(s, ps, by);
        return onShield;
    }

    /** The nearest working shield array here whose shield is up and reaches the structure, or null. */
    public static PlayerStructure coveringArray(GameState s, PlayerStructure ps) {
        double reach = StructureCombatRules.get().array().radiusKm();
        PlayerStructure best = null;
        double bestDistance = reach;
        for (PlayerStructure array : s.playerStructures) {
            double distance = array.position.distance(ps.position);
            if (isShielding(array, ps.systemId) && distance <= bestDistance) {
                bestDistance = distance;
                best = array;
            }
        }
        return best;
    }

    private static boolean isShielding(PlayerStructure array, String systemId) {
        return array.type == StructureType.SHIELD_ARRAY && array.isWorking() && array.systemId.equals(systemId)
            && array.hitpoints.shield(array.capacity()) > 0.0;
    }

    /** Its hull is gone: it goes offline, and the raider takes its share of the storage. */
    static void knockOut(GameState s, PlayerStructure ps, Hostile by) {
        ps.offline = true;
        ps.repairRemaining.clear();
        s.combat.fx.explosion(ps.position, ps.type.radius * 0.8f);
        int taken = rob(ps, by);
        String loss = taken > 0 ? " - RAIDERS TOOK " + taken + " ITEMS" : "";
        s.setStatus(ps.type.displayName + " OFFLINE" + loss + ". SEND BUILDERS TO REPAIR IT");
    }

    /** Moves the configured share of each stack in its storage to the raider. @return the units taken */
    static int rob(PlayerStructure ps, Hostile by) {
        double share = StructureCombatRules.get().losses().stolenShare();
        int taken = 0;
        for (ShipInventory.CargoItem item : new ArrayList<>(ps.inventory.items)) {
            int count = (int) Math.floor(item.count * share);
            if (count <= 0) continue;
            ps.inventory.removeUnits(item, count);
            by.goods.take(ps.id, item.id, count);
            taken += count;
        }
        return taken;
    }
}
