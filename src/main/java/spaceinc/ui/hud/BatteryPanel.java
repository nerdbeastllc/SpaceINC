package spaceinc.ui.hud;

import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.ModSlotType;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.ui.WindowRect;
import spaceinc.ui.inventory.FittingOverlay;
import spaceinc.ui.inventory.StorageWindow;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.config.ItemCatalog;
import spaceinc.config.StructureCombatRules;
import spaceinc.items.ModSpec;
import spaceinc.items.ShipInventory;

/**
 * The guns of a selected weapon battery, shown under its card. Weapon mods dragged from
 * the ship's cargo, or the battery's own storage, onto the panel are fitted; clicking a
 * fitted gun takes it off into the ship's cargo. The ship has to be beside the battery.
 */
public final class BatteryPanel {
    static final float GAP = 8f;
    static final float HEIGHT = 104f;
    static final float SLOT = FittingOverlay.SLOT_SIZE;
    static final float SLOTS_X = 14f;
    static final float SLOTS_Y = 34f;
    private static final HudOverlay.Rgba BACKGROUND = new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.88f);
    private static final HudOverlay.Rgba EMPTY = new HudOverlay.Rgba(0.06f, 0.09f, 0.14f, 0.92f);

    private BatteryPanel() {}

    /** The finished battery whose panel shows: the selected target, if it is one. */
    static PlayerStructure shown(GameState s) {
        TargetInfo sel = s.selectedTarget;
        PlayerStructure ps = sel == null ? null : sel.playerStructure;
        return ps != null && !ps.proto && ps.type == StructureType.WEAPON_BATTERY ? ps : null;
    }

    /** The panel's place, just under the target card. */
    static WindowRect bounds(GameState s) {
        return new WindowRect(s.winWidth - 590f - 18f, 18f + MaterialsPanel.CARD_HEIGHT + GAP, 590f, HEIGHT);
    }

    static WindowRect slot(GameState s, int index) {
        WindowRect panel = bounds(s);
        return new WindowRect(panel.x() + SLOTS_X + index * (SLOT + GAP), panel.y() + SLOTS_Y, SLOT, SLOT);
    }

    static void draw(HudOverlay hud, GameState s) {
        PlayerStructure ps = shown(s);
        if (ps == null) return;
        WindowRect panel = bounds(s);
        hud.drawRect(panel.x(), panel.y(), panel.width(), panel.height(), BACKGROUND);
        hud.drawRect(panel.x(), panel.y(), panel.width(), 2f, HudOverlay.GOLD);
        hud.drawText(panel.x() + 14f, panel.y() + 12f, 1.3f, heading(ps), HudOverlay.GOLD);
        int slots = ps.guns.slotCount(ModSlotType.WEAPON);
        for (int i = 0; i < slots; i++) drawSlot(hud, slot(s, i), ps.guns.get(ModSlotType.WEAPON, i));
        float hintX = panel.x() + SLOTS_X + slots * (SLOT + GAP) + 8f;
        hud.drawText(hintX, panel.y() + SLOTS_Y + 4f, 1.15f, "DRAG WEAPON MODS HERE FROM CARGO", HudOverlay.MUTED);
        hud.drawText(hintX, panel.y() + SLOTS_Y + 22f, 1.15f, "CLICK A GUN TO TAKE IT OFF", HudOverlay.MUTED);
        boolean near = isNear(s, ps);
        hud.drawText(hintX, panel.y() + SLOTS_Y + 40f, 1.15f, near ? "SHIP ALONGSIDE: READY TO REFIT"
            : String.format("FLY WITHIN %.0f KM TO REFIT", StorageWindow.TRANSFER_RANGE), near ? HudOverlay.GREEN : HudOverlay.GOLD);
    }

    /** How many guns are fitted, their damage a second, and how well they aim. */
    static String heading(PlayerStructure ps) {
        return String.format("BATTERY GUNS %d/%d  //  %.0f DPS  //  %.0f%% ACCURACY",
            ps.guns.fittedCount(ModSlotType.WEAPON), ps.guns.slotCount(ModSlotType.WEAPON), ps.guns.weaponDps(),
            StructureCombatRules.get().battery().accuracy() * 100.0);
    }

    private static void drawSlot(HudOverlay hud, WindowRect at, ModSpec gun) {
        HudOverlay.Rgba accent = ModSlotType.WEAPON.accent();
        if (gun == null) {
            hud.drawRect(at.x(), at.y(), at.width(), at.height(), EMPTY);
            hud.drawRect(at.x(), at.y(), at.width(), 2f, accent);
            hud.drawText(at.x() + 8f, at.y() + 22f, 1.15f, "WPN", HudOverlay.MUTED);
            return;
        }
        hud.drawRect(at.x(), at.y(), at.width(), at.height(), new HudOverlay.Rgba(accent.r * 0.48f, accent.g * 0.48f, accent.b * 0.48f, 0.95f));
        hud.drawRect(at.x(), at.y(), at.width(), 3f, accent);
        hud.drawTextFitted(new HudOverlay.Pos(at.x() + 6f, at.y() + 18f), at.width() - 12f, 1.25f, gun.item().shortCode,
            HudOverlay.WHITE);
    }

    /** @return true if the click was on the panel */
    public static boolean click(GameState s, float x, float y) {
        PlayerStructure ps = shown(s);
        if (ps == null || !bounds(s).contains(x, y)) return false;
        int index = slotAt(s, ps, x, y);
        if (index >= 0 && ps.guns.get(ModSlotType.WEAPON, index) != null && isInRange(s, ps)) unfit(s, ps, index);
        return true;
    }

    private static void unfit(GameState s, PlayerStructure ps, int index) {
        ModSpec gun = ps.guns.get(ModSlotType.WEAPON, index);
        if (!s.ship.inventory.addOrStack(gun.item(), 1)) {
            s.setStatus("SHIP CARGO FULL");
            return;
        }
        ps.guns.unfit(ModSlotType.WEAPON, index);
        s.setStatus("TOOK " + gun.item().name + " OFF THE BATTERY");
    }

    /**
     * Fits a weapon mod dropped on the panel.
     *
     * @return true if the drop was on the panel, whether or not it was fitted
     */
    public static boolean drop(GameState s, ShipInventory from, ShipInventory.CargoItem item, float x, float y) {
        PlayerStructure ps = shown(s);
        if (ps == null || !bounds(s).contains(x, y)) return false;
        ModSpec mod = ItemCatalog.get().mods.get(item.id);
        int index = slotAt(s, ps, x, y);
        if (index < 0) index = ps.guns.findEmptySlot(ModSlotType.WEAPON);
        if (WeaponSpec.of(mod) == null) s.setStatus("ONLY WEAPON MODS CAN BE FITTED TO A BATTERY");
        else if (from != s.ship.inventory && from != ps.inventory) s.setStatus("FIT GUNS FROM THE SHIP'S CARGO OR THE BATTERY'S STORAGE");
        else if (index < 0) s.setStatus("NO EMPTY GUN SLOTS - TAKE ONE OFF FIRST");
        else if (isInRange(s, ps)) fit(s, ps, new Fitting(from, item, mod, index));
        return true;
    }

    /** A gun to fit, where it comes from, and the slot it goes in. */
    private record Fitting(ShipInventory from, ShipInventory.CargoItem item, ModSpec mod, int index) {}

    private static void fit(GameState s, PlayerStructure ps, Fitting fitting) {
        ModSpec previous = ps.guns.get(ModSlotType.WEAPON, fitting.index());
        if (previous != null && !fitting.from().addOrStack(previous.item(), 1)) {
            s.setStatus("NO ROOM TO SWAP THE GUN OUT");
            return;
        }
        ps.guns.fit(ModSlotType.WEAPON, fitting.index(), fitting.mod());
        fitting.from().removeUnits(fitting.item(), 1);
        s.setStatus("FITTED " + fitting.mod().item().name + " TO THE BATTERY");
    }

    private static int slotAt(GameState s, PlayerStructure ps, float x, float y) {
        for (int i = 0; i < ps.guns.slotCount(ModSlotType.WEAPON); i++) {
            if (slot(s, i).contains(x, y)) return i;
        }
        return -1;
    }

    private static boolean isNear(GameState s, PlayerStructure ps) {
        return s.ship.position.distance(ps.position) <= StorageWindow.TRANSFER_RANGE;
    }

    /** True if the ship is beside the battery; if not, the status bar says so. */
    private static boolean isInRange(GameState s, PlayerStructure ps) {
        if (isNear(s, ps)) return true;
        s.setStatus(String.format("FLY WITHIN %.0f KM OF THE BATTERY TO REFIT IT", StorageWindow.TRANSFER_RANGE));
        return false;
    }
}
