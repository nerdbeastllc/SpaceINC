package spaceinc;

import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Handles keyboard, mouse, pause/save/load/settings, market, galaxy map, and 3D world picking.
 */
public class UiController {
    private static final Map<Integer, Integer> STAR_KEY_MAP = createStarKeyMap();
    private static final float[] STATION_BTN_X = { 14f, 100f, 186f, 308f };
    private static final float[] STATION_BTN_W = { 78f, 78f, 114f, 108f };

    private final GameState s;
    private final long window;
    private final InventoryUiController invUi;
    private final RefineryUiController refineryUi;
    private final FactoryUiController factoryUi;
    private final FittingUiController fittingUi;
    private final BuildUiController buildUi;
    private final WindowLayouts windowLayouts = new WindowLayouts();

    public UiController(GameState state, long window) {
        this.s = state;
        this.window = window;
        this.invUi = new InventoryUiController(state);
        this.refineryUi = new RefineryUiController(state);
        this.factoryUi = new FactoryUiController(state);
        this.fittingUi = new FittingUiController(state);
        this.buildUi = new BuildUiController(state);
    }

    private static Map<Integer, Integer> createStarKeyMap() {
        Map<Integer, Integer> m = new HashMap<>();
        for (int i = 0; i < 9; i++) m.put(GLFW_KEY_1 + i, i);
        m.put(GLFW_KEY_0, 9);
        m.put(GLFW_KEY_MINUS, 10);
        m.put(GLFW_KEY_EQUAL, 11);
        return m;
    }

    public void handleScroll(double yoff, float curX, float curY) {
        if (tryMarketScroll(curX, curY, yoff)) return;
        if (invUi.tryScroll(curX, curY, yoff)) return;
        if (ObjectListController.scroll(s, curX, curY, yoff)) return;
        if (s.galaxyMapOpen) {
            s.mapZoom = Math.max(0.28f, Math.min(5.0f, s.mapZoom * (float) Math.pow(1.12, yoff)));
        } else {
            s.camera.zoom((float) yoff);
        }
    }

    private boolean tryMarketScroll(float curX, float curY, double yoff) {
        if (s.marketMode == null || s.activeStation == null) return false;
        ensureMarketPos();
        if (!InventoryUiController.hitRect(curX, curY, s.marketX, s.marketY, s.marketW, s.marketH)) return false;
        int delta = (yoff < 0) ? 1 : -1;
        s.marketScrollRow = Math.max(0, Math.min(marketMaxScroll(), s.marketScrollRow + delta));
        return true;
    }

    private static final class Pt {
        final float x, y;
        Pt(float x, float y) { this.x = x; this.y = y; }
    }

    private static final class MarketCtx {
        final float mx, mw, rowY;
        final int visRows, scroll;
        final ShipInventory hangar;
        MarketCtx(Pt origin, float mw, int visRows, int scroll, ShipInventory hangar) {
            this.mx = origin.x;
            this.rowY = origin.y;
            this.mw = mw;
            this.visRows = visRows;
            this.scroll = scroll;
            this.hangar = hangar;
        }
    }

    public void handleRightButton(int action, float mx, float my) {
        if (action == GLFW_PRESS) {
            s.rightDragging = true;
            s.rightPressX = mx; s.rightPressY = my;
            s.lastMouseX = mx; s.lastMouseY = my;
            return;
        }
        if (action != GLFW_RELEASE) return;
        s.rightDragging = false;
        if (!isRightClickValid(mx, my)) return;
        if (s.placingStructureType != null) {
            s.placingStructureType = null;
            s.setStatus("CANCELLED STRUCTURE PLACEMENT");
            return;
        }
        if (invUi.handleInventoryRightClick(mx, my)) return;

        Vector3f rayOrigin = new Vector3f(), rayDir = new Vector3f();
        s.camera.screenToRay(mx, my, s.winWidth, s.winHeight, rayOrigin, rayDir);
        if (s.ship.hitTest(rayOrigin, rayDir)) {
            s.shipMenuOpen = true;
            s.shipMenuX = Math.min(s.winWidth - 164f, mx);
            s.shipMenuY = Math.min(s.winHeight - 44f, my);
        } else {
            s.shipMenuOpen = false;
        }
    }

