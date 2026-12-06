package spaceinc.ui;

import spaceinc.drones.BuilderDroneController;
import spaceinc.drones.DroneController;
import spaceinc.drones.FleetCommand;
import spaceinc.economy.MarketCatalog;
import spaceinc.economy.MarketSales;
import spaceinc.economy.StationTrade;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.game.TargetInfo;
import spaceinc.items.ShipInventory;
import spaceinc.save.SaveManager;
import spaceinc.ship.JumpController;
import spaceinc.ship.StationRepair;
import spaceinc.ship.WarpDrive;
import spaceinc.story.Prologue;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.PlayerStructure;
import spaceinc.ui.automation.FactoryUiController;
import spaceinc.ui.automation.RefineryScroll;
import spaceinc.ui.automation.RefineryUiController;
import spaceinc.ui.fleet.FleetController;
import spaceinc.ui.hud.BatteryPanel;
import spaceinc.ui.hud.DroneCard;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.hud.InfoPanelButtons;
import spaceinc.ui.hud.MaterialsPanel;
import spaceinc.ui.hud.SalvageAllButton;
import spaceinc.ui.hud.StructureCard;
import spaceinc.ui.hud.SurvivalUiController;
import spaceinc.ui.inventory.FittingUiController;
import spaceinc.ui.inventory.InventoryUiController;
import spaceinc.ui.inventory.StorageWindow;
import spaceinc.ui.menu.LegalController;
import spaceinc.ui.menu.MenuScreens;
import spaceinc.ui.menu.PauseMenu;
import spaceinc.ui.menu.SaveList;
import spaceinc.ui.menu.SaveMenu;
import spaceinc.ui.menu.SettingsMenu;
import spaceinc.ui.menu.TitleMenu;
import spaceinc.ui.objectlist.ObjectListController;
import spaceinc.ui.company.CompanyCard;
import spaceinc.ui.discovery.ArchiveWindow;
import spaceinc.ui.discovery.SiteCard;
import spaceinc.ui.company.ContractsButton;
import spaceinc.ui.company.ContractsWindow;
import spaceinc.ui.story.CommsLogWindow;
import spaceinc.ui.story.ObjectivePanel;
import spaceinc.ui.story.PrologueCard;
import spaceinc.ui.story.StoryKeys;
import spaceinc.world.GalaxyMap;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;

import java.util.List;
import java.util.function.IntPredicate;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Handles keyboard, mouse, pause/save/load/settings, market, galaxy map, and 3D world picking.
 */
public class UiController {
    private static final float[] STATION_BTN_X = { 14f, 100f, 186f, 308f };
    private static final float[] STATION_BTN_W = { 78f, 78f, 114f, 108f };

    private final GameState s;
    /** Says whether the key with a GLFW code is being held. */
    private final IntPredicate isKeyDown;
    private final Runnable quit;
    private final InventoryUiController invUi;
    private final RefineryUiController refineryUi;
    private final FactoryUiController factoryUi;
    private final FittingUiController fittingUi;
    private final BuildUiController buildUi;
    private final WindowLayouts windowLayouts = new WindowLayouts();

    public UiController(GameState state, long window) {
        this(state, key -> glfwGetKey(window, key) == GLFW_PRESS, () -> glfwSetWindowShouldClose(window, true));
    }

    /** Takes the keyboard and the way out directly, so that no window is needed. */
    public UiController(GameState state, IntPredicate isKeyDown, Runnable quit) {
        this.s = state;
        this.isKeyDown = isKeyDown;
        this.quit = quit;
        this.invUi = new InventoryUiController(state);
        this.refineryUi = new RefineryUiController(state);
        this.factoryUi = new FactoryUiController(state);
        this.fittingUi = new FittingUiController(state);
        this.buildUi = new BuildUiController(state);
    }

