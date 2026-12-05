package spaceinc.ui.story;

import spaceinc.game.GameState;
import spaceinc.story.CommsMessage;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

import java.util.List;

/** Everything said on comms, newest first, with when it was said. The wheel scrolls it. */
public final class CommsLogWindow {
    static final float WIDTH = 760f;
    static final float HEIGHT = 560f;
    static final float TEXT = 1.3f;
    static final float LINE = 15f;
    /** Space between messages. */
    static final float GAP = 10f;

    private CommsLogWindow() {}

    public static void toggle(GameState s) {
        StoryWindowState w = s.storyWindows;
        w.logOpen = !w.logOpen;
        w.factionsOpen = false;
        w.contractsOpen = false;
        w.archiveOpen = false;
        w.logScroll = 0;
    }

    /** Scrolls the log while it is open. @return true if the wheel was used */
    public static boolean scroll(GameState s, double yoff) {
        StoryWindowState w = s.storyWindows;
        if (!w.logOpen) return false;
        int most = Math.max(0, s.story.log.newestFirst().size() - 1);
        w.logScroll = Math.max(0, Math.min(most, w.logScroll - (int) Math.signum(yoff)));
        return true;
    }

    /** "1:05" for an hour and five minutes of play, "0:42" for 42 minutes. */
    static String when(double seconds) {
        long minutes = (long) (seconds / 60.0);
        return String.format("%d:%02d", minutes / 60, minutes % 60);
    }

    static int lineChars() {
        return (int) ((WIDTH - StoryPanel.MARGIN * 2f - 70f) / (6f * TEXT));
    }

    public static void draw(HudOverlay hud, GameState s) {
        if (!s.storyWindows.logOpen) return;
        WindowRect panel = StoryPanel.area(s, WIDTH, HEIGHT);
        StoryPanel.frame(hud, panel, "COMMS LOG", "L TO CLOSE // WHEEL TO SCROLL");
        List<CommsMessage> messages = s.story.log.newestFirst();
        float x = panel.x() + StoryPanel.MARGIN;
        float y = panel.y() + StoryPanel.CONTENT_Y;
        if (messages.isEmpty()) {
            hud.drawText(x, y, TEXT, "NOTHING ON COMMS YET", StoryPanel.MUTED);
            return;
        }
        float bottom = panel.y() + panel.height() - StoryPanel.MARGIN;
        for (int i = s.storyWindows.logScroll; i < messages.size() && y < bottom; i++) {
            y = drawMessage(hud, messages.get(i), new HudOverlay.Pos(x, y), bottom) + GAP;
        }
    }

    /** @return where the message ends */
    private static float drawMessage(HudOverlay hud, CommsMessage m, HudOverlay.Pos at, float bottom) {
        hud.drawText(at.x, at.y, 1.2f, when(m.at()), StoryPanel.MUTED);
        float textX = at.x + 70f;
        hud.drawText(textX, at.y, TEXT, SpeakerStyle.of(m.speaker()).name(), SpeakerStyle.color(m.speaker(), 1f));
        float y = at.y + LINE;
        for (String line : TextWrap.lines(m.text(), lineChars())) {
            if (y + LINE > bottom) break;
            hud.drawText(textX, y, TEXT, line, HudOverlay.WHITE);
            y += LINE;
        }
        return y;
    }
}
