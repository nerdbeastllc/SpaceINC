package spaceinc.ui.menu;

import spaceinc.game.GameLoader;
import spaceinc.game.GameState;
import spaceinc.save.SaveManager;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.inventory.InventoryUiController;

/**
 * The pause menu's load screen: draws it and handles its mouse input.
 */
public final class LoadMenu {
    public static final String MODE = "LOAD";
    private static final int ROWS = 6;
    private static final float WIDTH = 400f;
    private static final float HEIGHT = 340f;
    private static final float MARGIN = 18f;

    private LoadMenu() {}

    static void open(GameState s) {
        s.availableSaves = SaveManager.listSaveNames();
        s.saveScroll = 0;
        s.menuSubMode = MODE;
    }

    static SaveList list(GameState s) {
        return new SaveList(ROWS, position -> within(s, 56f + position * 36f, 32f));
    }

    static WindowRect backButton(GameState s) {
        return within(s, HEIGHT - 48f, 34f);
    }

    static void click(GameState s, float x, float y) {
        WindowRect back = backButton(s);
        list(s).clicked(s, x, y).ifPresentOrElse(
            name -> GameLoader.load(s, name),
            () -> {
                if (InventoryUiController.hitRect(x, y, back.x(), back.y(), back.width(), back.height())) {
                    s.menuSubMode = null;
                }
            });
    }

    static void draw(HudOverlay hud, GameState s) {
        float x = (s.winWidth - WIDTH) * 0.5f, y = (s.winHeight - HEIGHT) * 0.5f;
        hud.drawRect(x, y, WIDTH, HEIGHT, new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.96f));
        hud.drawRect(x, y, WIDTH, 2, HudOverlay.CYAN);
        hud.drawText(x + MARGIN, y + 16, 1.75f, "LOAD GAME", HudOverlay.CYAN);
        drawSaves(hud, s, new HudOverlay.Pos(x, y));

        WindowRect back = backButton(s);
        hud.drawRect(back.x(), back.y(), back.width(), back.height(), new HudOverlay.Rgba(0.16f, 0.10f, 0.12f, 0.95f));
        hud.drawText(x + 162, back.y() + 10, 1.5f, "BACK", HudOverlay.MUTED);
    }

    private static void drawSaves(HudOverlay hud, GameState s, HudOverlay.Pos panel) {
        if (s.availableSaves.isEmpty()) {
            hud.drawText(panel.x + 22, panel.y + 70, 1.4f, "NO SAVE FILES FOUND IN SAVES/", HudOverlay.MUTED);
            return;
        }
        SaveList list = list(s);
        for (int i = 0; i < list.visibleRows(s); i++) {
            WindowRect row = list.area(i);
            hud.drawRect(row.x(), row.y(), row.width(), row.height(), new HudOverlay.Rgba(0.08f, 0.14f, 0.22f, 0.95f));
            hud.drawRect(row.x(), row.y(), row.width(), 1.5f, HudOverlay.CYAN);
            hud.drawText(row.x() + 10, row.y() + 9, 1.45f, list.nameInRow(s, i) + ".PB", HudOverlay.WHITE);
        }
        hud.drawText(panel.x + MARGIN, panel.y + 275, 1.1f, list.moreText(s), HudOverlay.CYAN);
    }

    /** A strip across the panel, this far below its top. */
    private static WindowRect within(GameState s, float fromTop, float height) {
        float x = (s.winWidth - WIDTH) * 0.5f, y = (s.winHeight - HEIGHT) * 0.5f;
        return new WindowRect(x + MARGIN, y + fromTop, WIDTH - MARGIN * 2f, height);
    }
}
