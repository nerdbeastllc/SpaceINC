package spaceinc.combat.hostiles;

import spaceinc.config.CampaignRules;
import spaceinc.config.FrontierRules;
import spaceinc.config.HostileRules;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * What a kill leaves beyond its wreck: now and then a weapon or shield mod, more often in
 * the outer tiers, and there, rarely, a blueprint for a Mk II mod. Both go straight into
 * the ship's hold, along with what a faction's ships carry of their own (a Void core, say). Swarm
 * drones carry nothing.
 */
public final class KillDrops {
    /** Mk II mods only turn up in systems of this tier and above. */
    static final int MK2_TIER = 4;
    public static final String MK2 = "_MK2";

    private KillDrops() {}

    /** The item ids a kill drops in a system of this tier, if any. */
    static List<String> roll(Hostile h, int tier, Random random) {
        if (h.role() == HostileRules.Role.DRONE) return List.of();
        FrontierRules.Drops drops = FrontierRules.get().drops();
        List<String> found = new ArrayList<>();
        if (random.nextDouble() < drops.modChance(tier)) found.add(mod(tier, random));
        if (random.nextDouble() < drops.blueprintChance(tier)) found.add(blueprint(random));
        CampaignRules.Drop own = CampaignRules.get().drops().get(h.faction.key());
        if (own != null && random.nextDouble() < own.chance()) found.add(own.item());
        found.removeIf(id -> id == null);
        return found;
    }

    /** A mod at random, Mk II ones only from the Mk II tier. */
    static String mod(int tier, Random random) {
        List<String> mods = ItemCatalog.get().mods.keySet().stream()
            .filter(id -> tier >= MK2_TIER || !id.endsWith(MK2)).toList();
        return mods.isEmpty() ? null : mods.get(random.nextInt(mods.size()));
    }

    /** One of the blueprints that drop, at random, or null if none do. */
    static String blueprint(Random random) {
        List<String> blueprints = FrontierRules.get().drops().blueprints();
        return blueprints.isEmpty() ? null : blueprints.get(random.nextInt(blueprints.size()));
    }

    /**
     * Puts what was found in the ship's hold.
     *
     * @return what to add to the kill's message: ", FOUND: X" and anything there was no room for
     */
    static String give(GameState s, List<String> ids) {
        if (ids.isEmpty()) return "";
        List<String> kept = new ArrayList<>();
        List<String> lost = new ArrayList<>();
        for (String id : ids) {
            ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(id);
            if (spec == null) continue;
            (s.ship.inventory.addOrStack(spec, 1) ? kept : lost).add(spec.name);
        }
        StringBuilder message = new StringBuilder();
        if (!kept.isEmpty()) message.append(", FOUND: ").append(String.join(", ", kept));
        if (!lost.isEmpty()) message.append(", NO ROOM FOR ").append(String.join(", ", lost));
        return message.toString();
    }
}
