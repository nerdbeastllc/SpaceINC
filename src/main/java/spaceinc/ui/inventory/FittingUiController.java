package spaceinc.ui.inventory;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.items.ShipInventory;

/**
 * Handles mouse interactions for the Ship Fitting window and mod drag-and-drop.
 */
public final class FittingUiController {
    private static final float MIN_W = 560f;
    private static final float MIN_H = 360f;

    private record SlotHit(ModSlotType type, int index) {}

    private final GameState s;

    public FittingUiController(GameState state) {
        this.s = state;
    }

    public boolean handleMouseClick(float cx, float cy) {
        if (!s.fittingOpen) return false;
        float wx = s.fittingX, wy = s.fittingY, w = s.fittingW, h = s.fittingH;
        if (!InventoryUiController.hitRect(cx, cy, wx, wy, w, h)) return false;

        if (InventoryUiController.hitRect(cx, cy, wx + w - 26f, wy + 4f, 20f, 20f)) {
            s.fittingOpen = false;
            return true;
        }
        if (InventoryUiController.hitRect(cx, cy, wx, wy, w, 28f)) {
            s.draggingFitting = true;
            s.fittingDragOffX = cx - wx;
            s.fittingDragOffY = cy - wy;
            return true;
        }
        if (InventoryUiController.hitRect(cx, cy, wx + w - 18f, wy + h - 18f, 18f, 18f)) {
            s.resizingFitting = true;
            return true;
        }
        if (handleUnfitButton(cx, cy, wx, wy)) return true;

        SlotHit hit = findSlotAt(cx, cy);
        if (hit != null) selectOrDragSlot(hit, cx, cy);
        return true;
    }

    private boolean handleUnfitButton(float cx, float cy, float wx, float wy) {
        if (s.selectedFitCategory == null || s.selectedFitSlot < 0) return false;
        if (s.ship.fitting.get(s.selectedFitCategory, s.selectedFitSlot) == null) return false;
        if (!InventoryUiController.hitRect(cx, cy, wx + 262f, wy + 284f, 108f, 28f)) return false;
        unfitToCargo(s.selectedFitCategory, s.selectedFitSlot);
        return true;
    }

    private void selectOrDragSlot(SlotHit hit, float cx, float cy) {
        s.selectedFitCategory = hit.type();
        s.selectedFitSlot = hit.index();
        if (s.ship.fitting.get(hit.type(), hit.index()) != null) {
            s.draggingFitCategory = hit.type();
            s.draggingFitSlot = hit.index();
            s.dragMouseX = cx;
            s.dragMouseY = cy;
        }
    }

    public void handleMouseMove(float xpos, float ypos) {
        if (s.resizingFitting && s.fittingOpen) {
            s.fittingW = clamp(xpos - s.fittingX, MIN_W, s.winWidth - s.fittingX - 16f);
            s.fittingH = clamp(ypos - s.fittingY, MIN_H, s.winHeight - s.fittingY - 16f);
        }
        if (s.draggingFitting && s.fittingOpen) {
            s.fittingX = clamp(xpos - s.fittingDragOffX, 0f, s.winWidth - s.fittingW);
            s.fittingY = clamp(ypos - s.fittingDragOffY, 0f, s.winHeight - s.fittingH);
        }
    }

    public void handleMouseRelease(float cx, float cy) {
        s.draggingFitting = false;
        s.resizingFitting = false;
        if (s.draggingFitCategory == null || s.draggingFitSlot < 0) return;

        SlotHit target = findSlotAt(cx, cy);
        if (target != null && target.type() == s.draggingFitCategory) {
            swapSlots(s.draggingFitCategory, s.draggingFitSlot, target.index());
        } else if (target != null) {
            s.setStatus("REQUIRES " + target.type().label + " SLOT");
        } else if (isOverCargoOnly(cx, cy)) {
            unfitToCargo(s.draggingFitCategory, s.draggingFitSlot);
        }
        s.draggingFitCategory = null;
        s.draggingFitSlot = -1;
    }

    /** The cargo window shows where the mouse is, and the fitting window is not over it. */
    private boolean isOverCargoOnly(float cx, float cy) {
        boolean overFitting = InventoryUiController.hitRect(cx, cy, s.fittingX, s.fittingY, s.fittingW, s.fittingH);
        return s.inventoryOpen && !overFitting
            && InventoryUiController.hitRect(cx, cy, s.invX, s.invY, s.invW, s.invH);
    }

