package spaceinc.drones;

import spaceinc.game.GameState;

/**
 * What the ship's fitted mods do for its drones: the deep-core ore scanner makes each mining
 * trip bring back more ore, and the telemetry link makes every drone fly faster. The bonuses
 * are put on each drone every frame, so fitting or removing a mod takes effect at once.
 */
public final class DroneBoosts {
    /** Units of ore a mining drone carries with no ore scanner fitted. */
    public static final int BASE_CARGO = 8;
    static final String YIELD = "miningYield";
    static final String SPEED = "droneSpeed";

    private DroneBoosts() {}

    /** Puts the ship's current bonuses on a drone. */
    static void apply(GameState s, Drone d) {
        d.cargoCapacity = cargoCapacity(s);
        d.speedFactor = (float) (1.0 + s.ship.fitting.sumStat(SPEED));
    }

    /** How much more ore mining yields: 1 with no ore scanner, 1.25 with one. */
    static double yieldFactor(GameState s) {
        return 1.0 + s.ship.fitting.sumStat(YIELD);
    }

    /** Units a mining drone carries a trip: more with an ore scanner, mined in the same time. */
    public static int cargoCapacity(GameState s) {
        return (int) Math.round(BASE_CARGO * yieldFactor(s));
    }
}