    public void handleScroll(double yoff, float curX, float curY) {
        if (scrollsAList(yoff)) return;
        if (tryMarketScroll(curX, curY, yoff)) return;
        if (tryWindowScroll(curX, curY, yoff)) return;
        if (tryRefineryScroll(curX, curY, yoff)) return;
        if (s.galaxyMapOpen) {
            s.mapZoom = Math.max(0.28f, Math.min(5.0f, s.mapZoom * (float) Math.pow(1.12, yoff)));
        } else {
            s.camera.zoom((float) yoff);
        }
    }

    /** The license, the save list or the comms log takes the wheel while shown, and the main menu ignores it. */
    private boolean scrollsAList(double yoff) {
        if (s.legal.isOpen()) {
            LegalController.scroll(s, yoff);
            return true;
        }
        return SaveList.scrollShown(s, yoff) || s.atTitle || CommsLogWindow.scroll(s, yoff);
    }

    /** A sideways swipe or tilt of the wheel, which only the refinery layout uses. */
    public void handleSidewaysScroll(double xoff, float curX, float curY) {
        if (!s.isPaused()) refineryUi.scroll(new HudOverlay.Pos(curX, curY), new RefineryScroll.Wheel(xoff, 0));
    }

    /** The wheel moves the refinery layout up and down, or sideways while Shift is held. */
    private boolean tryRefineryScroll(float curX, float curY, double yoff) {
        if (s.isPaused()) return false;
        boolean sideways = isKeyDown.test(GLFW_KEY_LEFT_SHIFT) || isKeyDown.test(GLFW_KEY_RIGHT_SHIFT);
        RefineryScroll.Wheel wheel = sideways ? new RefineryScroll.Wheel(yoff, 0) : new RefineryScroll.Wheel(0, yoff);
        return refineryUi.scroll(new HudOverlay.Pos(curX, curY), wheel);
    }

    /** The wheel goes to whatever is drawn on top. */
    private boolean tryWindowScroll(float curX, float curY, double yoff) {
        return FleetController.scroll(s, curX, curY, yoff)
            || invUi.tryScroll(curX, curY, yoff)
            || ObjectListController.scroll(s, curX, curY, yoff);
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
        if (s.isPaused() || s.galaxyMapOpen) return false;
        return Math.hypot(mx - s.rightPressX, my - s.rightPressY) < 6.0;
    }

    public void handleLeftButton(int action, int mods, float clickX, float clickY) {
        if (action == GLFW_RELEASE) {
            handleLeftRelease(clickX, clickY);
            return;
        }
        if (action != GLFW_PRESS || clicksAScreenInFront(clickX, clickY)) return;
        windowLayouts.mousePressed(s);
        if (tryModalClicks(clickX, clickY, mods)) return;
        if (s.galaxyMapOpen) { GalaxyMapController.click(s, clickX, clickY); return; }
        pickWorldTarget(clickX, clickY);
    }

    /** The agreement, the main menu, the prologue and the survival screens take clicks before the game. */
    private boolean clicksAScreenInFront(float clickX, float clickY) {
        if (s.legal.isOpen()) quitUnless(LegalController.click(s, clickX, clickY));
        else if (s.atTitle) quitUnless(TitleMenu.click(s, clickX, clickY));
        else if (PrologueCard.isOpen(s)) PrologueCard.click(s, clickX, clickY);
        else if (s.peril != Peril.NONE) SurvivalUiController.click(s, clickX, clickY);
        else return false;
        return true;
    }

    /** Closes the game if a menu says the player chose to leave it. */
    private void quitUnless(boolean staying) {
        if (!staying) quit.run();
    }

    private boolean tryModalClicks(float cx, float cy, int mods) {
        if (tryMenuOrMarketClick(cx, cy)) return true;
        if (tryCargoWindowClick(cx, cy, mods)) return true;
        if (tryAutomationClick(cx, cy)) return true;
        return tryHudPanelClick(cx, cy);
    }