    public boolean tryDropCargoItem(ShipInventory srcInv, ShipInventory.CargoItem item, float cx, float cy) {
        if (!s.fittingOpen || !InventoryUiController.hitRect(cx, cy, s.fittingX, s.fittingY, s.fittingW, s.fittingH)) {
            return false;
        }
        ModSpec mod = ItemCatalog.get().mods.get(item.id);
        if (mod == null) s.setStatus("ONLY SHIP MODIFICATIONS CAN BE FITTED");
        else dropMod(srcInv, item, mod, findSlotAt(cx, cy));
        return true;
    }

    /** Fits a dropped mod in the slot under the mouse, or else the first free one of its kind. */
    private void dropMod(ShipInventory srcInv, ShipInventory.CargoItem item, ModSpec mod, SlotHit hit) {
        if (hit != null && hit.type() != mod.slotType()) {
            s.setStatus("REQUIRES " + hit.type().label + " SLOT");
            return;
        }
        int slotIdx = (hit != null) ? hit.index() : s.ship.fitting.findEmptySlot(mod.slotType());
        if (slotIdx < 0) s.setStatus("NO EMPTY " + mod.slotType().label + " SLOTS");
        else if (canTakeFrom(srcInv)) fitFromCargo(srcInv, item, mod, slotIdx);
    }

    /** Cargo leaves a hangar or storage only while it is open and the ship is beside it. */
    private boolean canTakeFrom(ShipInventory source) {
        if (source == s.ship.inventory) return true;
        boolean shown = StorageWindow.isOpen(s) && StorageWindow.inventory(s) == source;
        return shown && StorageWindow.isInRange(s);
    }

    private void fitFromCargo(ShipInventory srcInv, ShipInventory.CargoItem item, ModSpec mod, int slotIdx) {
        // A unit split off a stack for this drag is not in any inventory.
        boolean stored = srcInv.items.contains(item);
        ModSpec previous = s.ship.fitting.fit(mod.slotType(), slotIdx, mod);
        srcInv.removeUnits(item, 1);
        // The mod coming off must fit in the hold as it is without that mod.
        s.ship.syncFittingStats();
        if (previous != null && !s.ship.inventory.addOrStack(previous.item(), 1)) {
            s.ship.fitting.fit(mod.slotType(), slotIdx, previous);
            s.ship.syncFittingStats();
            if (stored) srcInv.putBack(item, 1);
            else item.count++;
            s.setStatus("CARGO FULL: CANNOT SWAP MOD");
            return;
        }
        s.selectedFitCategory = mod.slotType();
        s.selectedFitSlot = slotIdx;
        s.setStatus("FITTED " + mod.item().name);
    }

    private void unfitToCargo(ModSlotType type, int idx) {
        ModSpec mod = s.ship.fitting.get(type, idx);
        if (mod == null) return;
        // Taking a mod off can shrink the hold, so the room is measured without it.
        s.ship.fitting.unfit(type, idx);
        s.ship.syncFittingStats();
        if (!s.ship.inventory.addOrStack(mod.item(), 1)) {
            s.ship.fitting.fit(type, idx, mod);
            s.ship.syncFittingStats();
            s.setStatus("SHIP CARGO FULL");
            return;
        }
        s.setStatus("UNFITTED " + mod.item().name);
    }

    private void swapSlots(ModSlotType type, int fromIdx, int toIdx) {
        if (fromIdx == toIdx) return;
        ModSpec moved = s.ship.fitting.unfit(type, fromIdx);
        ModSpec displaced = s.ship.fitting.unfit(type, toIdx);
        s.ship.fitting.fit(type, toIdx, moved);
        // Fitting nothing does nothing, so a move into an empty slot leaves none behind.
        s.ship.fitting.fit(type, fromIdx, displaced);
        s.selectedFitCategory = type;
        s.selectedFitSlot = toIdx;
    }

    private SlotHit findSlotAt(float cx, float cy) {
        ModSlotType[] types = ModSlotType.values();
        for (int g = 0; g < types.length; g++) {
            ModSlotType type = types[g];
            float gy = s.fittingY + FittingOverlay.SLOTS_Y_OFF + g * FittingOverlay.GROUP_PITCH;
            int count = s.ship.fitting.slotCount(type);
            for (int i = 0; i < count; i++) {
                float sx = s.fittingX + FittingOverlay.SLOTS_X_OFF + i * (FittingOverlay.SLOT_SIZE + FittingOverlay.SLOT_GAP);
                if (InventoryUiController.hitRect(cx, cy, sx, gy, FittingOverlay.SLOT_SIZE, FittingOverlay.SLOT_SIZE)) {
                    return new SlotHit(type, i);
                }
            }
        }
        return null;
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
