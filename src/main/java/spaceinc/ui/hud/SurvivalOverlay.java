package spaceinc.ui.hud;

import spaceinc.config.HostileRules;
import spaceinc.config.ItemCatalog;
import spaceinc.config.SurvivalRules;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.ship.DisabledShip;
import spaceinc.ship.JumpController;
import spaceinc.ship.NewcomerFees;
import spaceinc.ship.ShipTanks;
import spaceinc.ship.SurvivalController;
import spaceinc.ui.WindowRect;
import spaceinc.ui.menu.SaveList;
import spaceinc.world.GalaxyMap;

/**
 * Draws what must not be missed: the low oxygen and hydrogen warnings, the state of the jump drive on
 * the galaxy map, and the rescue and game over screens.
 */
final class SurvivalOverlay {
    private static final HudOverlay.Rgba PANEL = new HudOverlay.Rgba(0.04f, 0.04f, 0.07f, 0.98f);
    private static final HudOverlay.Rgba RED = new HudOverlay.Rgba(1.00f, 0.30f, 0.26f, 1.0f);
    private static final HudOverlay.Rgba BUTTON = new HudOverlay.Rgba(0.10f, 0.22f, 0.32f, 0.98f);
    private static final float BANNER_WIDTH = 720f;
    private static final float BANNER_TOP = 176f;
    /** From the top of one banner to the top of the next under it. */
    private static final float BANNER_STEP = 88f;
    private static final HudOverlay.Rgba HYDROGEN_PANEL = new HudOverlay.Rgba(0.62f, 0.36f, 0.02f, 0.94f);

    /** A line of white text centred on the screen. */
    private record Line(float scale, String text) {}

    private SurvivalOverlay() {}

    /** Drawn after everything else. */
    static void draw(HudOverlay hud, GameState s) {
        if (s.peril == Peril.DEAD) {
            drawGameOver(hud, s);
        } else if (s.peril == Peril.DISABLED) {
            drawDisabled(hud, s);
        } else if (s.peril == Peril.STRANDED) {
            drawStranded(hud, s);
        } else if (!s.pauseMenuOpen) {
            if (s.galaxyMapOpen) drawDriveState(hud, s);
            float top = drawOxygenWarning(hud, s, BANNER_TOP);
            top = drawHydrogenWarning(hud, s, top);
            if (s.ship.isWarping()) drawWarpWarning(hud, s, top);
        }
    }

    /** A purple border and banner while the warp drive is on, under any supply warnings. */
    private static void drawWarpWarning(HudOverlay hud, GameState s, float top) {
        float pulse = 0.75f + 0.25f * (float) Math.sin(s.currentElapsed * 4.0);
        drawScreenBorder(hud, s, new HudOverlay.Rgba(0.62f, 0.22f, 1.0f, pulse));
        float x = (s.winWidth - BANNER_WIDTH) * 0.5f;
        hud.drawRect(x, top, BANNER_WIDTH, 76, new HudOverlay.Rgba(0.40f * pulse, 0.10f * pulse, 0.70f * pulse, 0.94f));
        drawCentred(hud, s, top + 10, new Line(4.0f, "WARP DRIVE ENABLED"));
        double level = s.ship.tanks.level(ShipTanks.Tank.XENON);
        int spare = ShipTanks.spareUnits(ShipTanks.Tank.XENON, s.ship.inventory);
        drawCentred(hud, s, top + 50, new Line(1.8f,
            String.format("XENON %d%% IN TANK + %d SPARE UNITS", Math.round(level * 100.0), spare)));
    }

    /** A red border and banner at this height when the oxygen runs low. @return where the next banner goes */
    private static float drawOxygenWarning(HudOverlay hud, GameState s, float top) {
        SurvivalRules rules = ItemCatalog.get().survival;
        int spare = ShipTanks.spareUnits(ShipTanks.Tank.OXYGEN, s.ship.inventory);
        if (spare >= rules.lowOxygenUnits()) return top;

        // Pulses between half and full strength about once a second.
        float pulse = 0.75f + 0.25f * (float) Math.sin(s.currentElapsed * 6.0);
        drawScreenBorder(hud, s, new HudOverlay.Rgba(1.0f, 0.12f, 0.08f, pulse));
        float x = (s.winWidth - BANNER_WIDTH) * 0.5f;
        hud.drawRect(x, top, BANNER_WIDTH, 76, new HudOverlay.Rgba(0.75f * pulse, 0.04f, 0.03f, 0.94f));
        drawCentred(hud, s, top + 10, new Line(4.0f, "WARNING: LOW OXYGEN"));
        drawCentred(hud, s, top + 50, new Line(1.8f, oxygenDetail(s, spare)));
        return top + BANNER_STEP;
    }

