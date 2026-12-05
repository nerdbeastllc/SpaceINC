package spaceinc.config;

import spaceinc.combat.Hitpoints;
import spaceinc.combat.weapons.WeaponSpec;

import java.util.List;
import java.util.Map;

/** Ships on the company's side, as config/allies.yaml sets them out. */
public record AllyRules(Map<String, Hull> hulls, Escorts escorts, Militia militia, Convoys convoys) {
    /** The freighter's key among the hulls. */
    public static final String FREIGHTER = "FREIGHTER";
    private static final AllyRules INSTANCE = AllyConfigLoader.load("/config/allies.yaml");

    public static AllyRules get() {
        return INSTANCE;
    }

    /**
     * An allied hull.
     *
     * @param gun its gun's aim, or null for a hull that does not fight
     */
    public record Hull(String key, String name, Hitpoints.Capacity capacity, float speed, DroneCombatRules.Gun gun,
                       float[] tint) {
        /** The gun's weapon, or null. */
        public WeaponSpec weapon() {
            return gun == null ? null : gun.weapon();
        }
    }

    /** Hired escorts: how many, for how long, what they cost by faction and what the hire is worth in standing. */
    public record Escorts(int ships, double hours, double alliedShare, double guardRange, double standing,
                          double lostStanding, Map<String, Integer> fees) {
        /** True if this faction hires out escorts. */
        public boolean offeredBy(String faction) {
            return faction != null && fees.containsKey(faction);
        }
    }

    /** The Holdout militia: where, who, how many and how fast they answer. */
    public record Militia(String systemId, String stationId, String faction, int ships, double seconds,
                          double alliedSeconds) {}

    /** Convoys: how often, how big, how often raided and with what. */
    public record Convoys(double[] everyMinutes, int[] ships, double raidChance, double[] raidAfter, List<String> raid,
                          double startRange, double savedStanding) {}

    /** The hull with this key, which config has been checked to hold. */
    public Hull hull(String key) {
        return hulls.get(key);
    }
}
