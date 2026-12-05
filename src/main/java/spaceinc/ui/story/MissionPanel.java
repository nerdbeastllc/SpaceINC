package spaceinc.ui.story;

import spaceinc.config.MissionRules;
import spaceinc.game.GameState;
import spaceinc.story.Mission;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

import java.util.ArrayList;
import java.util.List;

/**
 * A story mission on the objective panel, in its poster's colour: the offer (TAKE IT or NOT NOW),
 * then the step under way with DROP, DELIVER at a delivery's station, and a choice's buttons.
 */
final class MissionPanel {
    private static final float PAD = 12f;
    private static final float HEADER = 24f;
    private static final float LINE = 16f;
    private static final float TEXT = 1.35f;
    private static final float BUTTON_HEIGHT = 26f;
    private static final float RIGHT_WIDTH = 150f;
    private static final float GAP = 8f;
    private static final HudOverlay.Rgba ARMED = HudOverlay.GOLD;

    private MissionPanel() {}

    static void draw(HudOverlay hud, GameState s, Mission m) {
        List<String> lines = lines(m);
        WindowRect panel = panel(lines.size());
        String poster = m.rules().poster();
        hud.drawRect(panel.x(), panel.y(), panel.width(), panel.height(), new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.88f));
        hud.drawRect(panel.x(), panel.y(), 4f, panel.height(), SpeakerStyle.color(poster, 1f));
        float x = ObjectivePanel.X + PAD + 4f;
        hud.drawText(x, ObjectivePanel.TOP + PAD, 1.5f, title(m), SpeakerStyle.color(poster, 1f));
        float at = ObjectivePanel.TOP + PAD + HEADER;
        for (String line : lines) {
            hud.drawText(x, at, TEXT, line, HudOverlay.WHITE);
            at += LINE;
        }
        for (Button b : buttons(s, m)) b.draw(hud);
    }

    /** A click on the panel. True if it landed on the panel. */
    static boolean click(GameState s, Mission m, float x, float y) {
        if (!panel(lines(m).size()).contains(x, y)) return false;
        boolean armed = s.storyWindows.skipArmed;
        s.storyWindows.skipArmed = false;
        for (Button b : buttons(s, m)) {
            if (b.rect().contains(x, y)) press(s, b.action(), armed);
        }
        return true;
    }

    private static void press(GameState s, String action, boolean armed) {
        switch (action) {
            case TAKE -> s.setStatus(s.story.missions.take(s, s.story.missions.shown().id()));
            case NOT_NOW -> s.story.missions.putOff();
            case DELIVER -> s.setStatus(s.story.missions.deliver(s));
            case DROP -> {
                if (armed) s.story.missions.drop(s);
                else s.storyWindows.skipArmed = true;
            }
            default -> s.setStatus(s.story.missions.press(s, action));
        }
    }

    static float bottom(Mission m) {
        return ObjectivePanel.TOP + panel(lines(m).size()).height() + 8f;
    }

    static String title(Mission m) {
        MissionRules.Mission r = m.rules();
        if (m.status() == Mission.Status.OFFERED) return SpeakerStyle.of(r.poster()).name() + ": " + r.name();
        return r.name() + " " + m.stepNumber() + " / " + r.steps().size();
    }

    static List<String> lines(Mission m) {
        List<String> lines = new ArrayList<>(TextWrap.lines(m.objective(), ObjectivePanel.lineChars()));
        MissionRules.Step now = m.current();
        if (now != null && now.choice() != null) {
            for (MissionRules.Option o : now.choice().options()) {
                lines.addAll(TextWrap.lines(o.label() + ": " + o.text(), ObjectivePanel.lineChars()));
            }
        }
        return lines;
    }

    private static WindowRect panel(int rows) {
        return new WindowRect(ObjectivePanel.X, ObjectivePanel.TOP, ObjectivePanel.WIDTH, PAD * 3f + HEADER + rows * LINE + BUTTON_HEIGHT);
    }

    static final String TAKE = "#TAKE";
    static final String NOT_NOW = "#NOT_NOW";
    static final String DELIVER = "#DELIVER";
    static final String DROP = "#DROP";

    /** One button: where it is, what it says, its colour, and what pressing it does. */
    record Button(WindowRect rect, String label, HudOverlay.Rgba edge, String action) {
        void draw(HudOverlay hud) {
            hud.drawRect(rect.x(), rect.y(), rect.width(), rect.height(), new HudOverlay.Rgba(0.08f, 0.11f, 0.17f, 0.95f));
            hud.drawRect(rect.x(), rect.y(), rect.width(), 2f, edge);
            hud.drawRect(rect.x(), rect.y() + rect.height() - 2f, rect.width(), 2f, edge);
            float textX = rect.x() + (rect.width() - HudOverlay.textWidth(label, 1.3f)) * 0.5f;
            hud.drawText(textX, rect.y() + 8f, 1.3f, label, edge);
        }
    }

    /** The buttons the mission shows now, left to right. */
    static List<Button> buttons(GameState s, Mission m) {
        float y = ObjectivePanel.TOP + PAD * 2f + HEADER + lines(m).size() * LINE;
        float left = ObjectivePanel.X + PAD + 4f;
        WindowRect right = new WindowRect(ObjectivePanel.X + ObjectivePanel.WIDTH - PAD - RIGHT_WIDTH, y, RIGHT_WIDTH, BUTTON_HEIGHT);
        List<Button> buttons = new ArrayList<>();
        if (m.status() == Mission.Status.OFFERED) {
            buttons.add(new Button(new WindowRect(left, y, RIGHT_WIDTH, BUTTON_HEIGHT), "TAKE IT", HudOverlay.GREEN, TAKE));
            buttons.add(new Button(right, "NOT NOW", HudOverlay.MUTED, NOT_NOW));
            return buttons;
        }
        MissionRules.Step now = m.current();
        if (now != null && now.choice() != null) addOptions(buttons, m, now.choice(), new WindowRect(left, y, right.x() - GAP - left, BUTTON_HEIGHT));
        else if (m.canDeliver(s)) buttons.add(new Button(new WindowRect(left, y, RIGHT_WIDTH, BUTTON_HEIGHT), "DELIVER", HudOverlay.GREEN, DELIVER));
        String drop = s.storyWindows.skipArmed ? "DROP? CLICK AGAIN" : "DROP";
        buttons.add(new Button(right, drop, HudOverlay.MUTED, DROP));
        return buttons;
    }

    private static void addOptions(List<Button> buttons, Mission m, MissionRules.Choice choice, WindowRect row) {
        int n = choice.options().size();
        float width = (row.width() - GAP * (n - 1)) / n;
        for (int i = 0; i < n; i++) {
            MissionRules.Option o = choice.options().get(i);
            boolean armed = o.id().equals(m.armed());
            WindowRect at = new WindowRect(row.x() + i * (width + GAP), row.y(), width, row.height());
            buttons.add(new Button(at, armed ? "SURE? AGAIN" : o.label(), armed ? ARMED : HudOverlay.CYAN, o.id()));
        }
    }
}
