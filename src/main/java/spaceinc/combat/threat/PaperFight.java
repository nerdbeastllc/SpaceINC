package spaceinc.combat.threat;

import spaceinc.combat.weapons.DamageType;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.config.CombatRules;
import spaceinc.config.DefenceRules;
import spaceinc.config.HostileRules;
import spaceinc.config.ItemCatalog;
import spaceinc.config.StructureCombatRules;
import spaceinc.config.ThreatRules;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;

import java.util.ArrayList;
import java.util.List;

/**
 * A raid on a system the player is not in, fought on paper: the system's weapon batteries
 * wear down the raid while the raid's guns wear down the structures, until the raid is
 * destroyed or the fight's time runs out.
 *
 * @param defenceDps the batteries' damage a second, after their accuracy
 * @param raidHp     the raid's shields and hulls together
 * @param raidDps    the raid's damage a second, after its tier's aim
 * @param heatDrop   the heat its kills would take off the system
 */
record PaperFight(String systemId, double defenceDps, double raidHp, double raidDps, double heatDrop) {

    /** Structures knocked out and items lost. */
    public record Losses(int offline, int items) {}

    static PaperFight of(GameState s, DistressCall call) {
        int tier = DistressCalls.tierOf(s, call.systemId);
        HostileRules rules = HostileRules.get();
        HostileRules.AiProfile profile = rules.profile(tier);
        List<String> hulls = EncounterBudget.squad(call.budget, profile.squad(), rules.faction(call.faction), s.combat.random);
        double hp = 0.0;
        double dps = 0.0;
        double heat = 0.0;
        for (String key : hulls) {
            HostileRules.HullSpec hull = rules.hull(key);
            hp += hull.build().capacity().shield() + hull.build().capacity().hull();
            dps += hullDps(hull) * profile.aim().accuracy() * profile.aim().damageShare();
            heat += ThreatRules.get().hull(key).heatDrop();
        }
        return new PaperFight(call.systemId, defenceDps(s, call.systemId), hp, dps, heat);
    }

    private static double hullDps(HostileRules.HullSpec hull) {
        double dps = 0.0;
        for (String weapon : hull.weapons()) {
            WeaponSpec spec = ItemCatalog.get().weapons.get(weapon);
            if (spec != null) dps += spec.dps();
        }
        return dps;
    }

    /** What the system's working weapon batteries put out a second. */
    static double defenceDps(GameState s, String systemId) {
        double accuracy = StructureCombatRules.get().battery().accuracy();
        return working(s, systemId).stream().filter(ps -> ps.type == StructureType.WEAPON_BATTERY)
            .mapToDouble(ps -> ps.guns.weaponDps() * accuracy).sum();
    }

    static List<PlayerStructure> working(GameState s, String systemId) {
        List<PlayerStructure> here = new ArrayList<>();
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.systemId.equals(systemId) && ps.isWorking()) here.add(ps);
        }
        return here;
    }

    /** Seconds the fight lasts: until the raid is destroyed, or the most a fight lasts. */
    double seconds() {
        double most = DefenceRules.get().distress().fightSeconds();
        return defenceDps <= 0.0 ? most : Math.min(most, raidHp / defenceDps);
    }

    /** True if the batteries destroy the raid in time. */
    boolean held() {
        return defenceDps > 0.0 && raidHp / defenceDps <= DefenceRules.get().distress().fightSeconds();
    }

    /** The raid's damage, spread over the working structures; those left without hull go offline and are robbed. */
    Losses inflict(GameState s) {
        List<PlayerStructure> targets = working(s, systemId);
        if (targets.isEmpty()) return new Losses(0, 0);
        double each = raidDps * seconds() / targets.size();
        CombatRules.Multipliers hits = CombatRules.get().multipliers(DamageType.KINETIC);
        int offline = 0;
        int items = 0;
        for (PlayerStructure ps : targets) {
            ps.hitpoints.takeHit(each, hits, ps.capacity());
            if (!ps.hitpoints.isDestroyed(ps.capacity())) continue;
            ps.offline = true;
            ps.repairRemaining.clear();
            offline++;
            items += lose(ps);
        }
        return new Losses(offline, items);
    }

    /** Takes the share of each stack a raider would have, and it is gone. @return the units lost */
    static int lose(PlayerStructure ps) {
        double share = StructureCombatRules.get().losses().stolenShare();
        int lost = 0;
        for (ShipInventory.CargoItem item : new ArrayList<>(ps.inventory.items)) {
            int count = (int) Math.floor(item.count * share);
            if (count <= 0) continue;
            ps.inventory.removeUnits(item, count);
            lost += count;
        }
        return lost;
    }
}
