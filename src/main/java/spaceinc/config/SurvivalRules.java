package spaceinc.config;

import spaceinc.ship.ShipTanks;

import java.util.Map;
import java.util.Set;

/**
 * What it takes to keep the ship alive, listed under "survival" in config/items.yaml.
 *
 * @param fuelItems       the element that refills each tank
 * @param burn            how fast the tanks drain
 * @param warnings        how little oxygen and hydrogen in the hold the player is warned at
 * @param gateRange       km from a jump gate's surface within which it can be used
 * @param warp            the warp drive
 */
public record SurvivalRules(Map<ShipTanks.Tank, String> fuelItems, Burn burn, Warnings warnings, float gateRange,
                     Rescue rescue, Warp warp) {

    /** The player is warned when the cargo holds fewer oxygen units than this. */
    public int lowOxygenUnits() {
        return warnings.lowOxygenUnits();
    }

    /**
     * Each is a number of units in the cargo hold; the player is warned when there are fewer.
     *
     * @param lowOxygenUnits      oxygen running low
     * @param criticalOxygenUnits oxygen nearly gone
     * @param lowHydrogenUnits    hydrogen running low
     */
    public record Warnings(int lowOxygenUnits, int criticalOxygenUnits, int lowHydrogenUnits) {}

    /**
     * @param oxygenSeconds   playing time one tank of oxygen lasts
     * @param hydrogenSeconds time in motion one tank of hydrogen lasts
     * @param afterburnerRate hydrogen used with the afterburner, as a multiple of the normal use
     */
    public record Burn(double oxygenSeconds, double hydrogenSeconds, double afterburnerRate) {}

    /**
     * @param speed             the ship's top speed under warp
     * @param acceleration      how fast the ship speeds up and slows down under warp
     * @param xenonTankSeconds  time in motion one tank of xenon lasts under warp
     */
    public record Warp(float speed, float acceleration, double xenonTankSeconds) {}

    /**
     * The price of being towed to a station with no hydrogen left.
     *
     * @param creditsShare share of the player's credits charged
     * @param forfeits     cargo categories taken as salvage; oxygen and hydrogen are never taken
     */
    public record Rescue(double creditsShare, Set<String> forfeits) {}

    public String fuelItem(ShipTanks.Tank tank) {
        return fuelItems.get(tank);
    }
}
