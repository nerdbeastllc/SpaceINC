package spaceinc.ui.menu;

import spaceinc.game.GameState;

import java.io.IOException;
import java.util.List;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Input for the license and notices screen, and the player's acceptance of the agreement.
 */
public final class LegalController {
    private static final int WHEEL_LINES = 3;

    private LegalController() {}

    /** Puts up the agreement unless the player has accepted this version of it. */
    public static void requireAcceptanceIfNeeded(GameState s) {
        if (s.settings.acceptedAgreement() < LegalDocuments.agreementVersion()) {
            s.legal.open(LegalState.Mode.ACCEPT);
        }
    }

    /** The lines of the document being shown, fitted to the screen. */
    static List<String> lines(GameState s) {
        return LegalDocuments.wrap(LegalDocuments.text(s.legal.page), LegalLayout.of(s).lineLength());
    }

    static int clampedScroll(GameState s, int lineCount) {
        int last = Math.max(0, lineCount - LegalLayout.of(s).visibleLines());
        return Math.max(0, Math.min(last, s.legal.scroll));
    }

    private static void scrollBy(GameState s, int lines) {
        s.legal.scroll += lines;
        s.legal.scroll = clampedScroll(s, lines(s).size());
    }

    public static void scroll(GameState s, double wheel) {
        scrollBy(s, -(int) Math.signum(wheel) * WHEEL_LINES);
    }

    public static void key(GameState s, int key) {
        int page = LegalLayout.of(s).visibleLines() - 1;
        switch (key) {
            case GLFW_KEY_UP -> scrollBy(s, -1);
            case GLFW_KEY_DOWN -> scrollBy(s, 1);
            case GLFW_KEY_PAGE_UP -> scrollBy(s, -page);
            case GLFW_KEY_PAGE_DOWN -> scrollBy(s, page);
            case GLFW_KEY_ESCAPE -> back(s);
            default -> { }
        }
    }

    /** Leaves the screen, which is only allowed when it was opened from the menu. */
    private static void back(GameState s) {
        if (s.legal.mode == LegalState.Mode.ABOUT) s.legal.close();
    }

    /** Returns false if the player declined the agreement, so the game should close. */
    public static boolean click(GameState s, float x, float y) {
        LegalLayout at = LegalLayout.of(s);
        pickTab(s, at, x, y);
        if (s.legal.mode == LegalState.Mode.ABOUT) {
            clickBack(s, at, x, y);
            return true;
        }
        if (at.acceptButton().contains(x, y)) accept(s);
        return !at.declineButton().contains(x, y);
    }

    private static void pickTab(GameState s, LegalLayout at, float x, float y) {
        for (LegalState.Page page : LegalState.Page.values()) {
            if (at.tab(page.ordinal()).contains(x, y)) s.legal.show(page);
        }
    }

    private static void clickBack(GameState s, LegalLayout at, float x, float y) {
        if (at.backButton().contains(x, y)) back(s);
    }

    /** If the acceptance cannot be saved the player is simply asked again next time. */
    private static void accept(GameState s) {
        s.settings.setAcceptedAgreement(LegalDocuments.agreementVersion());
        s.legal.close();
        try {
            s.settings.save();
        } catch (IOException e) {
            s.setStatus("COULD NOT SAVE SETTINGS: " + e.getMessage());
        }
    }
}
