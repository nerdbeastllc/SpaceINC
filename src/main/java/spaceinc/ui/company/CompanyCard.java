package spaceinc.ui.company;

import spaceinc.company.Company;
import spaceinc.config.CompanyRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.story.StoryWindowState;

import java.util.List;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER;

/**
 * The card where the company's name and livery are chosen: offered once at the livery rank,
 * and opened again from the contracts window. Typing goes to the name; a swatch picks colours.
 */
public final class CompanyCard {
    static final float WIDTH = 720f;
    static final float HEIGHT = 330f;
    static final int PER_ROW = 4;
    static final float SWATCH_W = 150f;
    static final float SWATCH_H = 54f;
    static final float SWATCH_GAP = 14f;

    private CompanyCard() {}

    public static void open(GameState s) {
        StoryWindowState w = s.storyWindows;
        w.companyCardOpen = true;
        w.nameInput = s.company.name();
    }

    static WindowRect area(GameState s) {
        return new WindowRect((s.winWidth - WIDTH) * 0.5f, (s.winHeight - HEIGHT) * 0.5f, WIDTH, HEIGHT);
    }

    static WindowRect swatch(GameState s, int index) {
        WindowRect a = area(s);
        float x = a.x() + Page.MARGIN + (index % PER_ROW) * (SWATCH_W + SWATCH_GAP);
        float y = a.y() + 120f + (index / PER_ROW) * (SWATCH_H + 26f);
        return new WindowRect(x, y, SWATCH_W, SWATCH_H);
    }

    static WindowRect doneButton(GameState s) {
        WindowRect a = area(s);
        return new WindowRect(a.x() + a.width() - Page.MARGIN - Page.BUTTON_W, a.y() + a.height() - 40f, Page.BUTTON_W, Page.BUTTON_H);
    }

    public static void draw(HudOverlay hud, GameState s) {
        if (!s.storyWindows.companyCardOpen) return;
        WindowRect a = area(s);
        hud.drawRect(a.x(), a.y(), a.width(), a.height(), Page.BACK);
        hud.drawRect(a.x(), a.y(), a.width(), 2f, HudOverlay.GOLD);
        hud.drawText(a.x() + Page.MARGIN, a.y() + 16f, 1.75f, "YOUR COMPANY", HudOverlay.GOLD);
        hud.drawText(a.x() + Page.MARGIN, a.y() + 50f, 1.2f, "THE REGISTRY WANTS A NAME, AND THE PAINT SHOP WANTS COLOURS.", HudOverlay.MUTED);
        hud.drawText(a.x() + Page.MARGIN, a.y() + 78f, 1.5f, "NAME: " + s.storyWindows.nameInput + "_", HudOverlay.WHITE);
        List<CompanyRules.Colours> liveries = s.company.rules.livery().liveries();
        for (int i = 0; i < liveries.size(); i++) drawSwatch(hud, s, i, liveries.get(i));
        WindowRect done = doneButton(s);
        hud.drawRect(done.x(), done.y(), done.width(), done.height(), new HudOverlay.Rgba(0.08f, 0.11f, 0.17f, 0.95f));
        hud.drawRect(done.x(), done.y(), done.width(), 2f, HudOverlay.GREEN);
        hud.drawText(done.x() + (done.width() - HudOverlay.textWidth("DONE", 1.2f)) * 0.5f, done.y() + 8f, 1.2f, "DONE", HudOverlay.GREEN);
        hud.drawText(a.x() + Page.MARGIN, done.y() + 8f, 1.15f, "TYPE TO RENAME · CLICK A LIVERY · ENTER TO SAVE", HudOverlay.MUTED);
    }

    private static void drawSwatch(HudOverlay hud, GameState s, int index, CompanyRules.Colours c) {
        WindowRect r = swatch(s, index);
        boolean chosen = s.company.livery() == index;
        if (chosen) hud.drawRect(r.x() - 3f, r.y() - 3f, r.width() + 6f, r.height() + 6f, HudOverlay.WHITE);
        hud.drawRect(r.x(), r.y(), r.width(), r.height(), rgba(c.primary()));
        hud.drawRect(r.x(), r.y() + r.height() - 12f, r.width(), 12f, rgba(c.trim()));
        hud.drawText(r.x(), r.y() + r.height() + 8f, 1.1f, c.name(), chosen ? HudOverlay.WHITE : HudOverlay.MUTED);
    }

    static HudOverlay.Rgba rgba(float[] c) {
        return new HudOverlay.Rgba(c[0], c[1], c[2], 1f);
    }

    /** A click while the card is open; the card takes every click. */
    public static boolean click(GameState s, float x, float y) {
        if (!s.storyWindows.companyCardOpen) return false;
        int count = s.company.rules.livery().liveries().size();
        for (int i = 0; i < count; i++) {
            if (swatch(s, i).contains(x, y)) s.company.chooseLivery(i);
        }
        if (doneButton(s).contains(x, y)) done(s);
        return true;
    }

    /** Typing on the card. @return true if the card took the character */
    public static boolean type(GameState s, int codepoint) {
        StoryWindowState w = s.storyWindows;
        if (!w.companyCardOpen) return false;
        boolean fits = w.nameInput.length() < s.company.rules.livery().nameLength();
        if (fits && codepoint >= 32 && codepoint < 127) w.nameInput += Character.toString(codepoint).toUpperCase(java.util.Locale.ROOT);
        return true;
    }

    /** Backspace and Enter on the card. @return true if the card took the key */
    public static boolean key(GameState s, int key) {
        StoryWindowState w = s.storyWindows;
        if (!w.companyCardOpen) return false;
        if (key == GLFW_KEY_BACKSPACE && !w.nameInput.isEmpty()) w.nameInput = w.nameInput.substring(0, w.nameInput.length() - 1);
        else if (key == GLFW_KEY_ENTER || key == GLFW_KEY_KP_ENTER) done(s);
        return key != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
    }

    /** Keeps the name and livery, and closes the card. */
    static void done(GameState s) {
        Company c = s.company;
        c.rename(s.storyWindows.nameInput);
        s.storyWindows.companyCardOpen = false;
        if (c.livery() != Company.NO_LIVERY) StoryEvents.raise(s, StoryEvent.LIVERY_CHOSEN);
        s.setStatus("COMPANY: " + c.name());
    }
}