    /** An amber banner at this height when the hydrogen runs low. @return where the next banner goes */
    private static float drawHydrogenWarning(HudOverlay hud, GameState s, float top) {
        SurvivalRules rules = ItemCatalog.get().survival;
        int spare = ShipTanks.spareUnits(ShipTanks.Tank.HYDROGEN, s.ship.inventory);
        if (spare >= rules.warnings().lowHydrogenUnits()) return top;

        float x = (s.winWidth - BANNER_WIDTH) * 0.5f;
        hud.drawRect(x, top, BANNER_WIDTH, 76, HYDROGEN_PANEL);
        drawCentred(hud, s, top + 10, new Line(4.0f, "WARNING: LOW HYDROGEN"));
        drawCentred(hud, s, top + 50, new Line(1.8f, hydrogenDetail(s, spare)));
        return top + BANNER_STEP;
    }

    /** The spare units and the flying time left at the normal burn, without the afterburner. */
    static String hydrogenDetail(GameState s, int spare) {
        double level = s.ship.tanks.level(ShipTanks.Tank.HYDROGEN);
        int left = (int) Math.ceil((level + spare) * ItemCatalog.get().survival.burn().hydrogenSeconds());
        String units = (spare == 0) ? "NO SPARE UNITS" : spare + " SPARE UNIT" + (spare == 1 ? "" : "S");
        return String.format("%s IN CARGO - ABOUT %d:%02d OF FLYING LEFT", units, left / 60, left % 60);
    }

    private static String oxygenDetail(GameState s, int spare) {
        double level = s.ship.tanks.level(ShipTanks.Tank.OXYGEN);
        double tankSeconds = ItemCatalog.get().survival.burn().oxygenSeconds();
        int left = (int) Math.ceil((level + spare) * tankSeconds / SurvivalController.oxygenUse(s));
        String units = (spare == 0) ? "NO SPARE UNITS" : spare + " SPARE UNIT" + (spare == 1 ? "" : "S");
        return String.format("%s IN CARGO - AIR RUNS OUT IN %d:%02d", units, left / 60, left % 60);
    }

    private static void drawScreenBorder(HudOverlay hud, GameState s, HudOverlay.Rgba color) {
        float w = s.winWidth, h = s.winHeight, thick = 8f;
        hud.drawRect(0, 0, w, thick, color);
        hud.drawRect(0, h - thick, w, thick, color);
        hud.drawRect(0, thick, thick, h - thick * 2, color);
        hud.drawRect(w - thick, thick, thick, h - thick * 2, color);
    }

    /** A strip along the bottom of the galaxy map saying whether the drive can jump. */
    private static void drawDriveState(HudOverlay hud, GameState s) {
        float mw = GalaxyMap.panelWidth(s.winWidth), mh = GalaxyMap.panelHeight(s.winHeight);
        float x = (s.winWidth - mw) * 0.5f, y = (s.winHeight + mh) * 0.5f - 40;
        hud.drawRect(x, y, mw, 40, PANEL);
        boolean ready = s.ship.tanks.isFull(ShipTanks.Tank.XENON)
            || ShipTanks.spareUnits(ShipTanks.Tank.XENON, s.ship.inventory) > 0;
        String text = ready ? "XENON DRIVE READY - SPARE UNITS: "
            + ShipTanks.spareUnits(ShipTanks.Tank.XENON, s.ship.inventory)
            : "XENON DRIVE EMPTY - LOAD XENON INTO CARGO, OR FLY TO A JUMP GATE";
        if (s.unconfirmedJumpId != null) text = JumpController.confirmPrompt(s, s.galaxyMap.findById(s.unconfirmedJumpId));
        hud.drawText(x + 20, y + 13, 1.5f, text, ready && s.unconfirmedJumpId == null ? HudOverlay.GREEN : RED);
    }

    private static void drawStranded(HudOverlay hud, GameState s) {
        WindowRect panel = SurvivalLayout.strandedPanel(s);
        drawPanel(hud, s, panel);
        drawCentred(hud, s, panel.y() + 20, new Line(3.2f, "OUT OF HYDROGEN"));
        double share = ItemCatalog.get().survival.rescue().creditsShare();
        String fee = String.format("A RESCUE COSTS %d%% OF YOUR CREDITS: %d CR",
            Math.round(share * 100.0), SurvivalController.rescueFee(s));
        drawCentred(hud, s, panel.y() + 68, new Line(1.5f, fee));
        drawCentred(hud, s, panel.y() + 94, new Line(1.5f, "THE CREW ALSO TAKES ALL ORE, ELEMENTS AND PARTS"));
        drawCentred(hud, s, panel.y() + 116, new Line(1.5f, "IN YOUR HOLD, EXCEPT OXYGEN AND HYDROGEN"));
        drawCentred(hud, s, panel.y() + 148, new Line(1.5f, "YOU ARE TOWED TO A STATION WITH A FULL TANK"));
        drawButton(hud, SurvivalLayout.rescueButton(s), "ACCEPT RESCUE");
    }