    private boolean tryMenuOrMarketClick(float cx, float cy) {
        if (s.pauseMenuOpen) { handlePauseMenuClick(cx, cy); return true; }
        if (tryCompanyClick(cx, cy)) return true;
        // The split dialog is drawn over the market and the cargo windows.
        if (s.splitDialogTarget != null) { invUi.handleSplitDialogClick(cx, cy); return true; }
        if (invUi.handleDroneMenuClick(cx, cy)) return true;
        if (handleShipContextMenuClick(cx, cy)) return true;
        if (s.marketMode == null || s.activeStation == null) return false;
        return handleMarketClick(cx, cy);
    }

    /** The company card, and the contracts window under it. */
    private boolean tryCompanyClick(float cx, float cy) {
        return CompanyCard.click(s, cx, cy) || ContractsWindow.click(s, cx, cy) || ArchiveWindow.click(s, cx, cy)
            || spaceinc.ui.company.GateWindow.click(s, cx, cy) || spaceinc.ui.story.DirectiveWindow.click(s, cx, cy)
            || spaceinc.ui.story.EndingCard.click(s, cx, cy) || spaceinc.ui.story.CommsLogWindow.click(s, cx, cy);
    }

    /** The build menu and the refinery and factory windows, which are under all other windows. */
    private boolean tryAutomationClick(float cx, float cy) {
        return buildUi.handleLeftClick(cx, cy)
            || refineryUi.handleMouseClick(cx, cy)
            || factoryUi.handleMouseClick(cx, cy);
    }

    /** The panels under the windows: the object list, then the info panel. */
    private boolean tryHudPanelClick(float cx, float cy) {
        // The galaxy map is drawn over the panels, and under every window.
        if (s.galaxyMapOpen && GalaxyMap.panel(s.winWidth, s.winHeight).contains(cx, cy)) return false;
        if (WarpDrive.click(s, cx, cy)) return true;
        if (ObjectivePanel.click(s, cx, cy)) return true;
        if (MaterialsPanel.click(s, cx, cy)) return true;
        if (ObjectListController.press(s, cx, cy)) return true;
        return tryInfoPanelClick(cx, cy);
    }

    private boolean tryCargoWindowClick(float cx, float cy, int mods) {
        if (FleetController.press(s, cx, cy)) return true;
        if (fittingUi.handleMouseClick(cx, cy)) return true;
        if (tryStationHangarClick(cx, cy, mods)) return true;
        return s.inventoryOpen && invUi.handleShipInventoryClick(cx, cy, mods);
    }

    private boolean tryInfoPanelClick(float cx, float cy) {
        if (InfoPanelButtons.click(s, cx, cy)) return true;
        if (handleTargetActionClick(cx, cy)) return true;
        if (StationRepair.click(s, cx, cy) || ContractsButton.click(s, cx, cy)) return true;
        if (SiteCard.click(s, cx, cy, FleetCommand.hasMiners(s))) return true;
        if (spaceinc.ui.hud.RelayCard.click(s, cx, cy)) return true;
        if (BatteryPanel.click(s, cx, cy)) return true;
        return handleStationCardClick(cx, cy);
    }

    private boolean tryStationHangarClick(float cx, float cy, int mods) {
        if (!StorageWindow.isOpen(s)) return false;
        return invUi.handleStationHangarClick(cx, cy, mods);
    }

    private boolean handleTargetActionClick(float cx, float cy) {
        TargetInfo sel = s.selectedTarget;
        if (!isActionableTarget(sel)) return false;
        float cardX = s.winWidth - 590f - 18f;
        if (sel.isPlayerShip) return handlePlayerShipCardClick(cx, cy, cardX);
        if (sel.playerStructure != null) return handleStructureCardClick(cx, cy, cardX, sel.playerStructure);
        if (sel.drone != null) return DroneCard.click(s, new HudOverlay.Pos(cardX, 18f), cx, cy);
        if (FleetCommand.miners(s).isEmpty()) return false;
        float btnY = 18f + 124f + sel.deposits.size() * 20f;
        if (SalvageAllButton.click(s, sel, cardX, btnY, cx, cy)) return true;
        if (!InventoryUiController.hitRect(cx, cy, cardX + 14f, btnY, 204f, 26f)) return false;
        FleetCommand.assignMiningTarget(s, sel);
        return true;
    }

