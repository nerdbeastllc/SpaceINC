package spaceinc.ui.inventory;

import spaceinc.drones.DroneController;
import spaceinc.drones.FleetCommand;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.ShipInventory;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.ui.UiWindow;
import spaceinc.ui.WindowRect;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Handles all Ship Cargo & Station Hangar grid interactions: selection, dragging,
 * stack splitting (Shift+Drag & Ctrl+Click slider), scrolling, and cross-window transfers.
 */
public class InventoryUiController {
    private final GameState s;

    public InventoryUiController(GameState state) {
        this.s = state;
    }

    private static final class Pt {
        final float x, y;
        Pt(float x, float y) { this.x = x; this.y = y; }
    }

    private static final class InvWin {
        final ShipInventory inv;
        final float x, y, w, h;
        InvWin(ShipInventory inv, Pt pos, Pt size) {
            this.inv = inv;
            this.x = pos.x;
            this.y = pos.y;
            this.w = size.x;
            this.h = size.y;
        }
    }

    private static int visibleRows(float h) {
        return Math.max(2, (int) ((h - 140f) / 72f));
    }

    public boolean tryScroll(float cx, float cy, double yoff) {
        Pt p = new Pt(cx, cy);
        // The hangar window is drawn over the ship's, so it takes the wheel first.
        if (StorageWindow.isOpen(s) && scrollIfInside(stationWin(), p, yoff)) return true;
        return s.inventoryOpen && scrollIfInside(shipWin(), p, yoff);
    }

    private InvWin shipWin() {
        return new InvWin(s.ship.inventory, new Pt(s.invX, s.invY), new Pt(s.invW, s.invH));
    }

    private InvWin stationWin() {
        return new InvWin(StorageWindow.inventory(s), new Pt(s.stationInvX, s.stationInvY), new Pt(s.stationInvW, s.stationInvH));
    }

    private static boolean scrollIfInside(InvWin win, Pt p, double yoff) {
        if (!hitRect(p.x, p.y, win.x, win.y, win.w, win.h)) return false;
        int maxScroll = Math.max(0, ShipInventory.ROWS - visibleRows(win.h));
        win.inv.scrollRow = Math.max(0, Math.min(maxScroll, win.inv.scrollRow - (int) Math.signum(yoff)));
        return true;
    }

    public boolean handleStationHangarClick(float clickX, float clickY, int mods) {
        InvWin win = stationWin();
        Pt p = new Pt(clickX, clickY);
        if (hitRect(p.x, p.y, win.x + win.w - 26f, win.y + 4f, 20f, 20f)) {
            s.stationHangarOpen = false;
            s.setStatus("CLOSED " + StorageWindow.title(s));
            return true;
        }
        if (hitRect(p.x, p.y, win.x + win.w - 18f, win.y + win.h - 18f, 18f, 18f)) {
            s.resizingStationInv = true;
            return true;
        }
        if (tryStationButtons(p, win)) return true;
        if (!hitRect(p.x, p.y, win.x, win.y, win.w, win.h)) return false;
        if (tryScrollbarGrab(win, p)) return true;
        if (tryBeginItemInteraction(win, p, mods)) return true;

        s.draggingStationInv = true;
        s.stationDragOffX = p.x - win.x;
        s.stationDragOffY = p.y - win.y;
        return true;
    }

    /** The hangar window's SORT and PICKUP buttons and its transfer to the ship. */
    private boolean tryStationButtons(Pt p, InvWin win) {
        if (trySortClick(InventorySortButton.onHangarWindow(s), win.inv, p)) return true;
        if (LogisticsPickupButton.tryClick(s, p.x, p.y)) return true;
        if (win.inv.selectedItem == null
            || !hitRect(p.x, p.y, win.x + win.w - 146f, win.y + win.h - 48f, 126f, 30f)) {
            return false;
        }
        transferWholeStack(win.inv.selectedItem, win.inv, s.ship.inventory);
        return true;
    }

    public boolean handleInventoryRightClick(float mx, float my) {
        if (!s.inventoryOpen) return false;
        InvWin win = shipWin();
        ShipInventory.CargoItem hit = findItemAt(win, new Pt(mx, my));
        if (hit == null || !"DRONE".equals(hit.kind)) {
            s.droneMenuTarget = null;
            return false;
        }
        win.inv.selectedItem = hit;
        s.droneMenuTarget = hit;
        s.droneMenuX = Math.min(s.winWidth - 164f, mx);
        s.droneMenuY = Math.min(s.winHeight - 44f, my);
        return true;
    }

