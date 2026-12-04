package spaceinc.ui.company;

import spaceinc.company.ContractStations;
import spaceinc.game.GameState;
import spaceinc.ship.StationRepair;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

/** The CONTRACTS button beside REPAIR on a Trade Exchange's card: it opens the station's contract board. */
public final class ContractsButton {
    private static final float GAP = 8f;
    private static final float WIDTH = StationRepair.CARD_WIDTH - StationRepair.BUTTON_LEFT * 2 - StationRepair.BUTTON_WIDTH - GAP;
    static final String LABEL = "CONTRACTS";

    private ContractsButton() {}

    private static boolean isOffered(GameState s) {
        return StationRepair.isOffered(s) && ContractStations.hasBoard(s.selectedTarget.marketStation.id);
    }

    static WindowRect button(GameState s) {
        float cardX = s.winWidth - StationRepair.CARD_WIDTH - 18f;
        float x = cardX + StationRepair.BUTTON_LEFT + StationRepair.BUTTON_WIDTH + GAP;
        return new WindowRect(x, StationRepair.CARD_TOP + StationRepair.BUTTON_TOP, WIDTH, StationRepair.BUTTON_HEIGHT);
    }

    public static void draw(HudOverlay hud, GameState s) {
        if (!isOffered(s)) return;
        WindowRect b = button(s);
        hud.drawRect(b.x(), b.y(), b.width(), b.height(), new HudOverlay.Rgba(0.06f, 0.14f, 0.30f, 0.95f));
        hud.drawRect(b.x(), b.y(), b.width(), 1.5f, HudOverlay.CYAN);
        hud.drawText(b.x() + (b.width() - HudOverlay.textWidth(LABEL, 1.25f)) * 0.5f, b.y() + 9, 1.25f, LABEL, HudOverlay.WHITE);
    }

    /** Opens the station's board. @return true if the click was on the button */
    public static boolean click(GameState s, float mouseX, float mouseY) {
        if (!isOffered(s) || !button(s).contains(mouseX, mouseY)) return false;
        ContractsWindow.openAt(s, s.selectedTarget.marketStation.id);
        return true;
    }
}
