package spaceinc.ui.automation;

import spaceinc.config.ItemCatalog;
import spaceinc.config.LogisticsRules;
import spaceinc.drones.Drone;
import spaceinc.drones.logistics.SupplyRequest;
import spaceinc.drones.logistics.SupplySite;
import spaceinc.drones.logistics.SupplySites;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.structures.FactoryDemand;
import spaceinc.structures.FactoryGraph;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.inventory.InventoryUiController;

import java.util.List;

/**
 * The supply part of the factory window: the BUFFER control in the toolbar, and a panel
 * listing what the factory is short of and what its logistics drones are doing about it.
 */
final class FactorySupplyPanel {
    private static final float BUFFER_X = 752f;
    private static final float TOOL_Y = 42f;
    private static final float BUTTON_W = 26f;
    private static final float MINUS_X = BUFFER_X + 118f;
    private static final float PLUS_X = MINUS_X + BUTTON_W + 6f;
    private static final float PANEL_W = 316f;
    private static final float PANEL_TOP = 82f;
    private static final float ROW_H = 18f;
    private static final int MAX_ROWS = 6;

    private FactorySupplyPanel() {}

    /** The window's top left corner and width. */
    record Frame(float x, float y, float width) {}

    static void draw(HudOverlay hud, GameState s, FactoryGraph graph, Frame f) {
        drawBufferControl(hud, graph, f);
        SupplySite site = SupplySites.find(s, s.activeFactoryId);
        if (site != null) drawPanel(hud, s, site, f);
    }

    private static void drawBufferControl(HudOverlay hud, FactoryGraph graph, Frame f) {
        float y = f.y() + TOOL_Y;
        hud.drawText(f.x() + BUFFER_X, y + 8, 1.25f, "BUFFER: " + FactoryDemand.bufferJobs(graph) + " JOBS",
            HudOverlay.GOLD);
        drawButton(hud, f.x() + MINUS_X, y, "-");
        drawButton(hud, f.x() + PLUS_X, y, "+");
    }

    private static void drawButton(HudOverlay hud, float x, float y, String label) {
        hud.drawRect(x, y, BUTTON_W, 28, new HudOverlay.Rgba(0.08f, 0.15f, 0.24f, 0.95f));
        hud.drawRect(x, y, BUTTON_W, 1.5f, HudOverlay.CYAN);
        hud.drawText(x + 9, y + 8, 1.3f, label, HudOverlay.WHITE);
    }

    private static void drawPanel(HudOverlay hud, GameState s, SupplySite site, Frame f) {
        List<SupplyRequest> requests = s.logistics.requests(s, site);
        int rows = Math.min(MAX_ROWS, Math.max(1, requests.size()));
        float px = f.x() + f.width() - PANEL_W - 14f, py = f.y() + PANEL_TOP;
        hud.drawRect(px, py, PANEL_W, 28 + rows * ROW_H, new HudOverlay.Rgba(0.04f, 0.07f, 0.12f, 0.94f));
        hud.drawRect(px, py, PANEL_W, 1.5f, HudOverlay.GOLD);
        hud.drawText(px + 8, py + 6, 1.2f, "SUPPLY - LOGISTICS DRONES: " + assigned(s, site.id()).size(), HudOverlay.GOLD);
        if (requests.isEmpty()) {
            hud.drawText(px + 8, py + 26, 1.1f, "ALL INPUTS STOCKED", HudOverlay.GREEN);
            return;
        }
        for (int i = 0; i < rows; i++) {
            SupplyRequest r = requests.get(i);
            hud.drawText(px + 8, py + 26 + i * ROW_H, 1.1f, describe(r), HudOverlay.WHITE);
            hud.drawText(px + 210, py + 26 + i * ROW_H, 1.1f, status(s, r), HudOverlay.CYAN);
        }
    }

    private static String describe(SupplyRequest r) {
        ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(r.itemId());
        String code = (spec != null) ? spec.shortCode : r.itemId();
        return code + " " + r.stock() + "/" + r.target();
    }

    /** What is being done about one shortage, in the player's words. */
    static String status(GameState s, SupplyRequest r) {
        List<Drone> haulers = assigned(s, r.siteId());
        if (haulers.isEmpty()) return "NO DRONE";
        if (haulers.stream().anyMatch(d -> d.state == Drone.State.TRANSIT_TO_PICKUP
            && d.pickupPlan.containsKey(r.itemId()))) {
            return "FETCHING";
        }
        if (haulers.stream().anyMatch(d -> d.itemCargo.containsKey(r.itemId()))) return "DELIVERING";
        return r.shortfall() > 0 ? "NO SOURCE" : "ON THE WAY";
    }

    private static List<Drone> assigned(GameState s, String siteId) {
        return s.deployedDrones.stream().filter(d -> d.type.canHaul && siteId.equals(d.logisticsSiteId)).toList();
    }

    /** Returns true if the click was on a BUFFER button, which then changes the factory's buffer by one job. */
    static boolean tryClick(GameState s, FactoryGraph graph, Frame f, float cx, float cy) {
        float y = f.y() + TOOL_Y;
        int step = 0;
        if (InventoryUiController.hitRect(cx, cy, f.x() + MINUS_X, y, BUTTON_W, 28f)) step = -1;
        if (InventoryUiController.hitRect(cx, cy, f.x() + PLUS_X, y, BUTTON_W, 28f)) step = 1;
        if (step == 0) return false;
        graph.bufferJobs = LogisticsRules.clampJobs(FactoryDemand.bufferJobs(graph) + step);
        s.setStatus("FACTORY BUFFER: " + graph.bufferJobs + " JOBS OF EACH INPUT");
        return true;
    }
}
