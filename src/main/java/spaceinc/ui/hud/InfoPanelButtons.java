package spaceinc.ui.hud;

import spaceinc.drones.Drone;
import spaceinc.drones.FleetCommand;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.ui.inventory.InventoryUiController;

import java.util.ArrayList;
import java.util.List;

/**
 * The navigation buttons in the top right corner of the info panel: "Go To" and
 * "Look At" for objects in space, and "Look At Ship" whenever the camera is on
 * something else. Draws them and handles clicks on them.
 */
public final class InfoPanelButtons {
    private static final float WIDTH = 110f;
    private static final float NARROW_WIDTH = 64f;
    private static final float HEIGHT = 28f;
    private static final float GAP = 6f;
    private static final float RIGHT_MARGIN = 32f;
    private static final float FIRST_ROW = 26f;
    private static final float SECOND_ROW = 58f;
    private static final float TEXT_SCALE = 1.35f;

    private static final HudOverlay.Rgba GO_FILL = new HudOverlay.Rgba(0.08f, 0.26f, 0.20f, 0.95f);
    private static final HudOverlay.Rgba LOOK_FILL = new HudOverlay.Rgba(0.09f, 0.20f, 0.28f, 0.95f);

    private record Bounds(float x, float y, float width) {}

    private record Style(HudOverlay.Rgba fill, HudOverlay.Rgba edge) {}

    private record Button(String label, Bounds at, Style style, Runnable action) {}

    private static final Style GO_STYLE = new Style(GO_FILL, HudOverlay.GREEN);
    private static final Style LOOK_STYLE = new Style(LOOK_FILL, HudOverlay.CYAN);

    private InfoPanelButtons() {}

    /** The buttons on screen right now. */
    private static List<Button> offered(GameState s) {
        List<Button> buttons = new ArrayList<>();
        float right = s.winWidth - RIGHT_MARGIN;
        TargetInfo target = s.selectedTarget;
        boolean away = !s.cameraFocus.isOnShip();
        if (away) {
            buttons.add(new Button("LOOK AT SHIP", new Bounds(right - WIDTH, SECOND_ROW, WIDTH), LOOK_STYLE,
                () -> lookAtShip(s)));
        }
        if (target == null || !target.isInSpace()) return buttons;

        buttons.add(new Button("GO TO", new Bounds(right - WIDTH, FIRST_ROW, WIDTH), GO_STYLE,
            () -> goTo(s, target)));
        if (!s.cameraFocus.isViewing(target.getPosition())) {
            // Shares the second row, narrower, when "Look At Ship" is already there.
            Bounds at = away
                ? new Bounds(right - WIDTH - GAP - NARROW_WIDTH, SECOND_ROW, NARROW_WIDTH)
                : new Bounds(right - WIDTH, SECOND_ROW, WIDTH);
            buttons.add(new Button("LOOK AT", at, LOOK_STYLE, () -> lookAt(s, target)));
        }
        return buttons;
    }

    private static void goTo(GameState s, TargetInfo target) {
        if (target.drone != null && target.drone.state == Drone.State.DISABLED) {
            FleetCommand.flyToTow(s, target.drone);
            return;
        }
        s.ship.autopilot.engage(target);
        s.setStatus("AUTOPILOT: HEADING TO " + target.name);
    }

    private static void lookAt(GameState s, TargetInfo target) {
        s.cameraFocus.lookAt(target);
        s.setStatus("CAMERA FOCUS: " + target.name);
    }

    private static void lookAtShip(GameState s) {
        s.cameraFocus.returnToShip();
        s.setStatus("CAMERA FOCUS: " + s.cameraFocus.name());
    }

    static void draw(HudOverlay hud, GameState s) {
        for (Button b : offered(s)) {
            Bounds at = b.at();
            hud.drawRect(at.x(), at.y(), at.width(), HEIGHT, b.style().fill());
            hud.drawRect(at.x(), at.y(), at.width(), 1.5f, b.style().edge());
            // Each character is six units wide, the last without its one unit of spacing.
            float textWidth = (b.label().length() * 6f - 1f) * TEXT_SCALE;
            hud.drawText(at.x() + (at.width() - textWidth) * 0.5f, at.y() + 10, TEXT_SCALE, b.label(), HudOverlay.WHITE);
        }
    }

    /** Returns true if the click was on one of the buttons. */
    public static boolean click(GameState s, float mouseX, float mouseY) {
        for (Button b : offered(s)) {
            Bounds at = b.at();
            if (InventoryUiController.hitRect(mouseX, mouseY, at.x(), at.y(), at.width(), HEIGHT)) {
                b.action().run();
                return true;
            }
        }
        return false;
    }
}
