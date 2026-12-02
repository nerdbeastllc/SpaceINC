package spaceinc.ui.menu;

/**
 * Whether the screen with the license agreement and notices is up, and what it shows.
 */
public final class LegalState {
    /** A document the screen can show, and its file under resources/legal. */
    enum Page {
        AGREEMENT("LICENSE AGREEMENT", "EULA.txt"),
        AI_CONTENT("AI CONTENT", "AI-CONTENT.txt"),
        THIRD_PARTY("THIRD PARTY", "THIRD-PARTY-NOTICES.txt");

        final String label;
        final String file;

        Page(String label, String file) {
            this.label = label;
            this.file = file;
        }
    }

    /** ACCEPT: the agreement must be accepted before playing. ABOUT: opened from the menu. */
    public enum Mode { CLOSED, ACCEPT, ABOUT }

    public Mode mode = Mode.CLOSED;
    Page page = Page.AGREEMENT;
    /** The first line of the document in view. */
    public int scroll = 0;

    public boolean isOpen() {
        return mode != Mode.CLOSED;
    }

    public void open(Mode newMode) {
        mode = newMode;
        show(Page.AGREEMENT);
    }

    void show(Page newPage) {
        page = newPage;
        scroll = 0;
    }

    void close() {
        mode = Mode.CLOSED;
    }
}