    private boolean isRightClickValid(float mx, float my) {
        if (s.pauseMenuOpen || s.galaxyMapOpen) return false;
        return Math.hypot(mx - s.rightPressX, my - s.rightPressY) < 6.0;
    }

    public void handleLeftButton(int action, int mods, float clickX, float clickY) {
        if (action == GLFW_RELEASE) {
            handleLeftRelease(clickX, clickY);
            return;
        }
        if (action != GLFW_PRESS) return;
        windowLayouts.mousePressed(s);
        if (tryModalClicks(clickX, clickY, mods)) return;
        if (s.galaxyMapOpen) { handleGalaxyMapClick(clickX, clickY); return; }
        pickWorldTarget(clickX, clickY);
    }

    private boolean tryModalClicks(float cx, float cy, int mods) {
        if (tryMenuOrMarketClick(cx, cy)) return true;
        return tryHudPanelClick(cx, cy, mods);
    }

    private boolean tryMenuOrMarketClick(float cx, float cy) {
        if (s.pauseMenuOpen) { handlePauseMenuClick(cx, cy); return true; }
        if (buildUi.handleLeftClick(cx, cy)) return true;
        if (refineryUi.handleMouseClick(cx, cy)) return true;
        if (factoryUi.handleMouseClick(cx, cy)) return true;
        if (invUi.handleDroneMenuClick(cx, cy)) return true;
        if (handleShipContextMenuClick(cx, cy)) return true;
        if (s.marketMode == null || s.activeStation == null) return false;
        return handleMarketClick(cx, cy);
    }

    /** Clicks go to whatever is drawn on top: windows, then the object list, then the info panel. */
    private boolean tryHudPanelClick(float cx, float cy, int mods) {
        if (tryCargoWindowClick(cx, cy, mods)) return true;
        if (ObjectListController.press(s, cx, cy)) return true;
        return tryInfoPanelClick(cx, cy);
    }

    private boolean tryCargoWindowClick(float cx, float cy, int mods) {
        if (s.splitDialogTarget != null) { invUi.handleSplitDialogClick(cx, cy); return true; }
        if (fittingUi.handleMouseClick(cx, cy)) return true;
        if (tryStationHangarClick(cx, cy, mods)) return true;
        return s.inventoryOpen && invUi.handleShipInventoryClick(cx, cy, mods);
    }

    private boolean tryInfoPanelClick(float cx, float cy) {
        if (InfoPanelButtons.click(s, cx, cy)) return true;
        if (handleTargetActionClick(cx, cy)) return true;
        return handleStationCardClick(cx, cy);
    }

    private boolean tryStationHangarClick(float cx, float cy, int mods) {
        if (!s.stationHangarOpen || s.activeStation == null) return false;
        return invUi.handleStationHangarClick(cx, cy, mods);
    }

    private boolean handleTargetActionClick(float cx, float cy) {
        TargetInfo sel = s.selectedTarget;
        if (!isActionableTarget(sel)) return false;
        float cardX = s.winWidth - 590f - 18f;
        if (sel.isPlayerShip) return handlePlayerShipCardClick(cx, cy, cardX);
        if (sel.playerStructure != null) return handleStructureCardClick(cx, cy, cardX, sel.playerStructure);
        if (sel.drone != null) {
            if (!InventoryUiController.hitRect(cx, cy, cardX + 14f, 132f, 156f, 26f)) return false;
            DroneController.recallDrone(s, sel.drone);
            return true;
        }
        int mining = DroneController.countMinersInSystem(s);
        if (mining <= 0) return false;
        float btnY = 18f + 124f + sel.deposits.size() * 20f;
        if (!InventoryUiController.hitRect(cx, cy, cardX + 14f, btnY, 204f, 26f)) return false;
        DroneController.assignMiningDrones(s, sel);
        return true;
    }

    private boolean handleStructureCardClick(float cx, float cy, float cardX, PlayerStructure ps) {
        if (ps.proto) {
            if (InventoryUiController.hitRect(cx, cy, cardX + 14f, 138f, 186f, 30f)) {
                BuilderDroneController.assignBuildTarget(s, ps);
                return DroneController.countBuildersInSystem(s) > 0;
            }
            return false;
        }
        if (InventoryUiController.hitRect(cx, cy, cardX + 14f, 130f, 114f, 30f)) {
            s.inventoryOpen = true;
            s.setStatus("OPENED " + ps.type.displayName + " STORAGE");
            return true;
        }
        if (ps.type == StructureType.ORBITAL_FACTORY && InventoryUiController.hitRect(cx, cy, cardX + 136f, 130f, 108f, 30f)) {
            s.openFactoryForStructure(ps);
            return true;
        }
        return false;
    }

