package spaceinc.combat.defence;

import spaceinc.config.StructureCombatRules;
import spaceinc.drones.BuilderDroneController;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;

import java.util.Map;

/**
 * Builder drones mending a damaged structure. A structure with no hull left takes a share
 * of its build materials to mend in full, and one only part damaged takes that share in
 * proportion. Each part a builder installs mends an equal slice of the hull; the last
 * one brings the structure back online.
 */
public final class StructureRepairs {
    private StructureRepairs() {}

    /** Parts a full repair takes: the configured share of the build materials. */
    static int fullRepairParts(PlayerStructure ps) {
        double share = StructureCombatRules.get().losses().repairShare();
        return Math.max(1, (int) Math.round(ps.totalRequired() * share));
    }

    /** Hull each part installed mends. */
    static double hullPerPart(PlayerStructure ps) {
        return ps.capacity().hull() / fullRepairParts(ps);
    }

    /** Units of each part still to bring for a repair under way. */
    public static int partsLeft(PlayerStructure ps) {
        return ps.repairRemaining.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * Works out the parts its damage calls for, from its build materials, replacing any
     * earlier list.
     *
     * @return true if there is anything to mend
     */
    public static boolean plan(PlayerStructure ps) {
        ps.repairRemaining.clear();
        double damage = ps.hitpoints.hullDamage() / ps.capacity().hull();
        if (ps.proto || damage <= 0.0) return false;
        double share = StructureCombatRules.get().losses().repairShare() * Math.min(1.0, damage);
        for (Map.Entry<String, Integer> part : ps.type.cost.entrySet()) {
            int needed = (int) Math.ceil(part.getValue() * share - 1e-9);
            if (needed > 0) ps.repairRemaining.put(part.getKey(), needed);
        }
        return !ps.repairRemaining.isEmpty();
    }

    /** Sends the selected builders to mend the structure. */
    public static void assignBuilders(GameState s, PlayerStructure ps) {
        if (!plan(ps)) {
            s.setStatus(ps.type.displayName + " NEEDS NO REPAIR");
            return;
        }
        BuilderDroneController.assignBuildTarget(s, ps);
    }

    /**
     * Mends hull with no parts, as a repair drone does. Once whole the structure is back
     * online and any repair the builders had under way is done.
     *
     * @return the hull mended
     */
    public static double mendHull(PlayerStructure ps, double amount) {
        double mended = ps.hitpoints.repairHull(amount);
        if (ps.hitpoints.hullDamage() > 0.0) return mended;
        ps.repairRemaining.clear();
        ps.offline = false;
        return mended;
    }

    /** Installs delivered parts the repair needs; the last part mends the hull in full. */
    public static void mend(PlayerStructure ps, String itemId, int qty) {
        int take = Math.min(Math.max(0, qty), ps.remainingFor(itemId));
        if (take <= 0) return;
        ps.repairRemaining.computeIfPresent(itemId, (id, left) -> left > take ? left - take : null);
        ps.hitpoints.repairHull(take * hullPerPart(ps));
        if (!ps.repairRemaining.isEmpty()) return;
        ps.hitpoints.repairHull(ps.hitpoints.hullDamage());
        ps.offline = false;
    }
}
