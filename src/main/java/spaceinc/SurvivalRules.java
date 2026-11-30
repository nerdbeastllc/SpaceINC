package spaceinc;

import java.util.Map;
import java.util.Set;

/**
 * What it takes to keep the ship alive, listed under "survival" in config/items.yaml.
 *
 * @param fuelItems       the element that refills each tank
 * @param burn            how fast the tanks drain
 * @param lowOxygenUnits  the player is warned when the cargo holds fewer units than this
 * @param gateRange       km from a jump gate's surface within which it can be used
 */
record SurvivalRules(Map<ShipTanks.Tank, String> fuelItems, Burn burn, int lowOxygenUnits, float gateRange,
                     Rescue rescue) {

    /**
     * @param oxygenSeconds   playing time one tank of oxygen lasts
     * @param hydrogenSeconds time in motion one tank of hydrogen lasts
     * @param afterburnerRate hydrogen used with the afterburner, as a multiple of the normal use
     */
    record Burn(double oxygenSeconds, double hydrogenSeconds, double afterburnerRate) {}

    /**
     * The price of being towed to a station with no hydrogen left.
     *
     * @param creditsShare share of the player's credits charged
     * @param forfeits     cargo categories taken as salvage; oxygen and hydrogen are never taken
     */
    record Rescue(double creditsShare, Set<String> forfeits) {}

    String fuelItem(ShipTanks.Tank tank) {
        return fuelItems.get(tank);
    }
}
