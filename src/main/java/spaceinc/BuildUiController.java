package spaceinc;

import org.joml.Vector3f;

/**
 * Handles [B] Build Menu clicks and cursor-projected proto structure placement in space.
 */
final class BuildUiController {
    private final GameState s;

    BuildUiController(GameState state) {
        this.s = state;
    }

    boolean handleLeftClick(float cx, float cy) {
        if (s.placingStructureType != null) {
            placeProtoAtCursor();
            return true;
        }
        if (!s.buildMenuOpen) return false;
        float mx = (s.winWidth - BuildOverlay.MODAL_W) * 0.5f;
        float my = (s.winHeight - BuildOverlay.MODAL_H) * 0.5f;
        if (InventoryUiController.hitRect(cx, cy, mx + BuildOverlay.MODAL_W - 26f, my + 5f, 20f, 20f)) {
            s.buildMenuOpen = false;
            return true;
        }
        float rowY = my + 44f;
        for (StructureType t : StructureType.values()) {
            if (InventoryUiController.hitRect(cx, cy, mx + 14f, rowY, BuildOverlay.MODAL_W - 28f, BuildOverlay.ROW_H)) {
                s.buildMenuOpen = false;
                s.placingStructureType = t;
                updatePlacementCursor((float) s.lastMouseX, (float) s.lastMouseY);
                s.setStatus("CLICK IN SPACE TO PLACE " + t.displayName + " (R-CLICK / ESC CANCEL)");
                return true;
            }
            rowY += BuildOverlay.ROW_H + 8f;
        }
        return InventoryUiController.hitRect(cx, cy, mx, my, BuildOverlay.MODAL_W, BuildOverlay.MODAL_H);
    }

    void updatePlacementCursor(float xpos, float ypos) {
        if (s.placingStructureType == null) return;
        Vector3f rayOrigin = new Vector3f(), rayDir = new Vector3f();
        s.camera.screenToRay(xpos, ypos, s.winWidth, s.winHeight, rayOrigin, rayDir);
        if (Math.abs(rayDir.y) < 1e-4f) { s.placementValid = false; return; }
        float t = -rayOrigin.y / rayDir.y;
        if (t <= 0f) { s.placementValid = false; return; }

        s.placementPos.set(rayOrigin).fma(t, rayDir);
        s.placementPos.y = 0f;
        s.placementValid = hasClearance(s.placementPos, s.placingStructureType.radius);
    }

    private void placeProtoAtCursor() {
        if (!s.placementValid) {
            s.setStatus("CANNOT PLACE HERE: TOO CLOSE TO CELESTIAL BODY OR STATION");
            return;
        }
        StructureType type = s.placingStructureType;
        String id = "PSTRUCT_" + (s.nextStructureId++);
        PlayerStructure ps = new PlayerStructure(id, s.currentSystemId, type, s.placementPos);
        s.playerStructures.add(ps);
        s.placingStructureType = null;
        s.selectedTarget = TargetInfo.forStructure(ps);
        s.setStatus("PLACED PROTO " + type.displayName + " - ASSIGN BUILDER DRONES");
    }

    private boolean hasClearance(Vector3f pos, float radius) {
        for (StarSystem.StarBody sb : s.starSystem.stars) {
            if (pos.distance(sb.position) < sb.starType.radius + radius + 14f) return false;
        }
        for (StarSystem.Planet p : s.starSystem.planets) {
            if (pos.distance(p.position) < p.radius + radius + 8f) return false;
        }
        for (StarSystem.MarketStation ms : s.starSystem.marketStations) {
            if (pos.distance(ms.position) < ms.radius + radius + 8f) return false;
        }
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.systemId.equals(s.currentSystemId) && pos.distance(ps.position) < ps.type.radius + radius + 6f) {
                return false;
            }
        }
        return true;
    }
}
