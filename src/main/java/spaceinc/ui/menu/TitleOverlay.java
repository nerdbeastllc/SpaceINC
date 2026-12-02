package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

/**
 * Draws the main menu over its picture of stars and planets, or the screen opened from it.
 */
public final class TitleOverlay {
    private static final HudOverlay.Rgba SHADE = new HudOverlay.Rgba(0.0f, 0.01f, 0.02f, 0.45f);
    private static final float NAME_SCALE = 7f;

    /** A line of text centred across the screen. */
    private record Line(float y, float scale, String text, HudOverlay.Rgba color) {}

    private TitleOverlay() {}

    public static void draw(HudOverlay hud, GameState s) {
        // The picture is dimmed only behind a screen, so that the screen stands out.
        if (s.menuSubMode != null) hud.drawRect(0, 0, s.winWidth, s.winHeight, SHADE);
        if (!MenuScreens.draw(hud, s)) drawMainMenu(hud, s);
        // A game that fails to load or save leaves this menu up, so say why here.
        if (!s.statusMsg.isEmpty()) {
            drawCentred(hud, s, new Line(s.winHeight - 52f, 1.4f, s.statusMsg, HudOverlay.GOLD));
        }
        drawCentred(hud, s, new Line(s.winHeight - 28f, 1.2f, LegalDocuments.COPYRIGHT, HudOverlay.MUTED));
    }

    private static void drawMainMenu(HudOverlay hud, GameState s) {
        float top = TitleMenu.button(s, TitleMenu.Item.CONTINUE).y();
        drawCentred(hud, s, new Line(top - 90f, NAME_SCALE, "SPACEINC", HudOverlay.CYAN));
        for (TitleMenu.Item item : TitleMenu.Item.values()) {
            MenuButton.draw(hud, TitleMenu.button(s, item), item.label, style(s, item));
        }
        if (s.continueSave == null) return;
        WindowRect resume = TitleMenu.button(s, TitleMenu.Item.CONTINUE);
        float width = (s.continueSave.length() * 6f - 1f) * 1.1f;
        hud.drawText(resume.x() + resume.width() - width - 12f, resume.y() + 16f, 1.1f, s.continueSave,
            HudOverlay.GOLD);
    }

    private static MenuButton.Style style(GameState s, TitleMenu.Item item) {
        if (!TitleMenu.isAvailable(s, item)) return MenuButton.Style.DISABLED;
        return item == TitleMenu.Item.QUIT ? MenuButton.Style.QUIT : MenuButton.Style.NORMAL;
    }

    private static void drawCentred(HudOverlay hud, GameState s, Line line) {
        float width = (line.text().length() * 6f - 1f) * line.scale();
        hud.drawText((s.winWidth - width) * 0.5f, line.y(), line.scale(), line.text(), line.color());
    }
}
