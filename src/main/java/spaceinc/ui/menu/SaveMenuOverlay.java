package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.save.SaveManager;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

/**
 * Draws the save screen and the question asked before a save is replaced.
 */
final class SaveMenuOverlay {
    private static final HudOverlay.Rgba PANEL = new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.97f);
    private static final HudOverlay.Rgba FIELD = new HudOverlay.Rgba(0.06f, 0.09f, 0.14f, 0.95f);
    private static final HudOverlay.Rgba ROW = new HudOverlay.Rgba(0.08f, 0.14f, 0.22f, 0.95f);
    private static final HudOverlay.Rgba CHOSEN = new HudOverlay.Rgba(0.14f, 0.32f, 0.44f, 0.98f);
    private static final HudOverlay.Rgba SAFE = new HudOverlay.Rgba(0.10f, 0.28f, 0.34f, 0.95f);
    private static final HudOverlay.Rgba DANGER = new HudOverlay.Rgba(0.46f, 0.10f, 0.10f, 0.97f);

    private SaveMenuOverlay() {}

    static void draw(HudOverlay hud, GameState s) {
        if (s.saveToOverwrite != null) drawConfirmation(hud, s);
        else drawSaveScreen(hud, s);
    }

    private static void drawSaveScreen(HudOverlay hud, GameState s) {
        WindowRect panel = SaveMenu.panel(s);
        float x = panel.x() + 18, y = panel.y();
        drawPanel(hud, panel, HudOverlay.CYAN);
        hud.drawText(x, y + 16, 1.75f, "SAVE GAME", HudOverlay.CYAN);
        hud.drawText(x, y + 44, 1.3f, "SAVE FILE NAME:", HudOverlay.MUTED);

        WindowRect box = SaveMenu.nameBox(s);
        hud.drawRect(box.x(), box.y(), box.width(), box.height(), FIELD);
        hud.drawRect(box.x(), box.y(), box.width(), 1.5f, HudOverlay.CYAN);
        hud.drawText(box.x() + 10, box.y() + 10, 1.55f, s.saveNameInput + "_", HudOverlay.WHITE);

        drawSaveList(hud, s, new HudOverlay.Pos(x, y));
        drawButton(hud, SaveMenu.saveButton(s), "SAVE", SAFE);
        drawButton(hud, SaveMenu.cancelButton(s), "CANCEL", ROW);
    }

    private static void drawSaveList(HudOverlay hud, GameState s, HudOverlay.Pos origin) {
        if (s.availableSaves.isEmpty()) {
            hud.drawText(origin.x, origin.y + 110, 1.3f, "NO SAVED GAMES YET", HudOverlay.MUTED);
            return;
        }
        hud.drawText(origin.x, origin.y + 110, 1.3f, "OR PICK A SAVED GAME TO OVERWRITE:", HudOverlay.MUTED);
        String typed = SaveManager.sanitizeFileName(s.saveNameInput);
        SaveList list = SaveMenu.list(s);
        for (int i = 0; i < list.visibleRows(s); i++) {
            String name = list.nameInRow(s, i);
            boolean chosen = name.equalsIgnoreCase(typed);
            WindowRect row = list.area(i);
            hud.drawRect(row.x(), row.y(), row.width(), row.height(), chosen ? CHOSEN : ROW);
            hud.drawText(row.x() + 10, row.y() + 9, 1.45f, name + ".PB", chosen ? HudOverlay.GOLD : HudOverlay.WHITE);
        }
        hud.drawText(origin.x, origin.y + 312, 1.2f, list.moreText(s), HudOverlay.CYAN);
    }

    private static void drawConfirmation(HudOverlay hud, GameState s) {
        WindowRect panel = SaveMenu.confirmationPanel(s);
        float x = panel.x() + 18, y = panel.y();
        drawPanel(hud, panel, HudOverlay.GOLD);
        hud.drawText(x, y + 16, 1.75f, "OVERWRITE THIS SAVE?", HudOverlay.GOLD);
        hud.drawText(x, y + 54, 1.55f, s.saveToOverwrite + ".PB", HudOverlay.WHITE);
        hud.drawText(x, y + 84, 1.3f, "THE EARLIER SAVED GAME WILL BE LOST.", HudOverlay.MUTED);
        drawButton(hud, SaveMenu.keepButton(s), "CANCEL", SAFE);
        drawButton(hud, SaveMenu.overwriteButton(s), "OVERWRITE", DANGER);
    }

    private static void drawPanel(HudOverlay hud, WindowRect panel, HudOverlay.Rgba accent) {
        hud.drawRect(panel.x(), panel.y(), panel.width(), panel.height(), PANEL);
        hud.drawRect(panel.x(), panel.y(), panel.width(), 2, accent);
    }

    private static void drawButton(HudOverlay hud, WindowRect at, String label, HudOverlay.Rgba fill) {
        hud.drawRect(at.x(), at.y(), at.width(), at.height(), fill);
        hud.drawRect(at.x(), at.y(), at.width(), 1.5f, HudOverlay.CYAN);
        float textWidth = (label.length() * 6f - 1f) * 1.5f;
        hud.drawText(at.x() + (at.width() - textWidth) * 0.5f, at.y() + 10, 1.5f, label, HudOverlay.WHITE);
    }
}