    private boolean handlePlayerShipCardClick(float cx, float cy, float cardX) {
        if (cy < 122f || cy > 152f) return false;
        if (InventoryUiController.hitRect(cx, cy, cardX + 14f, 122f, 124f, 30f)) {
            s.inventoryOpen = true;
            s.setStatus("OPENED CORVETTE CARGO HOLD");
            return true;
        }
        if (InventoryUiController.hitRect(cx, cy, cardX + 150f, 122f, 154f, 30f)) {
            DroneController.setMiningDepositShip(s);
            return DroneController.countMinersInSystem(s) > 0;
        }
        if (InventoryUiController.hitRect(cx, cy, cardX + 316f, 122f, 124f, 30f)) {
            DroneController.recallAllInSystem(s);
            return DroneController.countDeployedInSystem(s) > 0;
        }
        if (InventoryUiController.hitRect(cx, cy, cardX + 452f, 122f, 114f, 30f)) {
            s.fittingOpen = true;
            s.setStatus("OPENED CORVETTE SHIP FITTING");
            return true;
        }
        return false;
    }

    private static boolean isActionableTarget(TargetInfo sel) {
        return sel != null && sel.jumpTargetSystemId == null && sel.marketStation == null && sel.cargoItem == null;
    }

    private void handleLeftRelease(float clickX, float clickY) {
        s.draggingInv = false;
        s.resizingInv = false;
        s.draggingStationInv = false;
        s.resizingStationInv = false;
        s.draggingMarket = false;
        s.resizingMarket = false;
        s.draggingMarketScroll = false;
        s.draggingSlider = false;
        s.draggingScrollInv = null;
        refineryUi.handleMouseRelease();
        factoryUi.handleMouseRelease();
        fittingUi.handleMouseRelease(clickX, clickY);
        SettingsMenu.release(s);
        ObjectListController.release(s);
        handleDraggedCargoRelease(clickX, clickY);
        windowLayouts.mouseReleased(s);
    }

    private void handleDraggedCargoRelease(float clickX, float clickY) {
        if (s.draggingItem == null) return;
        ShipInventory srcInv = (s.draggingFromInventory != null) ? s.draggingFromInventory : s.ship.inventory;
        if (fittingUi.tryDropCargoItem(srcInv, s.draggingItem, clickX, clickY)) {
            invUi.restoreSplitOnExternalDrop();
            invUi.clearDragState();
        } else {
            invUi.handleItemDrop(clickX, clickY);
        }
    }

    private boolean handleShipContextMenuClick(float clickX, float clickY) {
        if (!s.shipMenuOpen) return false;
        s.shipMenuOpen = false;
        if (!InventoryUiController.hitRect(clickX, clickY, s.shipMenuX, s.shipMenuY, 156f, 36f)) return false;
        s.inventoryOpen = true;
        s.setStatus("OPENED CORVETTE CARGO HOLD");
        return true;
    }

    private void handlePauseMenuClick(float clickX, float clickY) {
        if ("SAVE".equals(s.menuSubMode)) { handleSavePromptClick(clickX, clickY); return; }
        if ("LOAD".equals(s.menuSubMode)) { handleLoadListClick(clickX, clickY); return; }
        if (SettingsMenu.MODE.equals(s.menuSubMode)) { SettingsMenu.click(s, clickX, clickY); return; }

        float px = (s.winWidth - 320f) * 0.5f, py = (s.winHeight - 340f) * 0.5f;
        float btnX = px + 40f, startY = py + 58f;
        if (!InventoryUiController.hitRect(clickX, clickY, btnX, startY, 240f, 260f)) return;

        int idx = (int) ((clickY - startY) / 44f);
        if ((clickY - startY) - idx * 44f <= 36f) applyPauseMenuAction(idx);
    }

    private void applyPauseMenuAction(int idx) {
        if (idx == 0) s.pauseMenuOpen = false;
        else if (idx == 1) s.menuSubMode = "SAVE";
        else if (idx == 2) { s.availableSaves = SaveManager.listSaveNames(); s.menuSubMode = "LOAD"; }
        else if (idx == 3) s.menuSubMode = SettingsMenu.MODE;
        else if (idx == 5) glfwSetWindowShouldClose(window, true);
    }

