package spaceinc.ui;

import spaceinc.game.GameState;
import spaceinc.ship.JumpController;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.world.GalaxyMap;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_1;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_9;

/**
 * Choosing a system on the galaxy map, by clicking its star or pressing its number,
 * jumps there with the xenon drive. The map stays open if the ship does not jump.
 */
final class GalaxyMapController {
    private GalaxyMapController() {}

    static void click(GameState s, float x, float y) {
        float mw = GalaxyMap.panelWidth(s.winWidth), mh = GalaxyMap.panelHeight(s.winHeight);
        WindowRect panel = GalaxyMap.panel(s.winWidth, s.winHeight);
        float mapCx = (s.winWidth - mw) * 0.5f + mw * 0.5f + s.mapPanX;
        float mapCy = (s.winHeight - mh) * 0.5f + mh * 0.54f + s.mapPanY;
        float scaleX = mw * 0.36f * s.mapZoom, scaleY = mh * 0.30f * s.mapZoom;
        float hitR = 26f * Math.max(0.75f, Math.min(1.8f, s.mapZoom));

        for (GalaxyMap.SystemNode node : s.galaxyMap.systems) {
            float nx = mapCx + node.mapX * scaleX, ny = mapCy + node.mapY * scaleY;
            // A star panned off the panel is not drawn, so it cannot be clicked either.
            if (!HudOverlay.isInsideMap(nx, ny, panel)) continue;
            if (Math.abs(x - nx) < hitR && Math.abs(y - ny) < hitR) {
                jump(s, node);
                return;
            }
        }
    }

    /** Returns true if the key was a system number pressed while the map was open. */
    static boolean pressNumberKey(GameState s, int key) {
        if (!s.galaxyMapOpen || !isNumberKey(key)) return false;
        int index = key - GLFW_KEY_1;
        if (index < s.galaxyMap.systems.size()) jump(s, s.galaxyMap.systems.get(index));
        return true;
    }

    private static boolean isNumberKey(int key) {
        return key >= GLFW_KEY_1 && key <= GLFW_KEY_9;
    }

    private static void jump(GameState s, GalaxyMap.SystemNode node) {
        if (JumpController.useDrive(s, node)) s.galaxyMapOpen = false;
    }
}
