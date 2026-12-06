package spaceinc.ui.company;

import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A window laid out once a frame as lines of text and buttons, top to bottom, so that drawing
 * it and clicking it agree on where everything is.
 */
public final class Page {
    public static final float MARGIN = 22f;
    static final float LINE = 17f;
    public static final float GAP = 8f;
    static final float BUTTON_W = 150f;
    static final float BUTTON_H = 24f;
    static final HudOverlay.Rgba BACK = new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.96f);

    record Line(float x, float y, float scale, String text, HudOverlay.Rgba color) {}

    record Button(WindowRect rect, String label, HudOverlay.Rgba edge, Consumer<GameState> action) {}

    final float x;
    final float width;
    private final float top;
    private float y;
    final List<Line> lines = new ArrayList<>();
    final List<Button> buttons = new ArrayList<>();

    public Page(float x, float top, float width) {
        this.x = x;
        this.top = top;
        this.width = width;
        this.y = top + MARGIN;
    }

    /** One line of text at the left, moving down a line. */
    public Page text(String text, float scale, HudOverlay.Rgba color) {
        lines.add(new Line(x + MARGIN, y, scale, text, color));
        y += LINE * Math.max(1f, scale / 1.25f);
        return this;
    }

    /** A button at the right of the line about to be written. */
    public Page button(int fromRight, String label, HudOverlay.Rgba edge, Consumer<GameState> action) {
        float bx = x + width - MARGIN - (fromRight + 1) * BUTTON_W - fromRight * GAP;
        buttons.add(new Button(new WindowRect(bx, y - 4f, BUTTON_W, BUTTON_H), label, edge, action));
        return this;
    }

    public Page gap(float height) {
        y += height;
        return this;
    }

    /** The whole window, as tall as what has been laid out, moved up to fit on the screen. */
    public WindowRect area() {
        return new WindowRect(x, top, width, y - top + MARGIN);
    }

    /** Characters of text at this scale that fit across, short of the buttons. */
    public int chars(float scale, boolean besideButtons) {
        float room = width - MARGIN * 2f - (besideButtons ? BUTTON_W * 2f + GAP * 2f : 0f);
        return (int) (room / (6f * scale));
    }

    public void draw(HudOverlay hud, String title, String hint) {
        WindowRect a = area();
        hud.drawRect(a.x(), a.y(), a.width(), a.height(), BACK);
        hud.drawRect(a.x(), a.y(), a.width(), 2f, HudOverlay.CYAN);
        hud.drawText(a.x() + MARGIN, a.y() + 16f, 1.75f, title, HudOverlay.CYAN);
        float hintX = a.x() + a.width() - MARGIN - HudOverlay.textWidth(hint, 1.2f);
        hud.drawText(hintX, a.y() + 20f, 1.2f, hint, HudOverlay.MUTED);
        for (Line l : lines) hud.drawText(l.x(), l.y(), l.scale(), l.text(), l.color());
        for (Button b : buttons) drawButton(hud, b);
    }

    private static void drawButton(HudOverlay hud, Button b) {
        WindowRect r = b.rect();
        hud.drawRect(r.x(), r.y(), r.width(), r.height(), new HudOverlay.Rgba(0.08f, 0.11f, 0.17f, 0.95f));
        hud.drawRect(r.x(), r.y(), r.width(), 2f, b.edge());
        hud.drawRect(r.x(), r.y() + r.height() - 2f, r.width(), 2f, b.edge());
        float textX = r.x() + (r.width() - HudOverlay.textWidth(b.label(), 1.2f)) * 0.5f;
        hud.drawText(textX, r.y() + 8f, 1.2f, b.label(), b.edge());
    }

    /** Where the button with this label is, or null if there is none. */
    public WindowRect buttonRect(String label) {
        return buttons.stream().filter(b -> b.label().equals(label)).map(Button::rect).findFirst().orElse(null);
    }

    /** Runs the button under the point. @return true if there was one */
    public boolean press(GameState s, float px, float py) {
        for (Button b : buttons) {
            if (b.rect().contains(px, py)) {
                b.action().accept(s);
                return true;
            }
        }
        return false;
    }
}