    private void handleSavePromptClick(float clickX, float clickY) {
        float dx = (s.winWidth - 380f) * 0.5f, dy = (s.winHeight - 180f) * 0.5f;
        float btnY = dy + 132f;
        if (InventoryUiController.hitRect(clickX, clickY, dx + 18f, btnY, 156f, 34f)) performSave();
        else if (InventoryUiController.hitRect(clickX, clickY, dx + 206f, btnY, 156f, 34f)) s.menuSubMode = null;
    }

    private void handleLoadListClick(float clickX, float clickY) {
        float dx = (s.winWidth - 400f) * 0.5f, dy = (s.winHeight - 340f) * 0.5f;
        float ry = dy + 56f;
        for (int i = 0; i < Math.min(6, s.availableSaves.size()); i++) {
            if (InventoryUiController.hitRect(clickX, clickY, dx + 18f, ry, 364f, 32f)) {
                performLoad(s.availableSaves.get(i));
                return;
            }
            ry += 38f;
        }
        if (InventoryUiController.hitRect(clickX, clickY, dx + 18f, dy + 292f, 364f, 34f)) s.menuSubMode = null;
    }

    private boolean handleMarketClick(float clickX, float clickY) {
        ensureMarketPos();
        float mx = s.marketX, my = s.marketY, mw = s.marketW, mh = s.marketH;
        if (InventoryUiController.hitRect(clickX, clickY, mx + mw - 26f, my + 4f, 20f, 20f)) {
            s.marketMode = null;
            s.setStatus("CLOSED MARKET TERMINAL");
            return true;
        }
        if (InventoryUiController.hitRect(clickX, clickY, mx, my, mw, 28f)) {
            s.draggingMarket = true;
            s.marketDragOffX = clickX - mx;
            s.marketDragOffY = clickY - my;
            return true;
        }
        if (InventoryUiController.hitRect(clickX, clickY, mx + mw - 18f, my + mh - 18f, 18f, 18f)) {
            s.resizingMarket = true;
            return true;
        }
        float trackH = Math.max(48f, mh - 64f);
        if (InventoryUiController.hitRect(clickX, clickY, mx + mw - 20f, my + 44f, 16f, trackH)) {
            s.draggingMarketScroll = true;
            updateMarketScrollFromMouse(clickY);
            return true;
        }
        int visRows = marketVisRows(mh);
        int scroll = Math.max(0, Math.min(s.marketScrollRow, marketMaxScroll()));
        Pt click = new Pt(clickX, clickY);
        MarketCtx ctx = new MarketCtx(new Pt(mx, my + 44f), mw, visRows, scroll, s.getHangarFor(s.activeStation));
        if ("BUY".equals(s.marketMode)) processMarketBuy(click, ctx);
        else if ("SELL".equals(s.marketMode)) processMarketSell(click, ctx);
        return InventoryUiController.hitRect(clickX, clickY, mx, my, mw, mh);
    }

    private void processMarketBuy(Pt click, MarketCtx ctx) {
        float rowY = ctx.rowY;
        List<MarketCatalog.MarketListing> listings = MarketCatalog.listingsFor(s.activeStation);
        int end = Math.min(listings.size(), ctx.scroll + ctx.visRows);
        for (int i = ctx.scroll; i < end; i++) {
            MarketCatalog.MarketListing ml = listings.get(i);
            if (click.y >= rowY && click.y <= rowY + 26f) {
                int qty = InventoryUiController.hitRect(click.x, click.y, ctx.mx + ctx.mw - 200f, rowY, 82f, 26f) ? 1
                    : (InventoryUiController.hitRect(click.x, click.y, ctx.mx + ctx.mw - 106f, rowY, 82f, 26f) ? 5 : 0);
                if (qty > 0) executeBuy(ml, qty, ctx.hangar);
                return;
            }
            rowY += 38f;
        }
    }

    private void executeBuy(MarketCatalog.MarketListing ml, int qty, ShipInventory hangar) {
        int cost = ml.buyPrice * qty;
        if (s.credits < cost) { s.setStatus("INSUFFICIENT CREDITS (NEED " + cost + " CR)"); return; }
        if (hangar.addOrStack(ml.item, qty)) {
            s.credits -= cost;
            s.setStatus("BOUGHT " + qty + "X " + ml.item.name + " INTO STATION HANGAR");
        } else {
            s.setStatus("STATION HANGAR FULL");
        }
    }

