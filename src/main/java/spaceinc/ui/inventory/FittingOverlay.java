package spaceinc.ui.inventory;

import spaceinc.game.GameState;
import spaceinc.items.ModSpec;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.items.ModSlotType;
import spaceinc.ship.ShipFitting;

/**
 * Renders the movable, resizable Ship Fitting window and dragged mod preview.
 */
public final class FittingOverlay {
    public static final float SLOT_SIZE = 54f;
    static final float SLOT_GAP = 8f;
    static final float GROUP_PITCH = 80f;
    static final float SLOTS_X_OFF = 16f;
    public static final float SLOTS_Y_OFF = 56f;

    private FittingOverlay() {}

    public static void draw(HudOverlay hud, GameState s) {
        if (!s.fittingOpen) return;
        float wx = s.fittingX, wy = s.fittingY, w = s.fittingW, h = s.fittingH;

        drawFrame(hud, wx, wy, w, h);
        drawSlotGroups(hud, s, wx, wy);
        drawStatsPanel(hud, s, wx, wy, w, h);
        hud.drawRect(wx + w - 14f, wy + h - 14f, 10f, 10f, HudOverlay.CYAN);
    }

    private static void drawFrame(HudOverlay hud, float wx, float wy, float w, float h) {
        hud.drawRect(wx, wy, w, h, new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.94f));
        hud.drawRect(wx, wy, w, 28f, new HudOverlay.Rgba(0.08f, 0.14f, 0.22f, 0.96f));
        hud.drawRect(wx, wy, w, 2f, HudOverlay.CYAN);
        hud.drawText(wx + 12f, wy + 8f, 1.55f, "PLAYER CORVETTE // SHIP FITTING", HudOverlay.CYAN);
        hud.drawRect(wx + w - 26f, wy + 4f, 20f, 20f, new HudOverlay.Rgba(0.32f, 0.08f, 0.10f, 0.92f));
        hud.drawText(wx + w - 20f, wy + 8f, 1.5f, "X", HudOverlay.WHITE);
    }

    private static void drawSlotGroups(HudOverlay hud, GameState s, float wx, float wy) {
        ModSlotType[] types = ModSlotType.values();
        for (int g = 0; g < types.length; g++) {
            ModSlotType type = types[g];
            float gy = wy + SLOTS_Y_OFF + g * GROUP_PITCH;
            int count = s.ship.fitting.slotCount(type);
            int fitted = s.ship.fitting.fittedCount(type);
            hud.drawText(wx + SLOTS_X_OFF, gy - 16f, 1.25f,
                type.groupTitle + " (" + fitted + "/" + count + ")", type.accent());
            for (int i = 0; i < count; i++) {
                float sx = wx + SLOTS_X_OFF + i * (SLOT_SIZE + SLOT_GAP);
                drawSlot(hud, s, type, i, sx, gy);
            }
        }
    }

    private static void drawSlot(HudOverlay hud, GameState s, ModSlotType type, int idx, float sx, float sy) {
        ModSpec mod = s.ship.fitting.get(type, idx);
        boolean isDragged = s.draggingFitCategory == type && s.draggingFitSlot == idx;
        boolean selected = s.selectedFitCategory == type && s.selectedFitSlot == idx;
        HudOverlay.Rgba accent = type.accent();

        if (selected) hud.drawRect(sx - 2f, sy - 2f, SLOT_SIZE + 4f, SLOT_SIZE + 4f, HudOverlay.CYAN);
        if (mod == null || isDragged) {
            hud.drawRect(sx, sy, SLOT_SIZE, SLOT_SIZE, new HudOverlay.Rgba(0.06f, 0.09f, 0.14f, 0.92f));
            hud.drawRect(sx, sy, SLOT_SIZE, 2f, new HudOverlay.Rgba(accent.r, accent.g, accent.b, 0.55f));
            hud.drawText(sx + 8f, sy + 22f, 1.15f, type.label.substring(0, 3), HudOverlay.MUTED);
            return;
        }
        hud.drawRect(sx, sy, SLOT_SIZE, SLOT_SIZE,
            new HudOverlay.Rgba(accent.r * 0.48f, accent.g * 0.48f, accent.b * 0.48f, 0.95f));
        hud.drawRect(sx, sy, SLOT_SIZE, 3f, accent);
        hud.drawTextFitted(new HudOverlay.Pos(sx + 6f, sy + 18f), SLOT_SIZE - 12f, 1.25f, mod.item().shortCode,
            HudOverlay.WHITE);
        hud.drawText(sx + 6f, sy + 36f, 1.05f, "FIT", accent);
    }

    private static void drawStatsPanel(HudOverlay hud, GameState s, float wx, float wy, float w, float h) {
        float px = wx + 250f, py = wy + 44f, pw = Math.max(240f, w - 266f), ph = h - 62f;
        hud.drawRect(px, py, pw, ph, new HudOverlay.Rgba(0.04f, 0.07f, 0.12f, 0.90f));
        hud.drawText(px + 12f, py + 10f, 1.35f, "SHIP PERFORMANCE", HudOverlay.GOLD);

        float ty = py + 34f;
        drawStatLine(hud, px + 12f, ty, "CRUISE SPEED", String.format("%.0f KM/S", s.ship.maxSpeed(false)));
        drawStatLine(hud, px + 12f, ty + 20f, "BOOST SPEED", String.format("%.0f KM/S", s.ship.maxSpeed(true)));
        drawStatLine(hud, px + 12f, ty + 40f, "TURN RATE", String.format("%.1f RAD/S", s.ship.turnRate()));
        drawStatLine(hud, px + 12f, ty + 60f, "SHIELD",
            String.format("%.0f HP (+%.0f/S)", s.ship.maxShieldHp(), s.ship.shieldRegen()));
        drawStatLine(hud, px + 12f, ty + 80f, "HULL ARMOR", String.format("%.0f HP  (EHP %.0f)",
            s.ship.maxHullHp(), s.ship.maxShieldHp() + s.ship.maxHullHp()));
        drawStatLine(hud, px + 12f, ty + 100f, "CARGO CAP",
            String.format("%.0f KG / %.0f M3", s.ship.inventory.maxMassKg, s.ship.inventory.maxVolumeM3));
        drawStatLine(hud, px + 12f, ty + 120f, "WEAPONS",
            weaponsLine(s.ship.fitting));

        drawSelectedSlotInfo(hud, s, px, py + 180f, pw);
    }

    /** How many weapons are fitted, out of the slots, and their damage per second. */
    static String weaponsLine(ShipFitting fitting) {
        return String.format("%d/%d  (%.0f DPS)", fitting.fittedCount(ModSlotType.WEAPON),
            fitting.slotCount(ModSlotType.WEAPON), fitting.weaponDps());
    }

    private static void drawStatLine(HudOverlay hud, float x, float y, String label, String value) {
        hud.drawText(x, y, 1.2f, label + ":", HudOverlay.MUTED);
        hud.drawText(x + 116f, y, 1.2f, value, HudOverlay.WHITE);
    }

    private static void drawSelectedSlotInfo(HudOverlay hud, GameState s, float px, float sy, float pw) {
        hud.drawRect(px + 10f, sy, pw - 20f, 1.5f, new HudOverlay.Rgba(0.14f, 0.24f, 0.36f, 0.90f));
        if (s.selectedFitCategory == null || s.selectedFitSlot < 0) {
            hud.drawText(px + 12f, sy + 14f, 1.2f, "DRAG MODS FROM CARGO TO FIT", HudOverlay.MUTED);
            return;
        }
        ModSpec mod = s.ship.fitting.get(s.selectedFitCategory, s.selectedFitSlot);
        if (mod == null) {
            hud.drawText(px + 12f, sy + 14f, 1.25f,
                "EMPTY " + s.selectedFitCategory.label + " SLOT", s.selectedFitCategory.accent());
            hud.drawText(px + 12f, sy + 34f, 1.15f, "DROP A " + s.selectedFitCategory.label + " MOD HERE", HudOverlay.MUTED);
            return;
        }
        hud.drawText(px + 12f, sy + 14f, 1.3f, mod.item().name, HudOverlay.WHITE);
        hud.drawText(px + 12f, sy + 34f, 1.15f, mod.summary(), s.selectedFitCategory.accent());
        hud.drawRect(px + 12f, sy + 60f, 108f, 28f, new HudOverlay.Rgba(0.26f, 0.14f, 0.10f, 0.95f));
        hud.drawText(px + 34f, sy + 68f, 1.25f, "UNFIT", HudOverlay.WHITE);
    }

    /** A mod being dragged out of its slot, at the cursor; drawn after every window, so it is on top. */
    public static void drawDraggedMod(HudOverlay hud, GameState s) {
        if (!s.fittingOpen || s.draggingFitCategory == null || s.draggingFitSlot < 0) return;
        ModSpec mod = s.ship.fitting.get(s.draggingFitCategory, s.draggingFitSlot);
        if (mod == null) return;
        HudOverlay.Rgba accent = s.draggingFitCategory.accent();
        float x = s.dragMouseX - SLOT_SIZE * 0.5f, y = s.dragMouseY - SLOT_SIZE * 0.5f;
        hud.drawRect(x, y, SLOT_SIZE, SLOT_SIZE,
            new HudOverlay.Rgba(accent.r * 0.55f, accent.g * 0.55f, accent.b * 0.55f, 0.92f));
        hud.drawRect(x, y, SLOT_SIZE, 3f, accent);
        hud.drawTextFitted(new HudOverlay.Pos(x + 6f, y + 18f), SLOT_SIZE - 12f, 1.25f, mod.item().shortCode,
            HudOverlay.WHITE);
    }
}