    private boolean handleStructureCardClick(float cx, float cy, float cardX, PlayerStructure ps) {
        if (ps.proto) {
            if (InventoryUiController.hitRect(cx, cy, cardX + 14f, 138f, 186f, 30f)) {
                BuilderDroneController.assignBuildTarget(s, ps);
                return !FleetCommand.builders(s).isEmpty();
            }
            return false;
        }
        return StructureCard.click(s, new HudOverlay.Pos(cardX, 18f), ps, new HudOverlay.Pos(cx, cy));
    }

    private boolean handlePlayerShipCardClick(float cx, float cy, float cardX) {
        if (cy < 122f || cy > 152f) return false;
        if (InventoryUiController.hitRect(cx, cy, cardX + 14f, 122f, 124f, 30f)) {
            s.inventoryOpen = true;
            s.setStatus("OPENED CORVETTE CARGO HOLD");
            return true;
        }
        if (InventoryUiController.hitRect(cx, cy, cardX + 150f, 122f, 154f, 30f)) {
            FleetCommand.dropOffAtShip(s);
            return !FleetCommand.miners(s).isEmpty();
        }
        if (InventoryUiController.hitRect(cx, cy, cardX + 316f, 122f, 124f, 30f)) {
            FleetCommand.recallAll(s);
            return s.deployedDrones.stream().anyMatch(d -> d.systemId.equals(s.currentSystemId));
        }
        if (InventoryUiController.hitRect(cx, cy, cardX + 452f, 122f, 114f, 30f)) {
            s.fittingOpen = true;
            s.setStatus("OPENED CORVETTE SHIP FITTING");
            return true;
        }
        return false;
    }

    private static boolean isActionableTarget(TargetInfo sel) {
        return sel != null && sel.jumpTargetSystemId == null && sel.marketStation == null && !sel.isItem();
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
        FleetController.release(s);
        handleDraggedCargoRelease(clickX, clickY);
        windowLayouts.mouseReleased(s);
    }

    private void handleDraggedCargoRelease(float clickX, float clickY) {
        if (s.draggingItem == null) return;
        ShipInventory srcInv = (s.draggingFromInventory != null) ? s.draggingFromInventory : s.ship.inventory;
        if (fittingUi.tryDropCargoItem(srcInv, s.draggingItem, clickX, clickY)
            || BatteryPanel.drop(s, srcInv, s.draggingItem, clickX, clickY)) {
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
        if (MenuScreens.click(s, clickX, clickY)) return;
        quitUnless(PauseMenu.click(s, clickX, clickY));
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
        List<MarketCatalog.MarketListing> listings = MarketCatalog.listingsFor(s, s.activeStation);
        int end = Math.min(listings.size(), ctx.scroll + ctx.visRows);
        for (int i = ctx.scroll; i < end; i++) {
            MarketCatalog.MarketListing ml = listings.get(i);
            if (click.y >= rowY && click.y <= rowY + 26f) {
                int qty = InventoryUiController.hitRect(click.x, click.y, ctx.mx + ctx.mw - 200f, rowY, 82f, 26f) ? 1
                    : (InventoryUiController.hitRect(click.x, click.y, ctx.mx + ctx.mw - 106f, rowY, 82f, 26f) ? 5 : 0);
                if (qty > 0) executeBuy(ml, qty, ctx.hangar);
                else showListing(ml);
                return;
            }
            rowY += 38f;
        }
    }

    /** Puts an item the station sells in the info panel. */
    private void showListing(MarketCatalog.MarketListing ml) {
        s.selectedTarget = TargetInfo.forMarketListing(ml, s.activeStation);
        s.setStatus("INSPECTING: " + ml.item.name);
    }

    private void executeBuy(MarketCatalog.MarketListing ml, int qty, ShipInventory hangar) {
        int cost = ml.buyPrice * qty;
        if (s.credits < cost) { s.setStatus("INSUFFICIENT CREDITS (NEED " + cost + " CR)"); return; }
        if (hangar.addOrStack(ml.item, qty)) {
            s.credits -= cost;
            s.setStatus("BOUGHT " + qty + "X " + ml.item.name + " INTO STATION HANGAR");
            StoryEvents.raise(s, StoryEvent.ITEM_BOUGHT);
            StationTrade.bought(s, s.activeStation, ml.item);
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
                if (qty > 0) MarketSales.sell(s, ctx.hangar, item, qty);
                return;
            }
            rowY += 38f;
        }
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
        if (FleetCommand.miners(s).isEmpty()) return false;
        if (clickX < cx + 424f || clickX > cx + 576f) return false;
        FleetCommand.dropOffAtStation(s, s.selectedTarget.marketStation);
        return true;
    }

