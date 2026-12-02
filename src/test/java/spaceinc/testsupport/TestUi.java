package spaceinc.testsupport;

import spaceinc.game.GameState;
import spaceinc.ui.UiController;
import spaceinc.ui.WindowRect;

import java.util.HashSet;
import java.util.Set;

import static org.lwjgl.glfw.GLFW.GLFW_PRESS;
import static org.lwjgl.glfw.GLFW.GLFW_RELEASE;

/**
 * Plays the part of the mouse and keyboard, without a window.
 */
public final class TestUi {
    final GameState state;
    /** GLFW codes of the keys being held. */
    public final Set<Integer> held = new HashSet<>();
    /** Set when the interface asks for the game to close. */
    public boolean quit = false;
    public final UiController ui;

    public TestUi(GameState state) {
        this.state = state;
        this.ui = new UiController(state, held::contains, () -> quit = true);
    }

    public void press(float x, float y) {
        ui.handleMouseMove(x, y);
        ui.handleLeftButton(GLFW_PRESS, 0, x, y);
    }

    public void release(float x, float y) {
        ui.handleLeftButton(GLFW_RELEASE, 0, x, y);
    }

    public void click(float x, float y) {
        press(x, y);
        release(x, y);
    }

    /** Clicks the middle of an area. */
    public void click(WindowRect area) {
        click(area.x() + area.width() * 0.5f, area.y() + area.height() * 0.5f);
    }

    public void drag(float fromX, float fromY, float toX, float toY) {
        press(fromX, fromY);
        ui.handleMouseMove((fromX + toX) * 0.5f, (fromY + toY) * 0.5f);
        ui.handleMouseMove(toX, toY);
        release(toX, toY);
    }

    public void rightClick(float x, float y) {
        ui.handleRightButton(GLFW_PRESS, x, y);
        ui.handleRightButton(GLFW_RELEASE, x, y);
    }

    public void key(int code) {
        ui.handleKeyPress(code, 0);
    }

    public void type(String text) {
        text.chars().forEach(ui::handleCharInput);
    }
}