    private void processMarketSell(Pt click, MarketCtx ctx) {
        float rowY = ctx.rowY;
        int end = Math.min(ctx.hangar.items.size(), ctx.scroll + ctx.visRows);
        for (int i = ctx.scroll; i < end; i++) {
            ShipInventory.CargoItem item = ctx.hangar.items.get(i);
            if (click.y >= rowY && click.y <= rowY + 26f) {
                int qty = InventoryUiController.hitRect(click.x, click.y, ctx.mx + ctx.mw - 200f, rowY, 82f, 26f) ? 1
                    : (InventoryUiController.hitRect(click.x, click.y, ctx.mx + ctx.mw - 106f, rowY, 88f, 26f) ? item.count : 0);
                if (qty > 0) executeSell(item, qty, ctx.hangar);
                return;
            }
            rowY += 38f;
        }
    }

    private void executeSell(ShipInventory.CargoItem item, int qty, ShipInventory hangar) {
        int earn = MarketCatalog.sellPriceFor(item.id) * qty;
        hangar.removeUnits(item, qty);
        s.credits += earn;
        s.setStatus("SOLD " + qty + "X " + item.name + " FOR " + earn + " CR");
    }

    private boolean handleStationCardClick(float clickX, float clickY) {
        if (s.selectedTarget == null || s.selectedTarget.marketStation == null) return false;
        float cx = s.winWidth - 590f - 18f, btnY = 122f;
        if (clickY < btnY || clickY > btnY + 30f) return false;

        for (int i = 0; i < STATION_BTN_X.length; i++) {
            float bx = cx + STATION_BTN_X[i];
            if (clickX >= bx && clickX <= bx + STATION_BTN_W[i]) {
                activateStationTab(s.selectedTarget.marketStation, i);
                return true;
            }
        }
        return tryDroneDropoffClick(clickX, cx);
    }

    private boolean tryDroneDropoffClick(float clickX, float cx) {
        if (DroneController.countMinersInSystem(s) <= 0) return false;
        if (clickX < cx + 424f || clickX > cx + 576f) return false;
        DroneController.setMiningDepositStation(s, s.selectedTarget.marketStation);
        return true;
    }

    private void activateStationTab(StarSystem.MarketStation st, int tab) {
        s.activeStation = st;
        if (tab == 0) { openMarketTerminal(st, "BUY"); }
        else if (tab == 1) { openMarketTerminal(st, "SELL"); }
        else if (tab == 2) { s.stationHangarOpen = true; s.inventoryOpen = true; s.setStatus("OPENED " + st.name + " HANGAR"); }
        else if (st.isFactory) { s.openFactoryForStation(st); }
        else { s.refineryOpen = true; s.setStatus("OPENED " + st.name + " REFINERY"); }
    }

    private void openMarketTerminal(StarSystem.MarketStation st, String mode) {
        s.marketMode = mode;
        s.marketScrollRow = 0;
        ensureMarketPos();
        s.setStatus("OPENED " + st.name + " " + mode + " TERMINAL");
    }

    private void handleGalaxyMapClick(float clickX, float clickY) {
        float mw = GalaxyMap.panelWidth(s.winWidth), mh = GalaxyMap.panelHeight(s.winHeight);
        float mapCx = (s.winWidth - mw) * 0.5f + mw * 0.5f + s.mapPanX;
        float mapCy = (s.winHeight - mh) * 0.5f + mh * 0.54f + s.mapPanY;
        float scaleX = mw * 0.36f * s.mapZoom, scaleY = mh * 0.30f * s.mapZoom;
        float hitR = 26f * Math.max(0.75f, Math.min(1.8f, s.mapZoom));

        for (GalaxyMap.SystemNode node : s.galaxyMap.systems) {
            float nx = mapCx + node.mapX * scaleX, ny = mapCy + node.mapY * scaleY;
            if (Math.abs(clickX - nx) < hitR && Math.abs(clickY - ny) < hitR) {
                s.jumpToSystem(node);
                s.galaxyMapOpen = false;
                return;
            }
        }
    }

