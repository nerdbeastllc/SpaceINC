package spaceinc.config;

import spaceinc.combat.Hitpoints;
import spaceinc.combat.weapons.WeaponSpec;

import java.util.List;
import java.util.Map;

/**
 * The "frontier" block of config/items.yaml: what the smarter hostiles of the outer systems
 * do beyond fighting, the tribute some factions demand, the outposts raids come from, and
 * what kills drop.
 */
public record FrontierRules(Tactics tactics, Ambush ambush, Tribute tribute, Outpost outpost, Drops drops) {

    /**
     * @param scrambleKm    an interceptor this close to the ship stops its warp and jump drives
     * @param shieldRegen   share of its shield a hostile recharges a second, once unhit for a while
     * @param regroupShield a hostile that thinks pulls back to recharge below this share of shield
     * @param rejoinShield  and goes back in above this share
     * @param reinforceAt   a squad that calls for help does so once this share of it is lost
     * @param droneHull     the hull a carrier launches
     */
    public record Tactics(double scrambleKm, double shieldRegen, double regroupShield, double rejoinShield,
                   double reinforceAt, String droneHull) {}

    /**
     * @param nearKm         an ambush appears at least this far from the ship
     * @param farKm          and at most this far
     * @param arrivalChance  chance that arriving by jump in a system of fromTier or above springs one
     * @param fromTier       the least tier with ambushes on arrival
     */
    public record Ambush(double nearKm, double farKm, double arrivalChance, int fromTier) {}

    /**
     * @param share         share of the player's credits demanded
     * @param least         the least demanded
     * @param answerSeconds seconds to pay before the faction raids
     * @param quietMinutes  minutes of play a payment keeps that faction's raids away from the system
     */
    public record Tribute(double share, int least, double answerSeconds, double quietMinutes) {}

    /**
     * @param fromTier     the least tier of system with an outpost
     * @param capacity     its shield and hull
     * @param guns         the weapon mods its batteries fire
     * @param accuracy     share of shots that hit a slow, ship-sized target
     * @param distanceKm   how far from the star it is built
     * @param guardKm      its warlord comes out when the ship is this close
     * @param loot         what destroying it pays
     * @param quietHours   hours of play its system's heat stays at the floor after it is destroyed
     * @param respawnHours hours of play before it is rebuilt: [least, most]
     * @param owners       the faction holding a system's outpost, by system id, where the lore fixes it
     */
    public record Outpost(int fromTier, Hitpoints.Capacity capacity, List<String> guns, double accuracy, double distanceKm,
                   double guardKm, OutpostLoot loot, double quietHours, List<Double> respawnHours, Map<String, String> owners) {
        /** Its batteries' reach: the longest of its guns. */
        double reach() {
            return guns.stream().map(id -> ItemCatalog.get().weapons.get(id)).filter(w -> w != null)
                .mapToDouble(WeaponSpec::range).max().orElse(0.0);
        }
    }

    /** Credits destroying an outpost pays wherever it is, and units of salvage its wreck holds. */
    public record OutpostLoot(int bounty, int salvage) {}

    /**
     * @param modChance       by tier from 1, the chance a kill drops one of the mods it carried
     * @param blueprintChance by tier from 1, the chance a kill drops a Mk II blueprint
     * @param blueprints      the Mk II blueprints that drop; an outpost always drops one
     */
    public record Drops(List<Double> modChance, List<Double> blueprintChance, List<String> blueprints) {
        public double modChance(int tier) {
            return byTier(modChance, tier);
        }

        public double blueprintChance(int tier) {
            return byTier(blueprintChance, tier);
        }

        private static double byTier(List<Double> chances, int tier) {
            return chances.get(Math.max(0, Math.min(chances.size() - 1, tier - 1)));
        }
    }

    /** For a config without a "frontier" block: nothing drops and no tribute is asked. */
    static final FrontierRules DEFAULT = new FrontierRules(
        new Tactics(30.0, 0.05, 0.25, 0.8, 0.5, "SKIFF"),
        new Ambush(60.0, 80.0, 0.0, 3),
        new Tribute(0.05, 1000, 60.0, 60.0),
        new Outpost(6, new Hitpoints.Capacity(4000.0, 8000.0), List.of(), 0.8, 220.0, 120.0,
            new OutpostLoot(30_000, 400), 3.0, List.of(3.0, 6.0), Map.of()),
        new Drops(List.of(0.0), List.of(0.0), List.of()));

    public static FrontierRules get() {
        return ItemCatalog.get().frontier;
    }
}