    public boolean handleDroneMenuClick(float cx, float cy) {
        if (s.droneMenuTarget == null) return false;
        ShipInventory.CargoItem target = s.droneMenuTarget;
        s.droneMenuTarget = null;
        if (!hitRect(cx, cy, s.droneMenuX, s.droneMenuY, 156f, 36f)) return false;
        DroneController.deployStack(s, s.ship.inventory, target);
        return true;
    }

    public boolean handleShipInventoryClick(float clickX, float clickY, int mods) {
        InvWin win = shipWin();
        Pt p = new Pt(clickX, clickY);
        if (hitRect(p.x, p.y, win.x + win.w - 26f, win.y + 4f, 20f, 20f)) {
            closeShipInventory();
            return true;
        }
        if (hitRect(p.x, p.y, win.x + win.w - 18f, win.y + win.h - 18f, 18f, 18f)) {
            s.resizingInv = true;
            return true;
        }
        if (tryRecallAllClick(p, win)) return true;
        if (!hitRect(p.x, p.y, win.x, win.y, win.w, win.h)) return false;
        if (tryShipCargoActions(p, win, mods)) return true;

        s.draggingInv = true;
        s.invDragOffX = p.x - win.x;
        s.invDragOffY = p.y - win.y;
        return true;
    }

    private void closeShipInventory() {
        s.inventoryOpen = false;
        s.draggingItem = null;
        s.splitSourceItem = null;
        s.splitDialogTarget = null;
        s.setStatus("CLOSED CORVETTE CARGO HOLD");
    }

    private boolean tryRecallAllClick(Pt p, InvWin win) {
        if (DroneController.countDeployedInSystem(s) <= 0) return false;
        if (!hitRect(p.x, p.y, win.x + win.w - 134f, win.y + 4f, 102f, 20f)) return false;
        FleetCommand.recallAll(s);
        return true;
    }

    private boolean tryShipCargoActions(Pt p, InvWin win, int mods) {
        if (trySortClick(InventorySortButton.onShipWindow(s), win.inv, p)) return true;
        if (canDeploySelectedDrone(p, win)) {
            DroneController.deployStack(s, s.ship.inventory, s.ship.inventory.selectedItem);
            return true;
        }
        if (canTransferToStation(p, win)) {
            transferWholeStack(s.ship.inventory.selectedItem, s.ship.inventory, StorageWindow.inventory(s));
            return true;
        }
        return tryScrollbarGrab(win, p) || tryBeginItemInteraction(win, p, mods);
    }

    private boolean trySortClick(WindowRect button, ShipInventory inv, Pt p) {
        if (!InventorySortButton.isHit(button, p.x, p.y)) return false;
        InventorySortButton.sort(s, inv);
        return true;
    }

    private boolean canDeploySelectedDrone(Pt p, InvWin win) {
        ShipInventory.CargoItem sel = s.ship.inventory.selectedItem;
        if (sel == null || !"DRONE".equals(sel.kind)) return false;
        boolean transferShown = StorageWindow.isOpen(s);
        float bx = transferShown ? (win.x + win.w - 252f) : (win.x + win.w - 146f);
        float bw = transferShown ? 98f : 126f;
        return hitRect(p.x, p.y, bx, win.y + win.h - 48f, bw, 30f);
    }

    private static ShipInventory.CargoItem findItemAt(InvWin win, Pt p) {
        float gridX = win.x + 16f, gridY = win.y + 72f, step = 72f;
        int col = (int) Math.floor((p.x - gridX) / step);
        int visRow = (int) Math.floor((p.y - gridY) / step);
        if (!isInsideVisibleGrid(col, visRow, win.h)) return null;
        if (p.x > gridX + col * step + 64f || p.y > gridY + visRow * step + 64f) return null;
        return win.inv.getItemAt(col, visRow + win.inv.scrollRow);
    }

    private boolean canTransferToStation(Pt p, InvWin win) {
        return s.ship.inventory.selectedItem != null && StorageWindow.isOpen(s)
            && hitRect(p.x, p.y, win.x + win.w - 146f, win.y + win.h - 48f, 126f, 30f);
    }

