package spaceinc.config;

import spaceinc.items.ElementRarity;

import java.util.Map;

/**
 * The rules that set the pace of the game, listed under "economy" in config/items.yaml.
 */
public record EconomyRules(int startingCredits, Demand demand, Refining refining) {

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
     * @param maxRefineries refinery nodes one station runs at once
     * @param feePerOre     credits charged for each ore refined
     * @param yieldShare    share of a full yield recovered, by element rarity
     */
    public record Refining(int maxRefineries, int feePerOre, Map<ElementRarity, Double> yieldShare) {}
}
