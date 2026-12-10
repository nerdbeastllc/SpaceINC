package spaceinc.ship;

import spaceinc.config.ItemCatalog;
import spaceinc.config.SurvivalRules;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.items.ShipInventory;
import spaceinc.save.SaveManager;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;

import java.util.Comparator;

/**
 * Drains the ship's tanks (not while it rests in a station's windows), ends the game when the
 * oxygen runs out, and rescues a ship that has run out of hydrogen.
 */
public final class SurvivalController {
    /** How far from a station a rescued ship is left, close enough to move cargo. */
    private static final float RESCUE_DISTANCE = 12f;
    /** Where a rescue goes from a system that has no station. */
    private static final String HOME_SYSTEM = "SOL";

    /** Share of the normal hydrogen a ship uses while circling a target in orbit mode. */
    static final double ORBIT_HYDROGEN_SHARE = 0.1;

    private SurvivalController() {}

    /** How much of the normal oxygen the ship uses, less with a recycler fitted. */
    public static double oxygenUse(GameState s) {
        return Math.max(0.25, 1.0 - s.ship.fitting.sumStat("oxygenReduction"));
    }

    public static void update(GameState s, float dt) {
        ShipTanks tanks = s.ship.tanks;
        if (!StationRest.isResting(s)) drainTanks(s, dt);
        WarpDrive.burn(s, dt);
        for (ShipTanks.Tank tank : ShipTanks.Tank.values()) tanks.refillIfEmpty(tank, s.ship.inventory);
        WarpDrive.checkFuel(s);
        WarpDrive.checkArrival(s);
        forgetUsedUpCargo(s);

        if (tanks.isEmpty(ShipTanks.Tank.OXYGEN)) {
            enter(s, Peril.DEAD);
        } else if (tanks.isEmpty(ShipTanks.Tank.HYDROGEN)) {
            enter(s, Peril.STRANDED);
        }
    }

    /** Oxygen always; hydrogen while the ship moves, less in orbit and more on the afterburner. */
    private static void drainTanks(GameState s, float dt) {
        SurvivalRules.Burn burn = ItemCatalog.get().survival.burn();
        ShipTanks tanks = s.ship.tanks;
        tanks.drain(ShipTanks.Tank.OXYGEN, oxygenUse(s) * dt / burn.oxygenSeconds());
        if (!s.ship.isMoving()) return;
        double rate = s.ship.isAfterburning() ? burn.afterburnerRate() : 1.0;
        if (s.ship.autopilot.isInOrbit()) rate *= ORBIT_HYDROGEN_SHARE;
        tanks.drain(ShipTanks.Tank.HYDROGEN, rate * dt / burn.hydrogenSeconds());
    }

    static void enter(GameState s, Peril peril) {
        s.peril = peril;
        s.ship.setWarping(false);
        s.availableSaves = SaveManager.listSaveNames();
        s.saveScroll = 0;
        s.menuSubMode = null;
        s.galaxyMapOpen = false;
    }

    /** A stack the tanks have emptied must not stay held by a drag or the split dialog. */
    private static void forgetUsedUpCargo(GameState s) {
        if (isUsedUp(s.draggingItem)) {
            s.draggingItem = null;
            s.splitSourceItem = null;
            s.draggingFromInventory = null;
        }
        if (isUsedUp(s.splitDialogTarget)) {
            s.splitDialogTarget = null;
            s.splitDialogInventory = null;
        }
    }

    private static boolean isUsedUp(ShipInventory.CargoItem item) {
        return item != null && item.count <= 0;
    }

    /** Credits a rescue would cost now. */
    public static int rescueFee(GameState s) {
        return (int) Math.round(s.credits * ItemCatalog.get().survival.rescue().creditsShare());
    }

    /** Tows the ship to a station, takes the payment and refills the hydrogen tank. */
    public static void rescue(GameState s) {
        int fee = rescueFee(s);
        s.credits -= fee;
        // Nothing may stay in hand, or in the split dialog, once the cargo is taken.
        s.putDownDraggedCargo();
        s.splitDialogTarget = null;
        s.splitDialogInventory = null;
        s.ship.inventory.items.removeIf(SurvivalController::isForfeit);
        s.ship.inventory.selectedItem = null;
        towToStation(s);
        s.ship.tanks.setLevel(ShipTanks.Tank.HYDROGEN, 1.0);
        s.peril = Peril.NONE;
        s.setStatus("RESCUED TO " + s.activeStation.name + " FOR " + fee + " CR");
    }

    public static boolean isForfeit(ShipInventory.CargoItem item) {
        SurvivalRules rules = ItemCatalog.get().survival;
        boolean essential = item.id.equals(rules.fuelItem(ShipTanks.Tank.OXYGEN))
            || item.id.equals(rules.fuelItem(ShipTanks.Tank.HYDROGEN));
        return !essential && rules.rescue().forfeits().contains(item.kind);
    }

    /** The station a rescue would take the ship to: the nearest one here, or else one at home. */
    static void towToStation(GameState s) {
        if (s.starSystem.marketStations.isEmpty()) {
            s.jumpToSystem(s.galaxyMap.findById(HOME_SYSTEM));
            s.starSystem.update(0f);
        }
        StarSystem.MarketStation station = s.starSystem.marketStations.stream()
            .min(Comparator.comparingDouble(st -> st.position.distance(s.ship.position)))
            .orElseThrow();
        s.ship.position.set(station.position).add(new Vector3f(0f, 0f, station.radius + RESCUE_DISTANCE));
        s.ship.velocity.zero();
        s.ship.autopilot.disengage();
        s.cameraFocus.returnToShip();
        s.activeStation = station;
    }
}