    private static void drawDisabled(HudOverlay hud, GameState s) {
        WindowRect panel = SurvivalLayout.strandedPanel(s);
        drawPanel(hud, s, panel);
        drawCentred(hud, s, panel.y() + 20, new Line(3.2f, "SHIP DISABLED"));
        HostileRules.Disabled rules = HostileRules.get().disabled();
        String cap = NewcomerFees.applies(s)
            ? ", AT MOST " + ItemCatalog.get().survival.newcomer().towMaxCredits() : "";
        String fee = String.format("A TOW COSTS %d%% OF YOUR CREDITS%s: %d CR",
            Math.round(rules.creditsShare() * 100.0), cap, DisabledShip.towFee(s));
        drawCentred(hud, s, panel.y() + 68, new Line(1.5f, fee));
        drawCentred(hud, s, panel.y() + 94, new Line(1.5f, "ORE, ELEMENTS AND PARTS STAY IN A WRECK HERE"));
        drawCentred(hud, s, panel.y() + 116, new Line(1.5f,
            String.format("FOR %.0f MINUTES. FLY BACK TO IT TO RECOVER THEM", rules.wreckMinutes())));
        drawCentred(hud, s, panel.y() + 148, new Line(1.5f,
            String.format("THE HULL IS PATCHED TO %d%%. REPAIR THE REST AT A STATION", Math.round(rules.hullAfterTow() * 100.0))));
        drawButton(hud, SurvivalLayout.rescueButton(s), "ACCEPT TOW");
    }

    private static void drawGameOver(HudOverlay hud, GameState s) {
        WindowRect panel = SurvivalLayout.deadPanel(s);
        drawPanel(hud, s, panel);
        drawCentred(hud, s, panel.y() + 18, new Line(4.0f, "GAME OVER"));
        drawCentred(hud, s, panel.y() + 60, new Line(1.6f, "THE SHIP RAN OUT OF OXYGEN"));
        drawCentred(hud, s, panel.y() + 90,
            new Line(1.4f, s.availableSaves.isEmpty() ? "NO SAVED GAMES" : "LOAD A SAVED GAME:"));
        SaveList list = SurvivalLayout.saveList(s);
        for (int i = 0; i < list.visibleRows(s); i++) {
            drawButton(hud, list.area(i), list.nameInRow(s, i));
        }
        drawCentred(hud, s, panel.y() + 350, new Line(1.2f, list.moreText(s)));
        drawButton(hud, SurvivalLayout.newGameButton(s), "NEW GAME");
        drawButton(hud, SurvivalLayout.mainMenuButton(s), "MAIN MENU");
        // A failed load leaves this screen up, so say why here.
        if (s.statusMsg.startsWith("LOAD FAILED")) {
            drawCentred(hud, s, panel.y() + panel.height() + 12, new Line(1.4f, s.statusMsg));
        }
    }

    private static void drawPanel(HudOverlay hud, GameState s, WindowRect panel) {
        hud.drawRect(0, 0, s.winWidth, s.winHeight, new HudOverlay.Rgba(0.06f, 0.0f, 0.0f, 0.80f));
        hud.drawRect(panel.x(), panel.y(), panel.width(), panel.height(), PANEL);
        hud.drawRect(panel.x(), panel.y(), panel.width(), 3, RED);
    }

    private static void drawButton(HudOverlay hud, WindowRect at, String label) {
        hud.drawRect(at.x(), at.y(), at.width(), at.height(), BUTTON);
        hud.drawRect(at.x(), at.y(), at.width(), 1.5f, HudOverlay.CYAN);
        hud.drawText(at.x() + 14, at.y() + 10, 1.5f, label, HudOverlay.WHITE);
    }

    private static void drawCentred(HudOverlay hud, GameState s, float y, Line line) {
        float width = (line.text().length() * 6f - 1f) * line.scale();
        hud.drawText((s.winWidth - width) * 0.5f, y, line.scale(), line.text(), HudOverlay.WHITE);
    }
}
