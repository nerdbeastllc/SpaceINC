package spaceinc;

/**
 * Mending the ship's hull at a station, for credits. The button is on the station's
 * info card, below the market buttons; the ship has to be close enough to trade.
 */
final class StationRepair {
    /** The height of a station's info card, with room for the repair button. */
    static final float CARD_HEIGHT = 184f;
    private static final float CARD_WIDTH = 590f;
    private static final float CARD_TOP = 18f;
    private static final float BUTTON_LEFT = 14f;
    private static final float BUTTON_TOP = 140f;
    private static final float BUTTON_WIDTH = 300f;
    private static final float BUTTON_HEIGHT = 30f;

    private StationRepair() {}

    /** Credits to mend all of the hull. */
    static int fullCost(Ship ship) {
        return (int) Math.ceil(ship.hitpoints.hullDamage() * CombatRules.get().repairCreditsPerHp());
    }

    /**
     * Mends as much hull as the player's credits pay for, and charges for it.
     *
     * @return the hull points mended
     */
    static double repair(GameState s) {
        double perHp = CombatRules.get().repairCreditsPerHp();
        double affordable = Math.floor(s.credits / perHp);
        double mended = s.ship.hitpoints.repairHull(affordable);
        int charge = Math.min(s.credits, (int) Math.ceil(mended * perHp));
        s.credits -= charge;
        return mended;
    }

    private static boolean isOffered(GameState s) {
        return s.selectedTarget != null && s.selectedTarget.marketStation != null;
    }

    private static boolean inRange(GameState s) {
        return s.selectedTarget.getPosition().distance(s.ship.position) <= StorageWindow.TRANSFER_RANGE;
    }

    private static WindowRect button(GameState s) {
        float cardX = s.winWidth - CARD_WIDTH - 18f;
        return new WindowRect(cardX + BUTTON_LEFT, CARD_TOP + BUTTON_TOP, BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    static String label(Ship ship) {
        if (ship.hitpoints.hullDamage() <= 0.0) return "HULL INTACT: NO REPAIR NEEDED";
        return String.format("REPAIR HULL (%.0f HP): %d CR", Math.ceil(ship.hitpoints.hullDamage()), fullCost(ship));
    }

    static void draw(HudOverlay hud, GameState s) {
        if (!isOffered(s)) return;
        WindowRect b = button(s);
        boolean damaged = s.ship.hitpoints.hullDamage() > 0.0;
        HudOverlay.Rgba accent = damaged ? HudOverlay.GREEN : HudOverlay.MUTED;
        hud.drawRect(b.x(), b.y(), b.width(), b.height(), new HudOverlay.Rgba(0.09f, 0.20f, 0.28f, 0.95f));
        hud.drawRect(b.x(), b.y(), b.width(), 1.5f, accent);
        hud.drawText(b.x() + 10, b.y() + 9, 1.25f, label(s.ship), damaged ? HudOverlay.WHITE : HudOverlay.MUTED);
    }

    /** Returns true if the click was on the repair button. */
    static boolean click(GameState s, float mouseX, float mouseY) {
        if (!isOffered(s)) return false;
        WindowRect b = button(s);
        if (!InventoryUiController.hitRect(mouseX, mouseY, b.x(), b.y(), b.width(), b.height())) return false;
        s.setStatus(outcome(s));
        return true;
    }

    private static String outcome(GameState s) {
        if (s.ship.hitpoints.hullDamage() <= 0.0) return "HULL INTACT: NO REPAIR NEEDED";
        if (!inRange(s)) {
            return String.format("APPROACH <= %.1f KM TO REPAIR AT %s", StorageWindow.TRANSFER_RANGE,
                s.selectedTarget.name);
        }
        int before = s.credits;
        double mended = repair(s);
        if (mended <= 0.0) return "NOT ENOUGH CREDITS TO REPAIR";
        String rest = s.ship.hitpoints.hullDamage() > 0.0 ? " (CREDITS RAN OUT)" : "";
        return String.format("REPAIRED %.0f HULL FOR %d CR%s", mended, before - s.credits, rest);
    }
}
