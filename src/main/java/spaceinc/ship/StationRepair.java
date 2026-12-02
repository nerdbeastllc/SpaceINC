package spaceinc.ship;

import spaceinc.combat.allies.DroneDamage;
import spaceinc.config.CombatRules;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.inventory.InventoryUiController;
import spaceinc.ui.inventory.StorageWindow;

import java.util.List;

/**
 * Mending the ship's hull, and the drones with it, at a station for credits. The button
 * is on the station's info card, below the market buttons; the ship has to be close
 * enough to trade, and the drones close to the ship.
 */
public final class StationRepair {
    /** The height of a station's info card, with room for the repair button. */
    public static final float CARD_HEIGHT = 184f;
    /** km from the ship a drone may be and still be mended with it. */
    static final float DRONE_REACH = 20f;
    public static final float CARD_WIDTH = 590f;
    public static final float CARD_TOP = 18f;
    public static final float BUTTON_LEFT = 14f;
    public static final float BUTTON_TOP = 140f;
    public static final float BUTTON_WIDTH = 380f;
    public static final float BUTTON_HEIGHT = 30f;
    private static final String INTACT = "HULL INTACT: NO REPAIR NEEDED";

    private StationRepair() {}

    /** Credits to mend all of the ship's hull. */
    static int fullCost(Ship ship) {
        return cost(ship.hitpoints.hullDamage());
    }

    private static int cost(double hullDamage) {
        return (int) Math.ceil(hullDamage * CombatRules.get().repairCreditsPerHp());
    }

    /** The drones here, near the ship, with hull to mend. */
    static List<Drone> damagedDrones(GameState s) {
        return s.deployedDrones.stream()
            .filter(d -> d.systemId.equals(s.currentSystemId) && d.state != Drone.State.DISABLED)
            .filter(d -> d.hitpoints.hullDamage() > 0.0 && d.position.distance(s.ship.position) <= DRONE_REACH)
            .toList();
    }

    /** Hull damage of the ship and the drones near it. */
    static double totalDamage(GameState s) {
        return s.ship.hitpoints.hullDamage()
            + damagedDrones(s).stream().mapToDouble(d -> d.hitpoints.hullDamage()).sum();
    }

    /**
     * Mends as much hull as the player's credits pay for, the ship's first, then the
     * drones', and charges for it.
     *
     * @return the hull points mended
     */
    static double repair(GameState s) {
        double perHp = CombatRules.get().repairCreditsPerHp();
        double affordable = Math.floor(s.credits / perHp);
        double mended = s.ship.hitpoints.repairHull(affordable);
        for (Drone d : damagedDrones(s)) mended += DroneDamage.repair(d, affordable - mended);
        int charge = Math.min(s.credits, (int) Math.ceil(mended * perHp));
        s.credits -= charge;
        return mended;
    }

    public static boolean isOffered(GameState s) {
        return s.selectedTarget != null && s.selectedTarget.marketStation != null;
    }

    public static boolean inRange(GameState s) {
        return s.selectedTarget.getPosition().distance(s.ship.position) <= StorageWindow.TRANSFER_RANGE;
    }

    private static WindowRect button(GameState s) {
        float cardX = s.winWidth - CARD_WIDTH - 18f;
        return new WindowRect(cardX + BUTTON_LEFT, CARD_TOP + BUTTON_TOP, BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    /** The ship's repair alone. */
    static String label(Ship ship) {
        if (ship.hitpoints.hullDamage() <= 0.0) return INTACT;
        return String.format("REPAIR HULL (%.0f HP): %d CR", Math.ceil(ship.hitpoints.hullDamage()), fullCost(ship));
    }

    /** The ship's repair, and the drones' when any need it. */
    static String label(GameState s) {
        int drones = damagedDrones(s).size();
        if (drones == 0) return label(s.ship);
        double damage = totalDamage(s);
        return String.format("REPAIR %.0f HP (SHIP + %d DRONE%s): %d CR", Math.ceil(damage), drones,
            drones == 1 ? "" : "S", cost(damage));
    }

    public static void draw(HudOverlay hud, GameState s) {
        if (!isOffered(s)) return;
        WindowRect b = button(s);
        boolean damaged = totalDamage(s) > 0.0;
        HudOverlay.Rgba accent = damaged ? HudOverlay.GREEN : HudOverlay.MUTED;
        hud.drawRect(b.x(), b.y(), b.width(), b.height(), new HudOverlay.Rgba(0.09f, 0.20f, 0.28f, 0.95f));
        hud.drawRect(b.x(), b.y(), b.width(), 1.5f, accent);
        hud.drawText(b.x() + 10, b.y() + 9, 1.25f, label(s), damaged ? HudOverlay.WHITE : HudOverlay.MUTED);
    }

    /** Returns true if the click was on the repair button. */
    public static boolean click(GameState s, float mouseX, float mouseY) {
        if (!isOffered(s)) return false;
        WindowRect b = button(s);
        if (!InventoryUiController.hitRect(mouseX, mouseY, b.x(), b.y(), b.width(), b.height())) return false;
        s.setStatus(outcome(s));
        return true;
    }

    private static String outcome(GameState s) {
        if (totalDamage(s) <= 0.0) return INTACT;
        if (!inRange(s)) {
            return String.format("APPROACH <= %.1f KM TO REPAIR AT %s", StorageWindow.TRANSFER_RANGE,
                s.selectedTarget.name);
        }
        int before = s.credits;
        double mended = repair(s);
        if (mended <= 0.0) return "NOT ENOUGH CREDITS TO REPAIR";
        String rest = totalDamage(s) > 0.0 ? " (CREDITS RAN OUT)" : "";
        return String.format("REPAIRED %.0f HULL FOR %d CR%s", mended, before - s.credits, rest);
    }
}
