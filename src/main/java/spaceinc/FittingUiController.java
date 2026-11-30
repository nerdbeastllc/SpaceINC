package spaceinc;

/**
 * Handles mouse interactions for the Ship Fitting window and mod drag-and-drop.
 */
final class FittingUiController {
    private static final float MIN_W = 560f;
    private static final float MIN_H = 360f;

    private record SlotHit(ModSlotType type, int index) {}

    private final GameState s;

    FittingUiController(GameState state) {
        this.s = state;
    }

    boolean handleMouseClick(float cx, float cy) {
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

    void handleMouseMove(float xpos, float ypos) {
        if (s.resizingFitting && s.fittingOpen) {
            s.fittingW = clamp(xpos - s.fittingX, MIN_W, s.winWidth - s.fittingX - 16f);
            s.fittingH = clamp(ypos - s.fittingY, MIN_H, s.winHeight - s.fittingY - 16f);
        }
        if (s.draggingFitting && s.fittingOpen) {
            s.fittingX = clamp(xpos - s.fittingDragOffX, 0f, s.winWidth - s.fittingW);
            s.fittingY = clamp(ypos - s.fittingDragOffY, 0f, s.winHeight - s.fittingH);
        }
    }

    void handleMouseRelease(float cx, float cy) {
        s.draggingFitting = false;
        s.resizingFitting = false;
        if (s.draggingFitCategory == null || s.draggingFitSlot < 0) return;

        SlotHit target = findSlotAt(cx, cy);
        if (target != null && target.type() == s.draggingFitCategory) {
            swapSlots(s.draggingFitCategory, s.draggingFitSlot, target.index());
        } else if (target != null) {
            s.setStatus("REQUIRES " + target.type().label + " SLOT");
        } else if (s.inventoryOpen && InventoryUiController.hitRect(cx, cy, s.invX, s.invY, s.invW, s.invH)) {
            unfitToCargo(s.draggingFitCategory, s.draggingFitSlot);
        }
        s.draggingFitCategory = null;
        s.draggingFitSlot = -1;
    }

    boolean tryDropCargoItem(ShipInventory srcInv, ShipInventory.CargoItem item, float cx, float cy) {
        if (!s.fittingOpen || !InventoryUiController.hitRect(cx, cy, s.fittingX, s.fittingY, s.fittingW, s.fittingH)) {
            return false;
        }
        ModSpec mod = ItemCatalog.get().mods.get(item.id);
        if (mod == null) {
            s.setStatus("ONLY SHIP MODIFICATIONS CAN BE FITTED");
            return true;
        }
        SlotHit hit = findSlotAt(cx, cy);
        if (hit != null && hit.type() != mod.slotType()) {
            s.setStatus("REQUIRES " + hit.type().label + " SLOT");
            return true;
        }
        int slotIdx = (hit != null) ? hit.index() : s.ship.fitting.findEmptySlot(mod.slotType());
        if (slotIdx < 0) {
            s.setStatus("NO EMPTY " + mod.slotType().label + " SLOTS");
            return true;
        }
        fitFromCargo(srcInv, item, mod, slotIdx);
        return true;
    }

    private void fitFromCargo(ShipInventory srcInv, ShipInventory.CargoItem item, ModSpec mod, int slotIdx) {
        ModSpec previous = s.ship.fitting.fit(mod.slotType(), slotIdx, mod);
        srcInv.removeUnits(item, 1);
        if (previous != null && !s.ship.inventory.addOrStack(previous.item(), 1)) {
            s.ship.fitting.fit(mod.slotType(), slotIdx, previous);
            srcInv.addOrStack(item.spec, 1);
            s.setStatus("CARGO FULL: CANNOT SWAP MOD");
            return;
        }
        s.ship.syncFittingStats();
        s.selectedFitCategory = mod.slotType();
        s.selectedFitSlot = slotIdx;
        s.setStatus("FITTED " + mod.item().name);
    }

    private void unfitToCargo(ModSlotType type, int idx) {
        ModSpec mod = s.ship.fitting.get(type, idx);
        if (mod == null) return;
        if (!s.ship.inventory.addOrStack(mod.item(), 1)) {
            s.setStatus("SHIP CARGO FULL");
            return;
        }
        s.ship.fitting.unfit(type, idx);
        s.ship.syncFittingStats();
        s.setStatus("UNFITTED " + mod.item().name);
    }

    private void swapSlots(ModSlotType type, int fromIdx, int toIdx) {
        if (fromIdx == toIdx) return;
        ModSpec a = s.ship.fitting.get(type, fromIdx);
        ModSpec b = s.ship.fitting.get(type, toIdx);
        s.ship.fitting.fit(type, toIdx, a);
        s.ship.fitting.fit(type, fromIdx, b);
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
