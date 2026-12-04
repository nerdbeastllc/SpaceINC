package spaceinc.ui.console;

import spaceinc.game.GameState;

import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_GRAVE_ACCENT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_UP;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_WORLD_1;

/**
 * The developer console, for play testing: the ~ key drops it from the top of the screen, and
 * while it is open it takes every key. Cheats stay off until cheatMode is typed.
 */
public final class DevConsole {
    /** The most characters a command can have. */
    static final int MAX_INPUT = 80;
    /** How many lines of output the console keeps. */
    static final int MAX_LINES = 12;

    private boolean open;
    private boolean cheats;
    private String input = "";
    private final List<String> lines = new ArrayList<>();
    private final List<String> history = new ArrayList<>();
    private int recall;

    public boolean isOpen() {
        return open;
    }

    public boolean cheatsOn() {
        return cheats;
    }

    void setCheats(boolean on) {
        cheats = on;
    }

    /** What has been typed so far. */
    public String input() {
        return input;
    }

    /** The output, oldest first. */
    public List<String> lines() {
        return List.copyOf(lines);
    }

    /** The key above Tab: ` and ~ on a US keyboard, and the § key on some Mac keyboards. */
    public static boolean isToggleKey(int key) {
        return key == GLFW_KEY_GRAVE_ACCENT || key == GLFW_KEY_WORLD_1;
    }

    public void toggle() {
        open = !open;
        if (open && lines.isEmpty()) print("TYPE help FOR THE COMMANDS");
    }

    /** True if the console took the key: the ~ key always, and every key while it is open. */
    public boolean takesKey(GameState s, int key) {
        if (isToggleKey(key)) {
            toggle();
            return true;
        }
        if (!open) return false;
        key(s, key);
        return true;
    }

    /** True if the console took the typed character, which it does while it is open. */
    public boolean takesChar(int codepoint) {
        if (!open) return false;
        type(codepoint);
        return true;
    }

    void key(GameState s, int key) {
        switch (key) {
            case GLFW_KEY_ESCAPE -> open = false;
            case GLFW_KEY_BACKSPACE -> input = input.isEmpty() ? input : input.substring(0, input.length() - 1);
            case GLFW_KEY_ENTER, GLFW_KEY_KP_ENTER -> submit(s);
            case GLFW_KEY_UP -> recall(-1);
            case GLFW_KEY_DOWN -> recall(1);
            default -> { }
        }
    }

    /** Plain printable characters only; the ` and ~ that open the console are not typed. */
    void type(int codepoint) {
        boolean printable = codepoint >= ' ' && codepoint <= '}' && codepoint != '`';
        if (printable && input.length() < MAX_INPUT) input += (char) codepoint;
    }

    void submit(GameState s) {
        String line = input.trim();
        input = "";
        if (line.isEmpty()) return;
        history.add(line);
        recall = history.size();
        print("> " + line);
        for (String out : ConsoleCommands.run(s, this, line)) print(out);
    }

    /** Up and down step through the commands typed before. */
    private void recall(int step) {
        if (history.isEmpty()) return;
        recall = Math.clamp(recall + step, 0, history.size());
        input = recall == history.size() ? "" : history.get(recall);
    }

    void print(String line) {
        lines.add(line);
        if (lines.size() > MAX_LINES) lines.removeFirst();
    }

    void clear() {
        lines.clear();
    }
}
