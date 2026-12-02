package spaceinc.ui.hud;

import spaceinc.combat.allies.FederationPatrol;
import spaceinc.combat.threat.ThreatDirector;
import spaceinc.config.ThreatRules;
import spaceinc.game.GameState;
import spaceinc.ship.StationRepair;
import spaceinc.ui.WindowRect;
import spaceinc.ui.inventory.StorageWindow;

/**
 * The button beside the repair button on a core station's card that buys a Federation
 * patrol contract for the system: patrols answer raiders twice as fast for a few hours.
 */
public final class PatrolContractButton {
    private static final float GAP = 8f;
    private static final float WIDTH = StationRepair.CARD_WIDTH - StationRepair.BUTTON_LEFT * 2 - StationRepair.BUTTON_WIDTH - GAP;

    private PatrolContractButton() {}

    private static boolean isOffered(GameState s) {
        return StationRepair.isOffered(s) && ThreatDirector.isCore(s);
    }

    static WindowRect button(GameState s) {
        float cardX = s.winWidth - StationRepair.CARD_WIDTH - 18f;
        float x = cardX + StationRepair.BUTTON_LEFT + StationRepair.BUTTON_WIDTH + GAP;
        return new WindowRect(x, StationRepair.CARD_TOP + StationRepair.BUTTON_TOP, WIDTH, StationRepair.BUTTON_HEIGHT);
    }

    /** "PATROLS: 20000 CR", or how long a running contract has left. */
    public static String label(GameState s) {
        FederationPatrol patrol = s.combat.patrol;
        if (!patrol.hasContract(s)) return "PATROLS: " + ThreatRules.get().patrol().contract().credits() + " CR";
        double left = patrol.contractUntil.get(s.currentSystemId) - s.playClock.seconds();
        return String.format("PATROLS 2X: %d MIN", (long) Math.ceil(left / 60.0));
    }

    static void draw(HudOverlay hud, GameState s) {
        if (!isOffered(s)) return;
        WindowRect b = button(s);
        hud.drawRect(b.x(), b.y(), b.width(), b.height(), new HudOverlay.Rgba(0.06f, 0.14f, 0.30f, 0.95f));
        hud.drawRect(b.x(), b.y(), b.width(), 1.5f, HudOverlay.CYAN);
        hud.drawText(b.x() + 10, b.y() + 9, 1.25f, label(s), HudOverlay.WHITE);
    }

    /** Returns true if the click was on the button. */
    public static boolean click(GameState s, float mouseX, float mouseY) {
        if (!isOffered(s) || !button(s).contains(mouseX, mouseY)) return false;
        s.setStatus(outcome(s));
        return true;
    }

    private static String outcome(GameState s) {
        if (!StationRepair.inRange(s)) {
            return String.format("APPROACH <= %.1f KM TO HIRE PATROLS AT %s", StorageWindow.TRANSFER_RANGE,
                s.selectedTarget.name);
        }
        ThreatRules.Contract contract = ThreatRules.get().patrol().contract();
        if (!s.combat.patrol.buyContract(s)) return "NOT ENOUGH CREDITS FOR A PATROL CONTRACT";
        return String.format("PATROL CONTRACT: FEDERATION PATROLS ANSWER TWICE AS FAST FOR %.0f H (-%d CR)",
            contract.hours(), contract.credits());
    }
}
