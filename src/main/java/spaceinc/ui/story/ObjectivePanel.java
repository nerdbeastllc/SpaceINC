package spaceinc.ui.story;

import spaceinc.config.InductionRules;
import spaceinc.game.GameState;
import spaceinc.story.Induction;
import spaceinc.story.Mission;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

import java.util.List;

/**
 * LEDGER's tour on the HUD, under the system panel at the top left: the offer to take it, then
 * the step the player is on, then, once the tour is complete, the next goal, until the player
 * closes the panel or reaches the goal. It shows one tour at a time: see Tours.shown. A story
 * mission on offer or under way takes the panel whenever no tour is on offer or under way.
 */
public final class ObjectivePanel {
    static final float X = 18f;
    static final float TOP = 148f;
    static final float WIDTH = 560f;
    private static final float PAD = 12f;
    private static final float HEADER = 24f;
    private static final float LINE = 16f;
    private static final float TEXT = 1.35f;
    private static final float BUTTON_HEIGHT = 26f;
    private static final float SKIP_WIDTH = 150f;
    private static final float TAKE_WIDTH = 230f;
    private static final String SPEAKER = "LEDGER";

    private ObjectivePanel() {}

    /** Characters of objective text that fit on one line. */
    static int lineChars() {
        return (int) ((WIDTH - PAD * 2f - 6f) / (6f * TEXT));
    }

    public static void draw(HudOverlay hud, GameState s) {
        Mission mission = mission(s);
        if (mission != null && !s.galaxyMapOpen) {
            MissionPanel.draw(hud, s, mission);
            return;
        }
        if (directiveShown(s)) {
            DirectivePanel.draw(hud, s);
            return;
        }
        if (hidden(s)) return;
        Induction tour = s.story.tours.shown();
        List<String> lines = lines(tour);
        WindowRect panel = panel(lines.size());
        hud.drawRect(panel.x(), panel.y(), panel.width(), panel.height(), new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.88f));
        hud.drawRect(panel.x(), panel.y(), 4f, panel.height(), SpeakerStyle.color(SPEAKER, 1f));
        hud.drawText(X + PAD + 4f, TOP + PAD, 1.5f, title(tour), SpeakerStyle.color(SPEAKER, 1f));
        float at = TOP + PAD + HEADER;
        for (String line : lines) {
            hud.drawText(X + PAD + 4f, at, TEXT, line, HudOverlay.WHITE);
            at += LINE;
        }
        if (tour.status() == Induction.Status.OFFERED) button(hud, takeButton(s), tour.panel().takeLabel(), HudOverlay.GREEN);
        boolean finished = tour.status() == Induction.Status.HOMEWORK;
        button(hud, rightButton(s), rightLabel(s), finished ? HudOverlay.GREEN : HudOverlay.MUTED);
    }

    /**
     * A click on the panel: takes or skips the tour, or puts the homework away. True if the
     * click landed on the panel.
     */
    public static boolean click(GameState s, float x, float y) {
        Mission mission = mission(s);
        if (mission != null && !s.galaxyMapOpen) return MissionPanel.click(s, mission, x, y);
        if (hidden(s)) return false;
        Induction tour = s.story.tours.shown();
        if (!panel(lines(tour).size()).contains(x, y)) return false;
        boolean armed = s.storyWindows.skipArmed;
        s.storyWindows.skipArmed = false;
        if (tour.status() == Induction.Status.OFFERED && takeButton(s).contains(x, y)) tour.take(s);
        else if (rightButton(s).contains(x, y)) pressRight(s, tour, armed);
        return true;
    }

    private static void pressRight(GameState s, Induction tour, boolean armed) {
        switch (tour.status()) {
            case OFFERED -> tour.skip(s);
            case RUNNING -> {
                if (armed) tour.skip(s);
                else s.storyWindows.skipArmed = true;
            }
            case HOMEWORK -> tour.dismiss();
            default -> { }
        }
    }

    /** Where the space under the panel starts: the panel's top when it is not shown. */
    public static float bottom(GameState s) {
        Mission mission = mission(s);
        if (mission != null && !s.galaxyMapOpen) return MissionPanel.bottom(mission);
        if (directiveShown(s)) return DirectivePanel.bottom(s);
        if (hidden(s)) return TOP;
        return TOP + panel(lines(s.story.tours.shown()).size()).height() + 8f;
    }

    /** The story mission the panel shows: one on offer or under way, while no tour is. */
    static Mission mission(GameState s) {
        Induction tour = s.story.tours.shown();
        return tour != null && tour.isActive() ? null : s.story.missions.shown();
    }

    /** The directive's panel, between THE CODES and the ending, while no tour or mission takes the place. */
    private static boolean directiveShown(GameState s) {
        return !s.galaxyMapOpen && s.story.tours.shown() == null && mission(s) == null && DirectivePanel.shown(s);
    }

    private static boolean hidden(GameState s) {
        return s.story.tours.shown() == null || s.galaxyMapOpen;
    }

    private static String title(Induction tour) {
        String name = tour.panel().name();
        return switch (tour.status()) {
            case OFFERED -> tour.panel().title();
            case RUNNING -> name + " " + tour.stepNumber() + " / " + tour.stepCount();
            default -> name + " COMPLETE";
        };
    }

    private static List<String> lines(Induction tour) {
        if (tour == null) return List.of();
        InductionRules.Step step = tour.current();
        String text = switch (tour.status()) {
            case OFFERED -> tour.panel().pitch();
            case RUNNING -> step == null ? "" : step.objective();
            default -> "WELL DONE. YOUR NEXT GOAL: " + tour.homework();
        };
        return TextWrap.lines(text, lineChars());
    }

    /** What the button at the right says. */
    static String rightLabel(GameState s) {
        return switch (s.story.tours.shown().status()) {
            case RUNNING -> s.storyWindows.skipArmed ? "SKIP? CLICK AGAIN" : "SKIP TOUR";
            case HOMEWORK -> "CLOSE";
            default -> "NO THANKS";
        };
    }

    private static WindowRect panel(int rows) {
        float height = PAD * 3f + HEADER + rows * LINE + BUTTON_HEIGHT;
        return new WindowRect(X, TOP, WIDTH, height);
    }

    private static float buttonsY(GameState s) {
        return TOP + PAD * 2f + HEADER + lines(s.story.tours.shown()).size() * LINE;
    }

    /** TAKE THE INDUCTION, shown while the tour is on offer. */
    static WindowRect takeButton(GameState s) {
        return new WindowRect(X + PAD + 4f, buttonsY(s), TAKE_WIDTH, BUTTON_HEIGHT);
    }

    /** The button at the right: NO THANKS, SKIP TOUR, or CLOSE once the tour is complete. */
    static WindowRect rightButton(GameState s) {
        return new WindowRect(X + WIDTH - PAD - SKIP_WIDTH, buttonsY(s), SKIP_WIDTH, BUTTON_HEIGHT);
    }

    private static void button(HudOverlay hud, WindowRect b, String label, HudOverlay.Rgba edge) {
        hud.drawRect(b.x(), b.y(), b.width(), b.height(), new HudOverlay.Rgba(0.08f, 0.11f, 0.17f, 0.95f));
        hud.drawRect(b.x(), b.y(), b.width(), 2f, edge);
        hud.drawRect(b.x(), b.y() + b.height() - 2f, b.width(), 2f, edge);
        float textX = b.x() + (b.width() - HudOverlay.textWidth(label, 1.3f)) * 0.5f;
        hud.drawText(textX, b.y() + 8f, 1.3f, label, edge);
    }
}
