package spaceinc.ui.hud;

import spaceinc.combat.defence.StructureRepairs;
import spaceinc.drones.FleetCommand;
import spaceinc.game.GameState;
import spaceinc.economy.StationSupplies;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.RefinerySite;
import spaceinc.structures.StructureType;
import spaceinc.ui.inventory.InventoryUiController;
import spaceinc.ui.inventory.StorageWindow;
import spaceinc.combat.Hitpoints;
import spaceinc.combat.defence.StructureDamage;
import spaceinc.config.StructureCombatRules;

/**
 * The card of one of the player's finished structures: whether it is working, its hull
 * (and a shield array's shield), and buttons to open its storage, factory or refinery and to send
 * the selected builders to mend it. A base station also sells supply packs.
 */
public final class StructureCard {
    static final float BUTTON_Y = 112f;
    static final float BUTTON_H = 30f;
    static final float INVENTORY_X = 14f;
    static final float INVENTORY_W = 114f;
    static final float FACTORY_X = 136f;
    static final float FACTORY_W = 108f;
    static final float REPAIR_X = 252f;
    static final float REPAIR_W = 214f;
    private static final HudOverlay.Rgba RED = new HudOverlay.Rgba(1.00f, 0.38f, 0.32f, 1.0f);
    private static final HudOverlay.Rgba BUTTON_FILL = new HudOverlay.Rgba(0.09f, 0.20f, 0.28f, 0.95f);

    private StructureCard() {}

    static void draw(HudOverlay hud, GameState s, HudOverlay.Pos card, PlayerStructure ps) {
        if (ps.settlement != null) {
            SettlementCard.draw(hud, s, card, ps);
            return;
        }
        hud.drawText(card.x + 14f, card.y + 78f, 1.35f, status(ps), statusColor(ps));
        hud.drawText(card.x + 14f, card.y + 96f, 1.2f, condition(s, ps), HudOverlay.MUTED);
        float y = card.y + BUTTON_Y;
        button(hud, new HudOverlay.Pos(card.x + INVENTORY_X, y), INVENTORY_W, "INVENTORY", HudOverlay.CYAN);
        if (ps.type == StructureType.ORBITAL_FACTORY) {
            button(hud, new HudOverlay.Pos(card.x + FACTORY_X, y), FACTORY_W, "FACTORY", HudOverlay.CYAN);
        } else if (StationSupplies.sells(ps)) {
            button(hud, new HudOverlay.Pos(card.x + FACTORY_X, y), FACTORY_W, "REFINERY", HudOverlay.GOLD);
        }
        drawRepair(hud, s, new HudOverlay.Pos(card.x + REPAIR_X, y), ps);
        SupplyButtons.draw(hud, card, ps);
    }

    private static void drawRepair(HudOverlay hud, GameState s, HudOverlay.Pos at, PlayerStructure ps) {
        if (ps.hitpoints.hullDamage() <= 0.0) return;
        int builders = FleetCommand.builders(s).size();
        if (builders > 0) button(hud, at, REPAIR_W, "REPAIR WITH BUILDERS (" + builders + ")", HudOverlay.GREEN);
        else if (FleetCommand.hasBuilders(s)) hud.drawText(at.x, at.y + 10f, 1.2f, "SELECT BUILDERS IN FLEET COMMAND TO REPAIR", HudOverlay.MUTED);
        else hud.drawText(at.x, at.y + 10f, 1.2f, "DEPLOY BUILDER DRONES TO REPAIR", HudOverlay.MUTED);
    }

    static String status(PlayerStructure ps) {
        if (!ps.repairRemaining.isEmpty()) {
            return "STATUS: UNDER REPAIR - " + StructureRepairs.partsLeft(ps) + " PARTS TO BRING";
        }
        if (ps.offline) return "STATUS: OFFLINE - KNOCKED OUT BY RAIDERS";
        if (ps.body != null) return spaceinc.structures.Outposts.status(ps);
        return "STATUS: OPERATIONAL // STATIC ANCHOR";
    }

    private static HudOverlay.Rgba statusColor(PlayerStructure ps) {
        if (!ps.repairRemaining.isEmpty()) return HudOverlay.GOLD;
        return ps.offline ? RED : HudOverlay.GREEN;
    }

    /** Its hull, a shield array's shield and reach, and whether an array shields it. */
    static String condition(GameState s, PlayerStructure ps) {
        Hitpoints.Capacity max = ps.capacity();
        StringBuilder line = new StringBuilder(String.format("HULL %.0f / %.0f", ps.hitpoints.hull(max), max.hull()));
        if (max.shield() > 0.0) {
            line.append(String.format("   SHIELD %.0f / %.0f   COVERS %.0f KM", ps.hitpoints.shield(max), max.shield(),
                StructureCombatRules.get().array().radiusKm()));
        } else if (StructureDamage.coveringArray(s, ps) != null) {
            line.append("   SHIELDED BY AN ARRAY");
        }
        return line.toString();
    }

    static void button(HudOverlay hud, HudOverlay.Pos at, float width, String label, HudOverlay.Rgba accent) {
        hud.drawRect(at.x, at.y, width, BUTTON_H, BUTTON_FILL);
        hud.drawRect(at.x, at.y, width, 1.5f, accent);
        hud.drawText(at.x + 10f, at.y + 9f, 1.25f, label, HudOverlay.WHITE);
    }

    /** @return true if the click was on one of the card's buttons */
    public static boolean click(GameState s, HudOverlay.Pos card, PlayerStructure ps, HudOverlay.Pos at) {
        if (ps.settlement != null) return SettlementCard.click(s, card, ps, at);
        float y = card.y + BUTTON_Y;
        if (InventoryUiController.hitRect(at.x, at.y, card.x + INVENTORY_X, y, INVENTORY_W, BUTTON_H)) {
            StorageWindow.showStructure(s, ps);
            return true;
        }
        if (InventoryUiController.hitRect(at.x, at.y, card.x + FACTORY_X, y, FACTORY_W, BUTTON_H) && openWorks(s, ps)) {
            return true;
        }
        if (SupplyButtons.click(s, card, ps, at)) return true;
        if (!canRepair(s, ps) || !InventoryUiController.hitRect(at.x, at.y, card.x + REPAIR_X, y, REPAIR_W, BUTTON_H)) {
            return false;
        }
        StructureRepairs.assignBuilders(s, ps);
        return true;
    }

    /** The FACTORY or REFINERY button, on the structures that have one. */
    private static boolean openWorks(GameState s, PlayerStructure ps) {
        if (ps.type == StructureType.ORBITAL_FACTORY) s.openFactoryForStructure(ps);
        else if (StationSupplies.sells(ps)) RefinerySite.of(ps).open(s);
        else return false;
        return true;
    }

    private static boolean canRepair(GameState s, PlayerStructure ps) {
        return ps.hitpoints.hullDamage() > 0.0 && !FleetCommand.builders(s).isEmpty();
    }
}
