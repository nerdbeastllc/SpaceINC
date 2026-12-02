package spaceinc.testsupport;

import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.fail;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL30.*;

/**
 * A HUD that also notes down what it is asked to draw, so that tests can read the screen
 * and find the buttons on it. It draws for real as well, into the hidden test window.
 */
public final class ScreenHud extends HudOverlay {
    /** A piece of text on screen. Each character is six units wide. */
    public record Label(float x, float y, float scale, String text, HudOverlay.Rgba color) {
        public WindowRect area() {
            return new WindowRect(x, y, (text.length() * 6f - 1f) * scale, 7f * scale);
        }

        public float middleX() {
            return x + area().width() * 0.5f;
        }

        public float middleY() {
            return y + area().height() * 0.5f;
        }
    }

    /** A rectangle drawn on its own, not as part of a letter. */
    public record Fill(WindowRect area, HudOverlay.Rgba color) {}

    public final List<Label> labels = new ArrayList<>();
    public final List<Fill> fills = new ArrayList<>();
    private boolean writing;
    /** Extra drawing a test wants done during the next frame, over the first panel. */
    public Runnable alsoDraw;

    @Override
    public void drawText(float x, float y, float scale, String text, HudOverlay.Rgba color) {
        labels.add(new Label(x, y, scale, text, color));
        writing = true;
        super.drawText(x, y, scale, text, color);
        writing = false;
    }

    @Override
    public void drawRect(float x, float y, float w, float h, HudOverlay.Rgba color) {
        if (!writing) fills.add(new Fill(new WindowRect(x, y, w, h), color));
        super.drawRect(x, y, w, h, color);
        Runnable extra = writing ? null : alsoDraw;
        if (extra != null) {
            alsoDraw = null;
            extra.run();
        }
    }

    /** Draws the whole HUD for this game over black, forgetting what was drawn before. */
    public ScreenHud show(GameState s) {
        labels.clear();
        fills.clear();
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glViewport(0, 0, s.winWidth, s.winHeight);
        glClearColor(0f, 0f, 0f, 1f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        render(s, 60);
        return this;
    }

    /** The picture of the HUD for this game, over black. */
    public BufferedImage picture(GameState s) {
        show(s);
        return Graphics.capture(s.winWidth, s.winHeight);
    }

    /** True if any text on screen contains this. */
    public boolean says(String part) {
        return find(part).isPresent();
    }

    /** The first text on screen containing this. */
    Optional<Label> find(String part) {
        return labels.stream().filter(l -> l.text().contains(part)).findFirst();
    }

    /** The first text containing this, which must be on screen. */
    public Label label(String part) {
        return find(part).orElseGet(() -> fail("Nothing on screen says '" + part + "', only " + texts()));
    }

    /** The text that is exactly this, which must be on screen; the topmost if several are. */
    public Label exactly(String text) {
        return labels.stream().filter(l -> l.text().equals(text)).reduce((under, over) -> over)
            .orElseGet(() -> fail("No text '" + text + "' on screen, only " + texts()));
    }

    public List<String> texts() {
        return labels.stream().map(Label::text).toList();
    }

    /** Clicks the middle of the text that is exactly this, as a player would. */
    public void click(TestUi ui, String text) {
        show(ui.state);
        Label found = exactly(text);
        ui.click(found.middleX(), found.middleY());
    }
}