    private void pickWorldTarget(float clickX, float clickY) {
        Vector3f rayOrigin = new Vector3f(), rayDir = new Vector3f();
        s.camera.screenToRay(clickX, clickY, s.winWidth, s.winHeight, rayOrigin, rayDir);

        TargetInfo celHit = s.starSystem.pickCelestial(rayOrigin, rayDir);
        int astIdx = (s.asteroidField != null) ? s.asteroidField.pick(rayOrigin, rayDir, s.currentElapsed) : -1;
        TargetInfo astHit = (astIdx >= 0) ? s.asteroidField.getTargetInfo(astIdx, () -> s.currentElapsed) : null;
        TargetInfo droneHit = DroneController.pickDrone(s, rayOrigin, rayDir);
        TargetInfo structHit = pickStructure(rayOrigin, rayDir);
        TargetInfo shipHit = s.ship.hitTest(rayOrigin, rayDir) ? TargetInfo.forPlayerShip(s.ship) : null;

        TargetInfo best = closerHit(rayOrigin, celHit, astHit);
        best = closerHit(rayOrigin, best, droneHit);
        best = closerHit(rayOrigin, best, structHit);
        s.selectedTarget = closerHit(rayOrigin, best, shipHit);
        if (s.selectedTarget != null) {
            s.setStatus("TARGET LOCKED: " + s.selectedTarget.name);
        }
    }

    private TargetInfo pickStructure(Vector3f rayOrigin, Vector3f rayDir) {
        PlayerStructure best = null;
        float bestT = Float.MAX_VALUE;
        Vector3f oc = new Vector3f();
        for (PlayerStructure ps : s.playerStructures) {
            if (!ps.systemId.equals(s.currentSystemId)) continue;
            float r = Math.max(ps.type.radius, ps.position.distance(rayOrigin) * 0.025f);
            oc.set(ps.position).sub(rayOrigin);
            float proj = oc.dot(rayDir);
            if (proj <= 0f) continue;
            float d2 = oc.lengthSquared() - proj * proj;
            if (d2 <= r * r && proj < bestT) {
                bestT = proj;
                best = ps;
            }
        }
        return (best != null) ? TargetInfo.forStructure(best) : null;
    }

    private static TargetInfo closerHit(Vector3f origin, TargetInfo a, TargetInfo b) {
        if (a == null) return b;
        if (b == null) return a;
        return (a.getPosition().distanceSquared(origin) <= b.getPosition().distanceSquared(origin)) ? a : b;
    }

    public void handleMouseMove(float xpos, float ypos) {
        invUi.handleMouseMove(xpos, ypos);
        refineryUi.handleMouseMove(xpos, ypos);
        factoryUi.handleMouseMove(xpos, ypos);
        fittingUi.handleMouseMove(xpos, ypos);
        buildUi.updatePlacementCursor(xpos, ypos);
        SettingsMenu.drag(s, xpos);
        ObjectListController.drag(s, xpos, ypos);
        updateMarketDragResizeScroll(xpos, ypos);
        if (s.rightDragging) {
            float dx = (float) (xpos - s.lastMouseX), dy = (float) (ypos - s.lastMouseY);
            if (s.galaxyMapOpen) { s.mapPanX += dx; s.mapPanY += dy; }
            else { s.camera.orbit(-dx * 0.0065f, dy * 0.0055f); }
        }
        s.lastMouseX = xpos;
        s.lastMouseY = ypos;
    }

    private void updateMarketDragResizeScroll(float xpos, float ypos) {
        if (s.draggingMarketScroll) updateMarketScrollFromMouse(ypos);
        if (s.resizingMarket) {
            s.marketW = clamp(xpos - s.marketX, UiWindow.MARKET.minWidth, s.winWidth - s.marketX - 16f);
            s.marketH = clamp(ypos - s.marketY, UiWindow.MARKET.minHeight, s.winHeight - s.marketY - 16f);
            s.marketScrollRow = Math.min(s.marketScrollRow, marketMaxScroll());
        }
        if (s.draggingMarket) {
            s.marketX = clamp(xpos - s.marketDragOffX, 0f, s.winWidth - s.marketW);
            s.marketY = clamp(ypos - s.marketDragOffY, 0f, s.winHeight - s.marketH);
        }
    }

