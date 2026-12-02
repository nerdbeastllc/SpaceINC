package spaceinc.ship;

import spaceinc.combat.hostiles.Tackle;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.ui.hud.TankGauges;

/**
 * The warp drive: a toggle that sends the ship through the system at many times its
 * normal speed, burning xenon from the xenon tank while the ship moves.
 */
public final class WarpDrive {
    private WarpDrive() {}

    /** Turns warp on if the ship has xenon to burn, or off. */
    public static void toggle(GameState s) {
        String scrambled = Tackle.refusal(s);
        if (s.ship.isWarping()) {
            shutDown(s, "WARP DRIVE DISABLED");
        } else if (scrambled != null) {
            s.setStatus(scrambled);
        } else if (hasXenon(s)) {
            s.ship.setWarping(true);
            s.setStatus("WARP DRIVE ENABLED");
        } else {
            s.setStatus("NO XENON FOR THE WARP DRIVE");
        }
    }

    /** Turns warp off, saying why. */
    public static void shutDown(GameState s, String reason) {
        if (!s.ship.isWarping()) return;
        s.ship.setWarping(false);
        s.setStatus(reason);
    }

    /** True if the tank holds some xenon or the cargo hold has a unit to fill it. */
    public static boolean hasXenon(GameState s) {
        return !s.ship.tanks.isEmpty(ShipTanks.Tank.XENON)
            || ShipTanks.spareUnits(ShipTanks.Tank.XENON, s.ship.inventory) > 0;
    }

    /** Presses the warp button on the screen; true if the click was on it. */
    public static boolean click(GameState s, float cx, float cy) {
        if (!TankGauges.warpButton(s).contains(cx, cy)) return false;
        toggle(s);
        return true;
    }

    /** Burns xenon for the time the ship moved under warp. */
    static void burn(GameState s, float dt) {
        if (!s.ship.isWarping() || !s.ship.isMoving()) return;
        double seconds = ItemCatalog.get().survival.warp().xenonTankSeconds();
        s.ship.tanks.drain(ShipTanks.Tank.XENON, dt / seconds);
    }

    /** Ends warp when the autopilot has just brought the ship into orbit. */
    static void checkArrival(GameState s) {
        if (s.ship.autopilot.takeArrival()) shutDown(s, "WARP DRIVE DISABLED: IN ORBIT");
    }

    /** Ends warp when there is no xenon left to burn, once the tank has been refilled. */
    static void checkFuel(GameState s) {
        if (s.ship.tanks.isEmpty(ShipTanks.Tank.XENON)) shutDown(s, "WARP DRIVE OFFLINE: OUT OF XENON");
    }
}
