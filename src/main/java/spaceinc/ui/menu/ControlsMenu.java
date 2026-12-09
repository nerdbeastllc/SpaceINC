package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

import java.util.List;

/**
 * The pause menu's controls screen: every key and mouse control in the game, in one
 * place, so the main screen need not carry them.
 */
public final class ControlsMenu {
    public static final String MODE = "CONTROLS";

    /** Keys or a mouse action, and what they do. */
    public record Binding(String keys, String action) {}

    /** A heading and the controls under it. */
    public record Section(String title, List<Binding> bindings) {}

    static final List<Section> LEFT = List.of(
        new Section("FLIGHT", List.of(
            new Binding("W A S D / ARROWS", "THRUST"),
            new Binding("SHIFT", "AFTERBURNER"),
            new Binding("X", "WARP DRIVE ON / OFF"),
            new Binding("J", "JUMP THROUGH SELECTED GATE"))),
        new Section("CAMERA", List.of(
            new Binding("LEFT CLICK", "SELECT A TARGET"),
            new Binding("RIGHT-DRAG / Q E", "ORBIT THE CAMERA"),
            new Binding("SCROLL", "ZOOM"),
            new Binding("TAB / SHIFT+TAB", "NEXT / PREVIOUS FOCUS"))),
        new Section("COMBAT", List.of(
            new Binding("T", "LOCK THE NEAREST TARGET"),
            new Binding("G", "WEAPONS FIRE / HOLD"),
            new Binding("O", "ORBIT THE TARGET"),
            new Binding("K", "KEEP AT RANGE"),
            new Binding("R", "USE A HULL REPAIR KIT"),
            new Binding("P", "PAY A TRIBUTE DEMAND"))),
        new Section("COMPANY", List.of(
            new Binding("L", "COMMS LOG"),
            new Binding("N", "FACTIONS"),
            new Binding("HOLD V", "SCAN OR SURVEY"))));

    static final List<Section> RIGHT = List.of(
        new Section("WINDOWS", List.of(
            new Binding("I", "CARGO HOLD"),
            new Binding("F", "SHIP FITTING"),
            new Binding("C", "FLEET COMMAND"),
            new Binding("B", "BUILD MENU"),
            new Binding("H", "CONTRACTS"),
            new Binding("U", "ARCHIVE"),
            new Binding("M", "GALAXY MAP"),
            new Binding("ESC", "MENU, OR CLOSE A WINDOW"))),
        new Section("GALAXY MAP", List.of(
            new Binding("CLICK A STAR / 1-9", "JUMP WITH THE XENON DRIVE"),
            new Binding("RIGHT-DRAG", "PAN"),
            new Binding("SCROLL", "ZOOM"))),
        new Section("CARGO", List.of(
            new Binding("DRAG", "MOVE A STACK"),
            new Binding("SHIFT+DRAG", "MOVE HALF A STACK"),
            new Binding("CTRL+CLICK", "SPLIT A STACK"))),
        new Section("REFINERY", List.of(
            new Binding("DRAG / WHEEL", "SCROLL"),
            new Binding("SHIFT+WHEEL", "SCROLL SIDEWAYS"))));

    static final float PANEL_W = 780f;
    static final float PANEL_H = 530f;
    private static final float MARGIN = 24f;
    /** Where the columns start, down from the panel's top. */
    static final float COLUMNS_Y = 52f;
    static final float COLUMN_W = (PANEL_W - MARGIN * 2f) / 2f;
    static final float INDENT = 8f;
    static final float KEYS_W = 150f;
    private static final float HEADING_LINE = 20f;
    private static final float LINE = 18f;
    private static final float HEADING_GAP = 8f;
    static final float TEXT = 1.3f;

    private ControlsMenu() {}

    static void open(GameState s) {
        s.menuSubMode = MODE;
    }

    /** Every section, left column first. */
    public static List<Section> sections() {
        return java.util.stream.Stream.concat(LEFT.stream(), RIGHT.stream()).toList();
    }

    private static WindowRect panel(GameState s) {
        return new WindowRect((s.winWidth - PANEL_W) * 0.5f, (s.winHeight - PANEL_H) * 0.5f, PANEL_W, PANEL_H);
    }

    static WindowRect backButton(GameState s) {
        WindowRect panel = panel(s);
        return new WindowRect(panel.x() + 18f, panel.y() + PANEL_H - 48f, PANEL_W - 36f, 34f);
    }

    static void draw(HudOverlay hud, GameState s) {
        WindowRect panel = panel(s);
        hud.drawRect(panel.x(), panel.y(), PANEL_W, PANEL_H, new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.96f));
        hud.drawRect(panel.x(), panel.y(), PANEL_W, 2, HudOverlay.CYAN);
        hud.drawText(panel.x() + MARGIN, panel.y() + 16, 1.75f, "CONTROLS", HudOverlay.CYAN);
        float top = panel.y() + COLUMNS_Y;
        drawColumn(hud, LEFT, panel.x() + MARGIN, top);
        drawColumn(hud, RIGHT, panel.x() + MARGIN + COLUMN_W, top);
        MenuButton.draw(hud, backButton(s), "BACK", MenuButton.Style.NORMAL);
    }

    private static void drawColumn(HudOverlay hud, List<Section> sections, float x, float y) {
        float at = y;
        for (Section section : sections) {
            hud.drawText(x, at, 1.4f, section.title(), HudOverlay.GOLD);
            at += HEADING_LINE;
            for (Binding binding : section.bindings()) {
                hud.drawText(x + INDENT, at, TEXT, binding.keys(), HudOverlay.WHITE);
                hud.drawText(x + INDENT + KEYS_W, at, TEXT, binding.action(), HudOverlay.MUTED);
                at += LINE;
            }
            at += HEADING_GAP;
        }
    }

    /** How far down a column of these sections reaches. */
    static float height(List<Section> sections) {
        float height = 0f;
        for (Section section : sections) height += HEADING_LINE + section.bindings().size() * LINE + HEADING_GAP;
        return height;
    }

    static void click(GameState s, float x, float y) {
        if (backButton(s).contains(x, y)) s.menuSubMode = null;
    }
}