    private void updateMarketScrollFromMouse(float ypos) {
        float trackY = s.marketY + 44f, trackH = Math.max(48f, s.marketH - 64f);
        float t = clamp((ypos - trackY) / trackH, 0f, 1f);
        s.marketScrollRow = Math.round(t * marketMaxScroll());
    }

    private void ensureMarketPos() {
        if (s.marketX < 0f) s.marketX = (s.winWidth - s.marketW) * 0.5f;
        if (s.marketY < 0f) s.marketY = (s.winHeight - s.marketH) * 0.5f;
    }

    private int marketMaxScroll() {
        if (s.activeStation == null || s.marketMode == null) return 0;
        int total = "BUY".equals(s.marketMode)
            ? MarketCatalog.listingsFor(s.activeStation).size()
            : s.getHangarFor(s.activeStation).items.size();
        return Math.max(0, total - marketVisRows(s.marketH));
    }

    private static int marketVisRows(float mh) {
        return Math.max(2, (int) ((mh - 64f) / 38f));
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    public void handleCharInput(int codepoint) {
        if (!s.pauseMenuOpen || !"SAVE".equals(s.menuSubMode)) return;
        char c = (char) codepoint;
        if (isValidSaveChar(c) && s.saveNameInput.length() < 20) {
            s.saveNameInput += Character.toUpperCase(c);
        }
    }

    private static boolean isValidSaveChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == '-' || c == ' ';
    }

    public void handleKeyPress(int key, int mods) {
        if (key == GLFW_KEY_ESCAPE) { handleEscape(); return; }
        if (s.pauseMenuOpen) { handleSaveTypingKey(key); return; }
        if (handleGlobalShortcutKey(key)) return;
        handleStarAndFocusKeys(key, mods);
    }

    private boolean handleGlobalShortcutKey(int key) {
        if (togglePanelKey(key)) return true;
        if (key == GLFW_KEY_J && canJumpSelectedGate()) {
            s.jumpToSystem(s.galaxyMap.findById(s.selectedTarget.jumpTargetSystemId));
            return true;
        }
        return tryMapNumberShortcut(key);
    }

    private boolean togglePanelKey(int key) {
        if (key == GLFW_KEY_I) {
            s.inventoryOpen = !s.inventoryOpen;
            s.shipMenuOpen = false;
            s.setStatus(s.inventoryOpen ? "OPENED CORVETTE CARGO HOLD" : "CLOSED CORVETTE CARGO HOLD");
            return true;
        }
        if (key == GLFW_KEY_F) {
            s.fittingOpen = !s.fittingOpen;
            s.setStatus(s.fittingOpen ? "OPENED CORVETTE SHIP FITTING" : "CLOSED CORVETTE SHIP FITTING");
            return true;
        }
        return toggleBuildOrMapKey(key);
    }

    private boolean toggleBuildOrMapKey(int key) {
        if (key == GLFW_KEY_B) {
            s.buildMenuOpen = !s.buildMenuOpen;
            s.placingStructureType = null;
            s.setStatus(s.buildMenuOpen ? "OPENED ORBITAL BUILD MENU" : "CLOSED ORBITAL BUILD MENU");
            return true;
        }
        if (key == GLFW_KEY_M) {
            s.galaxyMapOpen = !s.galaxyMapOpen;
            s.setStatus(s.galaxyMapOpen ? "OPENED GALAXY MAP" : "CLOSED GALAXY MAP");
            return true;
        }
        return false;
    }

    private boolean tryMapNumberShortcut(int key) {
        if (!s.galaxyMapOpen || key < GLFW_KEY_1 || key > GLFW_KEY_9) return false;
        jumpToMapIndex(key - GLFW_KEY_1);
        return true;
    }

    private boolean canJumpSelectedGate() {
        return s.selectedTarget != null && s.selectedTarget.jumpTargetSystemId != null;
    }

    private void jumpToMapIndex(int idx) {
        if (idx >= s.galaxyMap.systems.size()) return;
        s.jumpToSystem(s.galaxyMap.systems.get(idx));
        s.galaxyMapOpen = false;
    }

    private void handleEscape() {
        if (s.menuSubMode != null) s.menuSubMode = null;
        else if (s.refineryOpen) { s.refineryOpen = false; s.wiringFromNodeId = 0; }
        else if (s.galaxyMapOpen) s.galaxyMapOpen = false;
        else s.pauseMenuOpen = !s.pauseMenuOpen;
    }

