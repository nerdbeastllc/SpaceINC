package spaceinc.ui.hud;

import spaceinc.drones.Drone;
import spaceinc.drones.FleetCommand;
import spaceinc.drones.logistics.SupplySite;
import spaceinc.drones.logistics.SupplySites;
import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.fleet.FleetController;
import spaceinc.ui.fleet.FleetRoster;

import java.util.ArrayList;
import java.util.List;

/**
 * The part of the info panel shown for a locked drone: what it is doing, and buttons
 * to recall it, select it and open the fleet command window.
 */
public final class DroneCard {
    private static final float BUTTON_TOP = 114f;
    private static final float HEIGHT = 26f;
    private static final HudOverlay.Rgba RECALL_FILL = new HudOverlay.Rgba(0.28f, 0.14f, 0.10f, 0.95f);
    private static final HudOverlay.Rgba FILL = new HudOverlay.Rgba(0.09f, 0.20f, 0.28f, 0.95f);

    private record Button(String label, WindowRect at, Runnable action) {}

    private DroneCard() {}

    /** The buttons for this drone, on a panel whose top left corner is here. */
    private static List<Button> buttons(GameState s, Drone d, HudOverlay.Pos panel) {
        float y = panel.y + BUTTON_TOP;
        List<Button> buttons = new ArrayList<>();
        buttons.add(new Button("RECALL DRONE", new WindowRect(panel.x + 14, y, 156, HEIGHT),
            () -> FleetCommand.recall(s, d)));
        if (FleetCommand.isCommandable(s, d)) {
            String label = s.fleet.isSelected(d.id) ? "DESELECT" : "SELECT";
            buttons.add(new Button(label, new WindowRect(panel.x + 178, y, 120, HEIGHT),
                () -> s.fleet.toggleSelected(d.id)));
        }
        buttons.add(new Button("FLEET COMMAND", new WindowRect(panel.x + 306, y, 160, HEIGHT),
            () -> FleetController.toggle(s)));
        return buttons;
    }

    static void draw(HudOverlay hud, GameState s, HudOverlay.Pos panel) {
        Drone d = s.selectedTarget.drone;
        String target = whereTo(s, d);
        hud.drawText(panel.x + 14, panel.y + 76, 1.35f, "STATE:  " + FleetRoster.status(d) + target, HudOverlay.GREEN);
        hud.drawText(panel.x + 14, panel.y + 94, 1.35f,
            "CARGO:  " + d.getCargoSummary() + "   HULL " + FleetRoster.hull(d), HudOverlay.WHITE);
        for (Button b : buttons(s, d, panel)) {
            WindowRect at = b.at();
            boolean recall = b.label().startsWith("RECALL");
            hud.drawRect(at.x(), at.y(), at.width(), at.height(), recall ? RECALL_FILL : FILL);
            hud.drawRect(at.x(), at.y(), at.width(), 1.5f, recall ? HudOverlay.GOLD : HudOverlay.CYAN);
            hud.drawText(at.x() + 14, at.y() + 7, 1.35f, b.label(), HudOverlay.WHITE);
        }
    }

    /** Where the drone is headed: a logistics drone out fetching names the storage it is fetching from. */
    private static String whereTo(GameState s, Drone d) {
        SupplySite source = (d.state == Drone.State.TRANSIT_TO_PICKUP) ? SupplySites.find(s, d.pickupSiteId) : null;
        if (source != null) return " -> " + source.name();
        return (d.targetName != null) ? " -> " + d.targetName : "";
    }

    /** Returns true if the click was on one of the buttons. */
    public static boolean click(GameState s, HudOverlay.Pos panel, float mouseX, float mouseY) {
        for (Button b : buttons(s, s.selectedTarget.drone, panel)) {
            if (b.at().contains(mouseX, mouseY)) {
                b.action().run();
                return true;
            }
        }
        return false;
    }
}