    private boolean tryScrollbarGrab(InvWin win, Pt p) {
        float trackH = Math.max(64f, win.h - 140f);
        if (!hitRect(p.x, p.y, win.x + win.w - 22f, win.y + 72f, 18f, trackH)) return false;
        s.draggingScrollInv = win.inv;
        s.draggingScrollWinY = win.y;
        s.draggingScrollTrackH = trackH;
        updateScrollFromMouse(win.inv, win.y, trackH, p.y);
        return true;
    }

    public void handleSplitDialogClick(float clickX, float clickY) {
        float dx = (s.winWidth - 340f) * 0.5f, dy = (s.winHeight - 160f) * 0.5f;
        float trackX = dx + 20f, trackW = 300f;
        if (hitRect(clickX, clickY, trackX - 8f, dy + 56f, trackW + 16f, 32f)) {
            s.draggingSlider = true;
            updateSliderAmount(clickX, trackX, trackW);
            return;
        }
        float btnY = dy + 114f;
        if (hitRect(clickX, clickY, dx + 20f, btnY, 136f, 32f)) {
            confirmSplitDialog();
        } else if (hitRect(clickX, clickY, dx + 184f, btnY, 136f, 32f)) {
            s.splitDialogTarget = null;
            s.splitDialogInventory = null;
        }
    }

    private void confirmSplitDialog() {
        ShipInventory targetInv = (s.splitDialogInventory != null) ? s.splitDialogInventory : s.ship.inventory;
        int[] empty = targetInv.findFirstEmptySlot();
        if (empty != null) {
            ShipInventory.CargoItem split = targetInv.detachSplit(s.splitDialogTarget, s.splitDialogAmount);
            if (split != null) targetInv.dropSplitItem(split, s.splitDialogTarget, empty[0], empty[1]);
        }
        s.splitDialogTarget = null;
        s.splitDialogInventory = null;
    }

    public void handleMouseMove(float xpos, float ypos) {
        s.dragMouseX = xpos;
        s.dragMouseY = ypos;
        if (s.draggingSlider && s.splitDialogTarget != null) {
            float dx = (s.winWidth - 340f) * 0.5f;
            updateSliderAmount(xpos, dx + 20f, 300f);
        }
        if (s.draggingScrollInv != null) {
            updateScrollFromMouse(s.draggingScrollInv, s.draggingScrollWinY, s.draggingScrollTrackH, ypos);
        }
        updateWindowResize(xpos, ypos);
        updateWindowDrag(xpos, ypos);
    }

    private void updateWindowResize(float xpos, float ypos) {
        if (s.resizingInv && s.inventoryOpen) {
            s.invW = clamp(xpos - s.invX, UiWindow.SHIP_INVENTORY.minWidth, s.winWidth - s.invX - 16f);
            s.invH = clamp(ypos - s.invY, UiWindow.SHIP_INVENTORY.minHeight, s.winHeight - s.invY - 16f);
            clampScroll(s.ship.inventory, s.invH);
        }
        if (s.resizingStationInv && StorageWindow.isOpen(s)) {
            s.stationInvW = clamp(xpos - s.stationInvX, UiWindow.STATION_HANGAR.minWidth, s.winWidth - s.stationInvX - 16f);
            s.stationInvH = clamp(ypos - s.stationInvY, UiWindow.STATION_HANGAR.minHeight, s.winHeight - s.stationInvY - 16f);
            clampScroll(StorageWindow.inventory(s), s.stationInvH);
        }
    }

    private void updateWindowDrag(float xpos, float ypos) {
        if (s.draggingInv && s.inventoryOpen) {
            s.invX = clamp(xpos - s.invDragOffX, 0f, s.winWidth - s.invW);
            s.invY = clamp(ypos - s.invDragOffY, 0f, s.winHeight - s.invH);
        }
        if (s.draggingStationInv && s.stationHangarOpen) {
            s.stationInvX = clamp(xpos - s.stationDragOffX, 0f, s.winWidth - s.stationInvW);
            s.stationInvY = clamp(ypos - s.stationDragOffY, 0f, s.winHeight - s.stationInvH);
        }
    }