    private void activateStationTab(StarSystem.MarketStation st, int tab) {
        s.activeStation = st;
        if (tab == 0) { openMarketTerminal(st, "BUY"); }
        else if (tab == 1) { openMarketTerminal(st, "SELL"); }
        else if (tab == 2) { StorageWindow.showStation(s, st); }
        else if (st.isFactory) { s.openFactoryForStation(st); }
        else { s.refineryOpen = true; s.refineryView.reset(); s.setStatus("OPENED " + st.name + " REFINERY"); }
    }

    private void openMarketTerminal(StarSystem.MarketStation st, String mode) {
        String refusal = StationTrade.refusal(s, st);
        if (refusal != null) { s.setStatus(refusal); return; }
        s.marketMode = mode;
        s.marketScrollRow = 0;
        ensureMarketPos();
        s.setStatus("OPENED " + st.name + " " + mode + " TERMINAL");
    }

    private void pickWorldTarget(float clickX, float clickY) {
        Vector3f rayOrigin = new Vector3f(), rayDir = new Vector3f();
        s.camera.screenToRay(clickX, clickY, s.winWidth, s.winHeight, rayOrigin, rayDir);

        TargetInfo celHit = s.starSystem.pickCelestial(rayOrigin, rayDir);
        int astIdx = (s.asteroidField != null) ? s.asteroidField.pick(rayOrigin, rayDir, s.starSystem.orbitTime()) : -1;
        TargetInfo astHit = (astIdx >= 0) ? s.asteroidField.getTargetInfo(astIdx, s.starSystem::orbitTime) : null;
        TargetInfo droneHit = DroneController.pickDrone(s, rayOrigin, rayDir);
        TargetInfo structHit = pickStructure(rayOrigin, rayDir);
        TargetInfo shipHit = s.ship.hitTest(rayOrigin, rayDir) ? TargetInfo.forPlayerShip(s.ship) : null;

        TargetInfo best = closerHit(rayOrigin, celHit, astHit);
        best = closerHit(rayOrigin, best, droneHit);
        best = closerHit(rayOrigin, best, structHit);
        best = closerHit(rayOrigin, best, CombatPicking.pick(s, rayOrigin, rayDir));
        best = closerHit(rayOrigin, best, s.discoveries.pick(s, rayOrigin, rayDir));
        best = closerHit(rayOrigin, best, s.wells.pick(s, rayOrigin, rayDir));
        best = closerHit(rayOrigin, best, spaceinc.directive.Relay.pick(s, rayOrigin, rayDir));
        best = closerHit(rayOrigin, best, s.directive.eldest.pick(s, rayOrigin, rayDir));
        TargetInfo picked = closerHit(rayOrigin, best, shipHit);
        if (picked == null) s.selectedTarget = null;
        else CombatKeys.select(s, picked);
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
        FleetController.drag(s, xpos, ypos);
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
            ? MarketCatalog.listingsFor(s, s.activeStation).size()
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
        if (!s.console.takesChar(codepoint) && !CompanyCard.type(s, codepoint)) SaveMenu.type(s, codepoint);
    }

