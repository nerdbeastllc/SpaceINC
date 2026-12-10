package spaceinc.config;

import spaceinc.combat.weapons.DamageType;
import spaceinc.world.GalaxyMap;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The rules of combat, listed under "combat" in config/items.yaml.
 *
 * @param shieldRegenDelay   seconds without damage before a shield starts to recharge
 * @param repairCreditsPerHp what a station charges to mend one point of hull
 * @param damage             how hard each damage type hits shields and hulls
 * @param tierLabels         the name of each system tier, tier 1 first
 * @param systemTiers        the tier of each system, by system id
 * @param engagement         locking, aiming and what is left after a kill
 */
public record CombatRules(double shieldRegenDelay, double repairCreditsPerHp, Map<DamageType, Multipliers> damage,
                   List<String> tierLabels, Map<String, Integer> systemTiers, Engagement engagement) {

    /**
     * @param lockSeconds  time to lock onto a target before weapons fire
     * @param accuracy     share of shots that hit a slow, ship-sized target
     * @param wreckMinutes playing time a wreck stays before it drifts away
     */
    public record Engagement(double lockSeconds, double accuracy, double wreckMinutes) {
        static final Engagement DEFAULT = new Engagement(1.0, 0.9, 30.0);
    }

    /** How much of a hit lands on a shield and on a hull. */
    public record Multipliers(double shield, double hull) {
        public static final Multipliers EVEN = new Multipliers(1.0, 1.0);
    }

    /** A system's tier when config names none: core systems are safe, the frontier contested. */
    static final int CORE_TIER = 1;
    static final int FRONTIER_TIER = 3;

    /** For a config without a "combat" section. */
    static final CombatRules DEFAULT = new CombatRules(4.0, 5.0, evenDamage(),
        List.of("SECURE", "LOW RISK", "CONTESTED", "DANGEROUS", "LAWLESS"), Map.of(), Engagement.DEFAULT);

    public static CombatRules get() {
        return ItemCatalog.get().combat;
    }

    private static Map<DamageType, Multipliers> evenDamage() {
        Map<DamageType, Multipliers> even = new EnumMap<>(DamageType.class);
        for (DamageType type : DamageType.values()) even.put(type, Multipliers.EVEN);
        return Map.copyOf(even);
    }

    public Multipliers multipliers(DamageType type) {
        return damage.getOrDefault(type, Multipliers.EVEN);
    }

    /** The tier of a system, from 1 (safe) up to the number of tier labels (lawless). */
    public int tierOf(GalaxyMap.SystemNode node) {
        Integer tier = systemTiers.get(node.id);
        if (tier != null) return tier;
        return node.isCoreFederation ? CORE_TIER : Math.min(FRONTIER_TIER, tierLabels.size());
    }

    /** "TIER 3 CONTESTED". */
    public String tierText(GalaxyMap.SystemNode node) {
        int tier = tierOf(node);
        return "TIER " + tier + " " + tierLabel(tier);
    }

    public String tierLabel(int tier) {
        int index = Math.max(1, Math.min(tier, tierLabels.size())) - 1;
        return tierLabels.get(index);
    }
}
