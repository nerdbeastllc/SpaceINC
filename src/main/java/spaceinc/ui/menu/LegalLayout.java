package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;

/**
 * Where everything is on the license and notices screen: a panel in the middle of the
 * window with a heading, a tab for each document, the text, and buttons underneath.
 */
public record LegalLayout(float x, float y, float width, float height) {
    static final float MARGIN = 24f;
    static final float TEXT = 1.5f;
    static final float LINE_HEIGHT = 18f;
    private static final float MAX_WIDTH = 900f;
    private static final float MAX_HEIGHT = 760f;
    private static final float TABS_TOP = 100f;
    private static final float TEXT_TOP = 146f;
    /** Room under the text for the scroll note and the buttons. */
    private static final float FOOTER_HEIGHT = 96f;
    private static final float GAP = 12f;

    public static LegalLayout of(GameState s) {
        float width = Math.min(MAX_WIDTH, s.winWidth - 40f);
        float height = Math.min(MAX_HEIGHT, s.winHeight - 40f);
        return new LegalLayout((s.winWidth - width) * 0.5f, (s.winHeight - height) * 0.5f, width, height);
    }

    WindowRect tab(int index) {
        float tabWidth = (width - MARGIN * 2f - GAP * 2f) / 3f;
        return new WindowRect(x + MARGIN + index * (tabWidth + GAP), y + TABS_TOP, tabWidth, 30f);
    }

    float textTop() {
        return y + TEXT_TOP;
    }

    int visibleLines() {
        return Math.max(1, (int) ((height - TEXT_TOP - FOOTER_HEIGHT) / LINE_HEIGHT));
    }

    /** Characters that fit across the text, leaving room for the scroll bar. */
    int lineLength() {
        return Math.max(1, (int) ((width - MARGIN * 2f - 16f) / (6f * TEXT)));
    }

    WindowRect scrollTrack() {
        return new WindowRect(x + width - MARGIN - 6f, textTop(), 6f, visibleLines() * LINE_HEIGHT);
    }

    float scrollNoteY() {
        return y + height - 74f;
    }

    public WindowRect acceptButton() {
        return button(x + MARGIN);
    }

    public WindowRect declineButton() {
        return button(x + width - MARGIN - buttonWidth());
    }

    WindowRect backButton() {
        return button(x + (width - buttonWidth()) * 0.5f);
    }

    private float buttonWidth() {
        return (width - MARGIN * 2f - GAP) * 0.5f;
    }

    private WindowRect button(float left) {
        return new WindowRect(left, y + height - 52f, buttonWidth(), 34f);
    }
}