    public void handleKeyPress(int key, int mods) {
        if (keysAScreenInFront(key) || takesTypedKey(key)) return;
        if (s.peril != Peril.NONE) return;
        if (key == GLFW_KEY_ESCAPE) { handleEscape(); return; }
        if (s.pauseMenuOpen) { SaveMenu.key(s, key); return; }
        if (handleGlobalShortcutKey(key)) return;
        handleFocusKey(key, mods);
    }

    /** The developer console and the company card's name field take keys before the game does. */
    private boolean takesTypedKey(int key) {
        return s.console.takesKey(s, key) || CompanyCard.key(s, key);
    }

    /** The agreement, the main menu and the prologue take keys before the game. */
    private boolean keysAScreenInFront(int key) {
        if (s.legal.isOpen()) LegalController.key(s, key);
        else if (s.atTitle) handleTitleKey(key);
        else if (PrologueCard.isOpen(s)) handlePrologueKey(key);
        else return false;
        return true;
    }

    /** While the prologue shows, ESC skips it and every other key is ignored. */
    private void handlePrologueKey(int key) {
        if (key == GLFW_KEY_ESCAPE) Prologue.skip(s);
    }

    /** On the main menu the only key goes back from a screen to the menu. */
    private void handleTitleKey(int key) {
        if (key == GLFW_KEY_ESCAPE) s.menuSubMode = null;
    }

    private boolean handleGlobalShortcutKey(int key) {
        if (togglePanelKey(key)) return true;
        if (key == GLFW_KEY_X) {
            WarpDrive.toggle(s);
            return true;
        }
        if (key == GLFW_KEY_J && canJumpSelectedGate()) {
            JumpController.useSelectedGate(s);
            return true;
        }
        if (CombatKeys.press(s, key)) return true;
        return GalaxyMapController.pressNumberKey(s, key);
    }

    private boolean togglePanelKey(int key) {
        if (StoryKeys.press(s, key)) return true;
        if (key == GLFW_KEY_C) {
            FleetController.toggle(s);
            return true;
        }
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
            s.unconfirmedJumpId = null;
            s.setStatus(s.galaxyMapOpen ? "OPENED GALAXY MAP" : "CLOSED GALAXY MAP");
            return true;
        }
        return false;
    }

    private boolean canJumpSelectedGate() {
        return s.selectedTarget != null && s.selectedTarget.jumpTargetSystemId != null;
    }

    private void handleEscape() {
        if (s.menuSubMode != null) SaveMenu.leave(s);
        else if (!s.pauseMenuOpen && closesAChoiceOrStoryWindow()) return;
        else if (s.placingStructureType != null) s.placingStructureType = null;
        else if (s.refineryOpen) { s.refineryOpen = false; s.wiringFromNodeId = 0; }
        else if (s.galaxyMapOpen) s.galaxyMapOpen = false;
        else s.pauseMenuOpen = !s.pauseMenuOpen;
    }

    /** Esc first drops a fleet choice, then closes the comms log or factions window. @return true if it did */
    private boolean closesAChoiceOrStoryWindow() {
        if (FleetController.cancelChoice(s)) return true;
        if (!s.storyWindows.anyOpen()) return false;
        s.storyWindows.closeAll();
        return true;
    }

    private void handleFocusKey(int key, int mods) {
        if (key == GLFW_KEY_TAB) {
            int dir = ((mods & GLFW_MOD_SHIFT) != 0) ? -1 : 1;
            s.cameraFocus.cycle(s.starSystem, dir);
            s.setStatus("CAMERA FOCUS: " + s.cameraFocus.name());
        }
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

}
