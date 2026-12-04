package spaceinc.ui.story;

import spaceinc.config.CommsRules;
import spaceinc.game.GameState;
import spaceinc.story.CommsMessage;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.objectlist.ObjectListLayout;

import java.util.List;

/**
 * The card a character's message shows on, at the bottom of the screen, just right of the tank
 * gauges and the warp button so it never covers them: the speaker's name and title in their
 * colour, then what they said.
 */
public final class CommsCard {
    /** Right of the tank gauges (18 + 410) and the warp button beside them (8 + 92), with a gap. */
    static final float X = 540f;
    /** The card's width when there is room; it narrows to end before the system objects list. */
    static final float WIDTH = 560f;
    /** The narrowest the card gets, on a small window. */
    static final float MIN_WIDTH = 360f;
    private static final float LIST_GAP = 12f;
    /** The card's bottom edge, up from the window's bottom. */
    static final float ABOVE_BOTTOM = 100f;
    static final float TEXT = 1.35f;
    static final float LINE = 15f;
    private static final float PAD = 12f;
    private static final float HEADER = 22f;
    /** Seconds the card takes to fade in. */
    private static final double FADE_IN = 0.25;

    private CommsCard() {}

    /** Characters of text that fit on one line of the card at its widest. */
    static int lineChars() {
        return lineChars(WIDTH);
    }

    /** Characters of text that fit on one line of a card this wide. */
    static int lineChars(float width) {
        return (int) ((width - PAD * 2f - 6f) / (6f * TEXT));
    }

    /** How wide the card is: as wide as it can be without reaching the system objects list. */
    static float width(GameState s) {
        float room = ObjectListLayout.of(s).x() - LIST_GAP - X;
        return Math.clamp(room, MIN_WIDTH, WIDTH);
    }

    public static void draw(HudOverlay hud, GameState s) {
        CommsMessage message = s.story.comms.showing();
        if (message == null || s.galaxyMapOpen) return;
        float width = width(s);
        List<String> lines = TextWrap.lines(message.text(), lineChars(width));
        float height = PAD * 2f + HEADER + lines.size() * LINE;
        float y = s.winHeight - ABOVE_BOTTOM - height;
        float alpha = (float) Math.min(1.0, s.story.comms.shownFor() / FADE_IN);
        hud.drawRect(X, y, width, height, new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.90f * alpha));
        hud.drawRect(X, y, 4f, height, SpeakerStyle.color(message.speaker(), alpha));
        CommsRules.Speaker speaker = SpeakerStyle.of(message.speaker());
        hud.drawText(X + PAD + 4f, y + PAD, 1.5f, speaker.name(), SpeakerStyle.color(message.speaker(), alpha));
        float titleX = X + PAD + 4f + HudOverlay.textWidth(speaker.name(), 1.5f) + 12f;
        hud.drawText(titleX, y + PAD + 1.5f, 1.2f, speaker.title(), new HudOverlay.Rgba(0.65f, 0.72f, 0.82f, 0.9f * alpha));
        float at = y + PAD + HEADER;
        for (String line : lines) {
            hud.drawText(X + PAD + 4f, at, TEXT, line, new HudOverlay.Rgba(0.95f, 0.98f, 1.00f, alpha));
            at += LINE;
        }
    }
}
