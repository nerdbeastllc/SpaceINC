package spaceinc.ui.company;

import spaceinc.company.Contract;
import spaceinc.game.GameState;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.story.ObjectivePanel;

import java.util.List;

/** The contracts the company holds, on the HUD under LEDGER's tour panel: one line each, with progress and time left. */
public final class ContractPanel {
    static final float X = 18f;
    static final float WIDTH = 560f;
    private static final float PAD = 10f;
    private static final float LINE = 16f;
    private static final float TEXT = 1.25f;
    static final HudOverlay.Rgba EDGE = new HudOverlay.Rgba(1.00f, 0.84f, 0.42f, 1f);

    private ContractPanel() {}

    public static void draw(HudOverlay hud, GameState s) {
        List<Contract> held = s.company.contracts.held();
        if (held.isEmpty() || s.galaxyMapOpen) return;
        float top = ObjectivePanel.bottom(s);
        float height = PAD * 2f + LINE * (held.size() + 1);
        hud.drawRect(X, top, WIDTH, height, new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.88f));
        hud.drawRect(X, top, 4f, height, EDGE);
        hud.drawText(X + PAD + 4f, top + PAD, 1.3f, "CONTRACTS · H", EDGE);
        float y = top + PAD + LINE;
        int chars = (int) ((WIDTH - PAD * 2f - 6f) / (6f * TEXT));
        for (Contract c : held) {
            String line = c.objective() + " · " + timeLeft(s, c);
            hud.drawText(X + PAD + 4f, y, TEXT, line.length() > chars ? line.substring(0, chars) : line, HudOverlay.WHITE);
            y += LINE;
        }
    }

    /** "41 MIN", "8 H 20 MIN", or "<1 MIN" in the last minute. */
    static String timeLeft(GameState s, Contract c) {
        double seconds = c.deadline() - s.playClock.seconds();
        if (seconds < 60.0) return "<1 MIN";
        return duration((long) Math.floor(seconds / 60.0));
    }

    /** Whole minutes as "41 MIN", "8 H" or "8 H 20 MIN". */
    static String duration(long minutes) {
        if (minutes < 60) return minutes + " MIN";
        long rest = minutes % 60;
        return minutes / 60 + " H" + (rest == 0 ? "" : " " + rest + " MIN");
    }
}