    private static void clampScroll(ShipInventory inv, float winH) {
        int maxScroll = Math.max(0, ShipInventory.ROWS - visibleRows(winH));
        inv.scrollRow = Math.min(inv.scrollRow, maxScroll);
    }

    private boolean tryBeginItemInteraction(InvWin win, Pt p, int mods) {
        float gridX = win.x + 16f, gridY = win.y + 72f, step = 72f;
        int col = (int) Math.floor((p.x - gridX) / step);
        int visRow = (int) Math.floor((p.y - gridY) / step);
        if (!isInsideVisibleGrid(col, visRow, win.h)) return false;
        if (p.x > gridX + col * step + 64f || p.y > gridY + visRow * step + 64f) return false;

        ShipInventory.CargoItem hit = win.inv.getItemAt(col, visRow + win.inv.scrollRow);
        if (hit == null) return false;
        win.inv.selectedItem = hit;
        s.selectedTarget = TargetInfo.forCargoItem(hit, s.ship);
        s.setStatus("INSPECTING: " + hit.name);
        beginItemDragOrSplit(win, hit, p, mods);
        return true;
    }

    private static boolean isInsideVisibleGrid(int col, int visRow, float winH) {
        return col >= 0 && col < ShipInventory.COLS && visRow >= 0 && visRow < visibleRows(winH);
    }

    private void beginItemDragOrSplit(InvWin win, ShipInventory.CargoItem hit, Pt p, int mods) {
        boolean isCtrl = (mods & (GLFW_MOD_CONTROL | GLFW_MOD_SUPER)) != 0;
        boolean isShift = (mods & GLFW_MOD_SHIFT) != 0;

        if (isCtrl && canSplitItem(hit)) {
            s.splitDialogTarget = hit;
            s.splitDialogInventory = win.inv;
            s.splitDialogAmount = Math.max(1, hit.count / 2);
            return;
        }
        if (isShift && canSplitItem(hit)) {
            ShipInventory.CargoItem split = win.inv.detachSplit(hit, (hit.count + 1) / 2);
            if (split != null) { startDragging(split, hit, win.inv, p); return; }
        }
        startDragging(hit, null, win.inv, p);
    }

    private static boolean canSplitItem(ShipInventory.CargoItem hit) {
        return hit.stackable && hit.count > 1;
    }

    private void startDragging(ShipInventory.CargoItem item, ShipInventory.CargoItem splitSrc,
                               ShipInventory srcInv, Pt p) {
        s.draggingItem = item;
        s.splitSourceItem = splitSrc;
        s.draggingFromInventory = srcInv;
        s.dragMouseX = p.x;
        s.dragMouseY = p.y;
    }

    public void handleItemDrop(float clickX, float clickY) {
        ShipInventory srcInv = (s.draggingFromInventory != null) ? s.draggingFromInventory : s.ship.inventory;
        Pt p = new Pt(clickX, clickY);
        InvWin dest = findDropWindow(p);

        if (dest != null && dest.inv == srcInv) dropInSameInventory(dest, p);
        else if (dest != null && StorageWindow.isOpen(s)) dropAcrossInventories(srcInv, dest, p);
        // Anywhere else, such as a window whose partner has closed, the drag is undone.
        else restoreSplitIfNeeded();

        clearDragState();
    }

    public void clearDragState() {
        s.draggingItem = null;
        s.splitSourceItem = null;
        s.draggingFromInventory = null;
    }

    public void restoreSplitOnExternalDrop() {
        restoreSplitIfNeeded();
    }

    private InvWin findDropWindow(Pt p) {
        // The hangar window is drawn over the ship's, so it gets a drop on both.
        if (StorageWindow.isOpen(s) && hitRect(p.x, p.y, s.stationInvX, s.stationInvY, s.stationInvW, s.stationInvH)) {
            return stationWin();
        }
        if (s.inventoryOpen && hitRect(p.x, p.y, s.invX, s.invY, s.invW, s.invH)) {
            return shipWin();
        }
        return null;
    }

    private void dropInSameInventory(InvWin win, Pt p) {
        int col = (int) Math.floor((p.x - (win.x + 16f)) / 72f);
        int lastShown = win.inv.scrollRow + visibleRows(win.h) - 1;
        int row = Math.min(lastShown, (int) Math.floor((p.y - (win.y + 72f)) / 72f) + win.inv.scrollRow);
        if (s.splitSourceItem != null) win.inv.dropSplitItem(s.draggingItem, s.splitSourceItem, col, row);
        else win.inv.moveItemTo(s.draggingItem, col, row);
    }

