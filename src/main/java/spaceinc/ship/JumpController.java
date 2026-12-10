package spaceinc.ship;

import spaceinc.combat.hostiles.Tackle;
import spaceinc.config.CombatRules;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.world.GalaxyMap;

/**
 * The two ways to reach another system: flying through a jump gate, which costs nothing
 * beyond getting there, or the ship's jump drive, which empties the xenon tank.
 */
public final class JumpController {
    private JumpController() {}

    /** Distance from the ship to the surface of the selected jump gate, in km. */
    static float gateGap(GameState s) {
        return s.ship.position.distance(s.selectedTarget.getPosition()) - s.selectedTarget.radius;
    }

    public static boolean isAtSelectedGate(GameState s) {
        return gateGap(s) <= ItemCatalog.get().survival.gateRange();
    }

    /** Uses the gate the player has selected, if the ship is at it. */
    public static void useSelectedGate(GameState s) {
        String scrambled = Tackle.refusal(s);
        if (scrambled != null) {
            s.setStatus(scrambled);
            return;
        }
        if (!isAtSelectedGate(s)) {
            s.setStatus(String.format("TOO FAR FROM THE GATE: %.0f KM. FLY TO IT OR USE THE XENON DRIVE", gateGap(s)));
            return;
        }
        s.jumpToSystem(s.galaxyMap.findById(s.selectedTarget.jumpTargetSystemId));
    }

    /** Why the drive cannot jump to a system now, or null when it can. */
    public static String driveRefusal(GameState s, GalaxyMap.SystemNode destination) {
        if (destination.id.equals(s.currentSystemId)) return "ALREADY IN THE " + destination.name.replaceFirst(" SYSTEM$", "") + " SYSTEM";
        String scrambled = Tackle.refusal(s);
        if (scrambled != null) return scrambled;
        boolean spareUnit = ShipTanks.spareUnits(ShipTanks.Tank.XENON, s.ship.inventory) > 0;
        if (!s.ship.tanks.isFull(ShipTanks.Tank.XENON) && !spareUnit) return "THE JUMP DRIVE NEEDS A FULL XENON TANK";
        return null;
    }

    /**
     * Jumps with the drive. A jump into a dangerous system, or to one without gates or stations
     * with no spare xenon to get back, has to be asked for twice: by a second click on the star,
     * or a second press of its number.
     *
     * @return true if the ship jumped
     */
    public static boolean useDrive(GameState s, GalaxyMap.SystemNode destination) {
        String refusal = driveRefusal(s, destination);
        if (refusal != null) {
            s.setStatus(refusal);
            return false;
        }
        if (needsConfirming(s, destination) && !destination.id.equals(s.unconfirmedJumpId)) {
            s.unconfirmedJumpId = destination.id;
            s.setStatus(confirmPrompt(s, destination));
            return false;
        }
        s.unconfirmedJumpId = null;
        topUpTank(s);
        s.ship.tanks.setLevel(ShipTanks.Tank.XENON, 1.0 - s.company.jumpTankShare());
        s.jumpToSystem(destination);
        return true;
    }

    static boolean needsConfirming(GameState s, GalaxyMap.SystemNode destination) {
        return isDangerous(destination) || isOneWay(s, destination);
    }

    private static boolean isDangerous(GalaxyMap.SystemNode destination) {
        return CombatRules.get().tierOf(destination) >= ItemCatalog.get().survival.confirmJumpTier();
    }

    /** What the map asks before a jump that needs confirming: "VEGA - TIER 3 CONTESTED - JUMP? CLICK OR PRESS AGAIN". */
    public static String confirmPrompt(GameState s, GalaxyMap.SystemNode destination) {
        StringBuilder prompt = new StringBuilder(destination.name.replaceFirst(" SYSTEM$", ""));
        if (isDangerous(destination)) prompt.append(" - ").append(CombatRules.get().tierText(destination));
        if (isOneWay(s, destination)) prompt.append(" - NO SPARE XENON TO GET BACK");
        return prompt.append(" - JUMP? CLICK OR PRESS AGAIN").toString();
    }

    private static boolean isOneWay(GameState s, GalaxyMap.SystemNode destination) {
        return !destination.isCoreFederation && spareAfterTopUp(s) == 0;
    }

    /** True if the drive can jump out and back: the tank can be filled, and a spare unit is left for the return. */
    public static boolean canJumpAndReturn(GameState s) {
        return spareAfterTopUp(s) >= 1;
    }

    /** Spare xenon left once the jump has filled a part-empty tank, losing what was in it. */
    private static int spareAfterTopUp(GameState s) {
        int spare = ShipTanks.spareUnits(ShipTanks.Tank.XENON, s.ship.inventory);
        return s.ship.tanks.isFull(ShipTanks.Tank.XENON) ? spare : spare - 1;
    }

    /** A tank that is not full is filled from one spare unit before the jump; the rest is lost. */
    private static void topUpTank(GameState s) {
        if (s.ship.tanks.isFull(ShipTanks.Tank.XENON)) return;
        for (ShipInventory.CargoItem item : s.ship.inventory.items) {
            if (item.id.equals(ItemCatalog.get().survival.fuelItem(ShipTanks.Tank.XENON)) && item.count > 0) {
                s.ship.inventory.removeUnits(item, 1);
                return;
            }
        }
    }
}
