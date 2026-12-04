package spaceinc.ui.console;

import spaceinc.game.GameState;
import spaceinc.ui.hud.HudOverlay;

import java.util.List;

/** The console: a see-through panel across the top of the screen, drawn over everything else. */
public final class ConsoleOverlay {
    private static final HudOverlay.Rgba PANEL = new HudOverlay.Rgba(0.02f, 0.04f, 0.07f, 0.82f);
    private static final float SCALE = 1.6f;
    private static final float LINE_HEIGHT = 16f;
    private static final float PAD = 12f;

    private ConsoleOverlay() {}

    public static void draw(HudOverlay hud, GameState s) {
        DevConsole console = s.console;
        if (!console.isOpen()) return;
        float height = PAD * 2 + LINE_HEIGHT * (DevConsole.MAX_LINES + 1) + 6f;
        hud.drawRect(0, 0, s.winWidth, height, PANEL);
        hud.drawRect(0, height - 2f, s.winWidth, 2f, HudOverlay.CYAN);

        List<String> lines = console.lines();
        float y = PAD + LINE_HEIGHT * (DevConsole.MAX_LINES - lines.size());
        for (String line : lines) {
            hud.drawText(PAD, y, SCALE, line, line.startsWith("> ") ? HudOverlay.CYAN : HudOverlay.MUTED);
            y += LINE_HEIGHT;
        }
        boolean caret = ((long) (s.currentElapsed * 2.0)) % 2 == 0;
        String prompt = "> " + console.input() + (caret ? "_" : "");
        hud.drawText(PAD, y + 6f, SCALE, prompt, HudOverlay.WHITE);
        String cheats = console.cheatsOn() ? "CHEATS ON" : "CHEATS OFF";
        float width = HudOverlay.textWidth(cheats, SCALE);
        hud.drawText(s.winWidth - PAD - width, PAD, SCALE, cheats, console.cheatsOn() ? HudOverlay.GOLD : HudOverlay.MUTED);
    }
}
