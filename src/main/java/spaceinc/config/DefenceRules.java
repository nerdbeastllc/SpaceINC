package spaceinc.config;

import java.util.Map;

/**
 * The "defence" block of config/items.yaml: point defence against missiles, ammunition
 * (off unless switched on), distress calls from structures in other systems, and the one
 * rule by which a faction adapts to the player.
 */
public record DefenceRules(PointDefence pointDefence, Ammunition ammunition, Distress distress, Adaptive adaptive) {

    /**
     * @param most  the most a ship's fitted point defence mods add up to
     * @param hulls hostile hulls with point defence of their own, and their chance to shoot down a missile
     */
    public record PointDefence(double most, Map<String, Double> hulls) {
        /** A hostile hull's chance to shoot down one of the player's missiles; 0 for most. */
        public double ofHull(String hull) {
            return hulls.getOrDefault(hull, 0.0);
        }
    }

    /**
     * @param enabled whether weapons need ammunition at all
     * @param rounds  the item each weapon that needs ammunition spends a shot, by weapon mod id
     */
    public record Ammunition(boolean enabled, Map<String, String> rounds) {
        /** The round a weapon spends a shot, or null if it fires freely. */
        public String roundFor(String weaponId) {
            return enabled ? rounds.get(weaponId) : null;
        }
    }

    /**
     * @param everyMinutes   minutes of play between calls, at the soonest; 0 for none
     * @param answerMinutes  minutes of play the player has to arrive
     * @param warningSeconds once the player arrives, the raid comes this long after
     * @param fightSeconds   how long a fight without the player lasts, at most
     */
    public record Distress(double everyMinutes, double answerMinutes, double warningSeconds, double fightSeconds) {
        public boolean isOn() {
            return everyMinutes > 0.0;
        }
    }

    /**
     * @param faction               the key of the faction that adapts; empty for none
     * @param escapesPerInterceptor escapes that earn its squads one more interceptor
     * @param most                  the most extra interceptors
     * @param decayPerHour          escapes it forgets an hour of play
     */
    public record Adaptive(String faction, double escapesPerInterceptor, int most, double decayPerHour) {
        /** The extra interceptors this many escapes earn. */
        public int interceptors(double escapes) {
            if (faction.isEmpty()) return 0;
            return (int) Math.min(most, Math.floor(escapes / escapesPerInterceptor));
        }
    }

    /** For a config without a "defence" block: no ammunition, no distress calls, no adapting. */
    static final DefenceRules DEFAULT = new DefenceRules(
        new PointDefence(0.7, Map.of()),
        new Ammunition(false, Map.of()),
        new Distress(0.0, 3.0, 20.0, 120.0),
        new Adaptive("", 2.0, 0, 1.0));

    public static DefenceRules get() {
        return ItemCatalog.get().defence;
    }
}