    private void handleSaveTypingKey(int key) {
        if (!"SAVE".equals(s.menuSubMode)) return;
        if (key == GLFW_KEY_BACKSPACE && !s.saveNameInput.isEmpty()) {
            s.saveNameInput = s.saveNameInput.substring(0, s.saveNameInput.length() - 1);
        } else if (key == GLFW_KEY_ENTER) {
            performSave();
        }
    }

    private void handleStarAndFocusKeys(int key, int mods) {
        StarSystem.StarType[] types = StarSystem.StarType.values();
        Integer starIdx = STAR_KEY_MAP.get(key);
        if (starIdx != null && starIdx < types.length) {
            s.starSystem.starType = types[starIdx];
            s.setStatus("STAR CLASS: " + s.starSystem.starType.displayName);
            return;
        }
        if (key == GLFW_KEY_LEFT_BRACKET) { cycleStar(types, -1); return; }
        if (key == GLFW_KEY_RIGHT_BRACKET) { cycleStar(types, 1); return; }
        if (key == GLFW_KEY_TAB) {
            int dir = ((mods & GLFW_MOD_SHIFT) != 0) ? -1 : 1;
            s.cameraFocus.cycle(s.starSystem, dir);
            s.setStatus("CAMERA FOCUS: " + s.cameraFocus.name());
        }
    }

    private void cycleStar(StarSystem.StarType[] types, int delta) {
        s.starSystem.starType = types[(s.starSystem.starType.ordinal() + delta + types.length) % types.length];
        s.setStatus("STAR CLASS: " + s.starSystem.starType.displayName);
    }

    private void performSave() {
        try {
            SaveManager.saveGame(s.saveNameInput, s);
            s.setStatus("SAVED GAME: " + SaveManager.sanitizeFileName(s.saveNameInput) + ".PB");
            s.menuSubMode = null;
            s.pauseMenuOpen = false;
        } catch (Exception e) {
            s.setStatus("SAVE FAILED: " + e.getMessage());
        }
    }

    private void performLoad(String saveName) {
        try {
            SaveManager.LoadedState st = SaveManager.loadGame(saveName);
            s.jumpToSystem(s.galaxyMap.findById(st.currentSystemId));
            s.credits = st.credits;
            s.ship.position.set(st.shipPos);
            s.ship.yaw = st.shipYaw;
            s.ship.inventory.items.clear();
            s.ship.inventory.items.addAll(st.shipItems);
            s.ship.inventory.selectedItem = null;
            restoreFittedMods(st.fittedMods);

            s.stationHangars.clear();
            for (Map.Entry<String, List<ShipInventory.CargoItem>> e : st.stationHangars.entrySet()) {
                ShipInventory inv = new ShipInventory(500_000.0, 250_000.0, false);
                inv.items.addAll(e.getValue());
                s.stationHangars.put(e.getKey(), inv);
            }
            restoreLoadedDrones(st.deployedDrones);
            s.stationRefineries.clear();
            s.stationRefineries.putAll(st.stationRefineries);
            s.stationFactories.clear();
            s.stationFactories.putAll(st.stationFactories);
            s.playerStructures.clear();
            s.playerStructures.addAll(st.playerStructures);
            s.nextStructureId = st.playerStructures.size() + 1;
            s.menuSubMode = null;
            s.pauseMenuOpen = false;
            s.setStatus("LOADED SAVE: " + saveName + ".PB (V" + st.schemaVersion + ")");
        } catch (Exception e) {
            s.setStatus("LOAD FAILED: " + e.getMessage());
        }
    }

    private void restoreFittedMods(List<SaveManager.SavedFit> saved) {
        s.ship.fitting.clear();
        for (SaveManager.SavedFit fit : saved) {
            ModSpec mod = ItemCatalog.get().mods.get(fit.itemId());
            if (mod != null) s.ship.fitting.fit(fit.slotType(), fit.slotIndex(), mod);
        }
        s.ship.syncFittingStats();
    }

    private void restoreLoadedDrones(List<Drone> drones) {
        s.deployedDrones.clear();
        int maxId = 0;
        for (Drone d : drones) {
            s.deployedDrones.add(d);
            if (d.id > maxId) maxId = d.id;
        }
        s.nextDroneId = maxId + 1;
    }
}
