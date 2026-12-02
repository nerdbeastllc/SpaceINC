package spaceinc.config;

import spaceinc.ship.ShipTanks;

import java.util.Map;
import java.util.Set;

/**
 * What it takes to keep the ship alive, listed under "survival" in config/items.yaml.
 *
 * @param fuelItems       the element that refills each tank
 * @param burn            how fast the tanks drain
 * @param lowOxygenUnits  the player is warned when the cargo holds fewer units than this
 * @param gateRange       km from a jump gate's surface within which it can be used
 * @param warp            the warp drive
 */
public record SurvivalRules(Map<ShipTanks.Tank, String> fuelItems, Burn burn, int lowOxygenUnits, float gateRange,
                     Rescue rescue, Warp warp) {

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
