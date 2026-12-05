package spaceinc.ui.story;

import spaceinc.game.GameState;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_H;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_L;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_N;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_U;

/** L opens the comms log, N the factions window, H the contracts window and U the Archive. */
public final class StoryKeys {
    private StoryKeys() {}

    /** @return true if the key was one of these */
    public static boolean press(GameState s, int key) {
        if (key == GLFW_KEY_L) CommsLogWindow.toggle(s);
        else if (key == GLFW_KEY_N) FactionsWindow.toggle(s);
        else if (key == GLFW_KEY_H) spaceinc.ui.company.ContractsWindow.toggle(s);
        else if (key == GLFW_KEY_U) spaceinc.ui.discovery.ArchiveWindow.toggle(s);
        else return false;
        return true;
    }
}