    private void dropAcrossInventories(ShipInventory srcInv, InvWin dest, Pt p) {
        if (!StorageWindow.isInRange(s)) {
            restoreSplitIfNeeded();
            return;
        }
        if (!dest.inv.canFit(s.draggingItem.getTotalMassKg(), s.draggingItem.getTotalVolumeM3())) {
            s.setStatus("DESTINATION CARGO CAPACITY EXCEEDED");
            restoreSplitIfNeeded();
            return;
        }
        int col = (int) clamp((float) Math.floor((p.x - (dest.x + 16f)) / 72f), 0, ShipInventory.COLS - 1);
        int row = (int) clamp((float) Math.floor((p.y - (dest.y + 72f)) / 72f) + dest.inv.scrollRow, 0, ShipInventory.ROWS - 1);
        placeTransferredItem(srcInv, dest.inv, col, row);
    }

    private void placeTransferredItem(ShipInventory srcInv, ShipInventory destInv, int col, int row) {
        ShipInventory.CargoItem copy = new ShipInventory.CargoItem(s.draggingItem.spec, s.draggingItem.count, col, row);
        ShipInventory.CargoItem occupant = destInv.getItemAt(col, row);
        if (occupant == null) {
            destInv.items.add(copy);
            destInv.selectedItem = copy;
        } else if (occupant.stackable && occupant.id.equals(copy.id)) {
            occupant.count += copy.count;
            destInv.selectedItem = occupant;
        } else {
            int[] empty = destInv.findFirstEmptySlot();
            if (empty == null) { s.setStatus("NO EMPTY SLOTS IN DESTINATION"); restoreSplitIfNeeded(); return; }
            copy.gridCol = empty[0]; copy.gridRow = empty[1];
            destInv.items.add(copy);
            destInv.selectedItem = copy;
        }
        if (s.splitSourceItem == null) srcInv.removeUnits(s.draggingItem, s.draggingItem.count);
        s.setStatus("TRANSFERRED " + copy.count + "X " + copy.name);
        notedIfStored(destInv);
    }

    /** Cargo moved off the ship is news to the story. */
    private void notedIfStored(ShipInventory to) {
        if (to != s.ship.inventory) StoryEvents.raise(s, StoryEvent.HANGAR_STORED);
    }

    private void restoreSplitIfNeeded() {
        if (s.splitSourceItem == null) return;
        ShipInventory from = (s.draggingFromInventory != null) ? s.draggingFromInventory : s.ship.inventory;
        from.putBack(s.splitSourceItem, s.draggingItem.count);
    }

    private void transferWholeStack(ShipInventory.CargoItem item, ShipInventory from, ShipInventory to) {
        if (!StorageWindow.isInRange(s)) return;
        int qty = item.count;
        if (to.addOrStack(item.spec, qty)) {
            from.removeUnits(item, qty);
            s.setStatus("TRANSFERRED " + qty + "X " + item.name);
            notedIfStored(to);
        } else {
            s.setStatus("DESTINATION CARGO CAPACITY EXCEEDED");
        }
    }

    private void updateSliderAmount(float mouseX, float trackX, float trackW) {
        if (s.splitDialogTarget == null || s.splitDialogTarget.count <= 1) return;
        float t = clamp((mouseX - trackX) / trackW, 0f, 1f);
        int maxTake = s.splitDialogTarget.count - 1;
        s.splitDialogAmount = Math.max(1, Math.min(maxTake, Math.round(1 + t * (maxTake - 1))));
    }

    private static void updateScrollFromMouse(ShipInventory inv, float winY, float trackH, float mouseY) {
        float t = clamp((mouseY - (winY + 72f)) / Math.max(1f, trackH), 0f, 1f);
        int visRows = visibleRows(trackH + 140f);
        inv.scrollRow = Math.round(t * Math.max(0, ShipInventory.ROWS - visRows));
    }

    public static boolean hitRect(float px, float py, float rx, float ry, float rw, float rh) {
        return px >= rx && px <= rx + rw && py >= ry && py <= ry + rh;
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
