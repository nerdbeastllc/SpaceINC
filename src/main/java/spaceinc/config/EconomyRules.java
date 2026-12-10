package spaceinc.config;

import spaceinc.items.ElementRarity;
import spaceinc.ship.ShipTanks;

import java.util.Map;

/**
 * The rules that set the pace of the game, listed under "economy" in config/items.yaml.
 */
public record EconomyRules(int startingCredits, Demand demand, Refining refining, Map<ShipTanks.Tank, Integer> supplyPacks) {

    /** No supplies at player stations. */
    public EconomyRules(int startingCredits, Demand demand, Refining refining) {
        this(startingCredits, demand, refining, Map.of());
    }

    /** The share of a full yield a refinery recovers before any upgrade, at an NPC station. */
    public static final double STATION_EFFICIENCY = 0.50;

    /**
     * How a station reacts to being sold to.
     *
     * @param floor           lowest share of the listed price a station pays
     * @param depthCredits    listed value of one item a station takes before it pays only the floor
     * @param recoverySeconds time to climb from the floor back to the full price
     */
    public record Demand(double floor, double depthCredits, double recoverySeconds) {}

    /**
     * What a station refinery can do.
     *
     * @param maxRefineries       refinery nodes one NPC station runs at once (0 = unlimited)
     * @param feePerOre           credits charged for each ore refined
     * @param yieldShare          share of a full yield recovered, by element rarity
     * @param playerMaxRefineries refinery nodes one player structure runs at once (0 = unlimited)
     * @param playerEfficiency    share of a full yield a player station's refinery starts at
     */
    public record Refining(int maxRefineries, int feePerOre, Map<ElementRarity, Double> yieldShare,
                           int playerMaxRefineries, double playerEfficiency) {
        /** The same cap and efficiency for every owner. */
        public Refining(int maxRefineries, int feePerOre, Map<ElementRarity, Double> yieldShare) {
            this(maxRefineries, feePerOre, yieldShare, maxRefineries, STATION_EFFICIENCY);
        }
    }
}
