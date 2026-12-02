package spaceinc.combat.defence;

import spaceinc.combat.allies.AlliedGunnery;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.weapons.DamageModel;
import spaceinc.combat.weapons.Magazine;
import spaceinc.combat.weapons.WeaponMount;
import spaceinc.config.CombatRules;
import spaceinc.config.DroneCombatRules;
import spaceinc.config.StructureCombatRules;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;

import org.joml.Vector3f;

import java.util.List;

/**
 * The player's structures defending themselves: shield arrays recharge, and weapon
 * batteries fire their fitted weapons at the nearest raider in reach. Only structures in
 * the current system that are working take part.
 */
public final class StructureDefense {
    private StructureDefense() {}

    public static void update(GameState s, double dt) {
        for (PlayerStructure ps : s.playerStructures) {
            if (!ps.systemId.equals(s.currentSystemId) || !ps.isWorking()) continue;
            recharge(ps, dt);
            if (ps.type == StructureType.WEAPON_BATTERY) fire(s, ps, dt);
        }
    }

    /** A shield array's shield comes back once it has gone unhit for a while. */
    static void recharge(PlayerStructure ps, double dt) {
        if (ps.capacity().shield() <= 0.0) return;
        ps.hitpoints.regenerate(dt, StructureCombatRules.get().array().regen(), CombatRules.get().shieldRegenDelay());
    }

    /** @return how many shots the battery fired */
    static int fire(GameState s, PlayerStructure ps, double dt) {
        ps.mounts.sync(ps.guns);
        ps.mounts.tick(dt);
        List<WeaponMount> fitted = ps.mounts.fitted();
        Hostile target = nearestThreat(s, ps.position, reach(fitted));
        if (target == null) return 0;
        AlliedGunnery.Loaded from = new AlliedGunnery.Loaded(new DamageModel.Shooter(ps.position, AlliedGunnery.STILL),
            Magazine.of(ps.inventory));
        AlliedGunnery.Aimed at = new AlliedGunnery.Aimed(target, aim());
        int shots = 0;
        for (WeaponMount mount : fitted) {
            if (AlliedGunnery.fire(s, mount, from, at)) shots++;
        }
        return shots;
    }

    /** A battery's aim: the configured accuracy, and the weapon's full damage. */
    static DroneCombatRules.Gun aim() {
        return new DroneCombatRules.Gun("", StructureCombatRules.get().battery().accuracy(), 1.0);
    }

    /** The furthest any of these weapons reaches, or 0 with none fitted. */
    static double reach(List<WeaponMount> mounts) {
        return mounts.stream().mapToDouble(m -> m.weapon.range()).max().orElse(0.0);
    }

    /** The nearest raider within this distance that is still a threat, or null. */
    static Hostile nearestThreat(GameState s, Vector3f from, double within) {
        Hostile best = null;
        double bestDistance = within;
        for (Hostile h : s.combat.hostiles.all()) {
            double distance = h.position.distance(from);
            if (h.isThreat() && distance <= bestDistance) {
                bestDistance = distance;
                best = h;
            }
        }
        return best;
    }

    /** The nearest of the player's working structures here, or null. */
    public static PlayerStructure nearestWorking(GameState s, Vector3f from) {
        PlayerStructure best = null;
        double bestDistance = Double.MAX_VALUE;
        for (PlayerStructure ps : s.playerStructures) {
            double distance = ps.position.distance(from);
            if (ps.isWorking() && ps.systemId.equals(s.currentSystemId) && distance < bestDistance) {
                bestDistance = distance;
                best = ps;
            }
        }
        return best;
    }
}
