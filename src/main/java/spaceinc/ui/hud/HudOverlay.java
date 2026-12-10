package spaceinc.ui.hud;

import spaceinc.config.ItemCatalog;
import spaceinc.drones.DroneController;
import spaceinc.drones.DroneType;
import spaceinc.drones.FleetCommand;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.items.OrePurity;
import spaceinc.items.ShipInventory;
import spaceinc.render.Shader;
import spaceinc.ship.JumpController;
import spaceinc.ship.StationRepair;
import spaceinc.structures.PlayerStructure;
import spaceinc.ui.WindowRect;
import spaceinc.ui.inventory.InventorySortButton;
import spaceinc.ui.inventory.LogisticsPickupButton;
import spaceinc.ui.inventory.StorageWindow;
import spaceinc.ui.menu.MenuScreens;
import spaceinc.ui.menu.PauseMenu;
import spaceinc.world.GalaxyMap;
import spaceinc.economy.MarketCatalog;
import spaceinc.ui.BuildOverlay;
import spaceinc.ui.automation.FactoryOverlay;
import spaceinc.ui.automation.RefineryOverlay;
import spaceinc.ui.fleet.FleetOverlay;
import spaceinc.ui.inventory.FittingOverlay;
import spaceinc.economy.StationSupplies;
import spaceinc.ui.inventory.MarketDelivery;
import spaceinc.ui.inventory.MarketSellOverlay;
import spaceinc.ui.inventory.SellRows;
import spaceinc.ui.menu.LegalOverlay;
import spaceinc.ui.menu.TitleOverlay;
import spaceinc.ui.objectlist.ObjectListOverlay;
import spaceinc.ui.discovery.BodyCard;
import spaceinc.ui.discovery.SiteCard;
import spaceinc.ui.company.CompanyCard;
import spaceinc.ui.company.ContractPanel;
import spaceinc.ui.company.ContractsButton;
import spaceinc.ui.company.ContractsWindow;
import spaceinc.ui.company.RankBanner;
import spaceinc.ui.story.CommsCard;
import spaceinc.ui.story.ObjectivePanel;
import spaceinc.ui.console.ConsoleOverlay;
import spaceinc.ui.story.CommsLogWindow;
import spaceinc.ui.story.FactionsWindow;

import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

/**
 * Modular 2D tactical HUD with built-in 5x7 bitmap font.
 */
public class HudOverlay {
    /** Vertices sent to the graphics card at once. */
    private static final int MAX_VERTS = 262144;
    private final Shader shader;
    private final int vao;
    private final int vbo;
    private final FloatBuffer buffer;
    private int vertCount = 0;
    /** The only part of the screen being drawn to, or null for all of it. */
    private WindowRect clip = null;
    /** The window's size during the frame being drawn. */
    private WindowRect screen = new WindowRect(0f, 0f, 1f, 1f);
    private Runnable drawMapStars = () -> { };

    private static final Map<Character, int[]> FONT = new HashMap<>();
    static {
        FONT.put('A', new int[]{0x0E,0x11,0x11,0x1F,0x11,0x11,0x11});
        FONT.put('B', new int[]{0x1E,0x11,0x11,0x1E,0x11,0x11,0x1E});
        FONT.put('C', new int[]{0x0E,0x11,0x10,0x10,0x10,0x11,0x0E});
        FONT.put('D', new int[]{0x1E,0x11,0x11,0x11,0x11,0x11,0x1E});
        FONT.put('E', new int[]{0x1F,0x10,0x10,0x1E,0x10,0x10,0x1F});
        FONT.put('F', new int[]{0x1F,0x10,0x10,0x1E,0x10,0x10,0x10});
        FONT.put('G', new int[]{0x0E,0x11,0x10,0x17,0x11,0x11,0x0F});
        FONT.put('H', new int[]{0x11,0x11,0x11,0x1F,0x11,0x11,0x11});
        FONT.put('I', new int[]{0x0E,0x04,0x04,0x04,0x04,0x04,0x0E});
        FONT.put('J', new int[]{0x07,0x02,0x02,0x02,0x02,0x12,0x0C});
        FONT.put('K', new int[]{0x11,0x12,0x14,0x18,0x14,0x12,0x11});
        FONT.put('L', new int[]{0x10,0x10,0x10,0x10,0x10,0x10,0x1F});
        FONT.put('M', new int[]{0x11,0x1B,0x15,0x15,0x11,0x11,0x11});
        FONT.put('N', new int[]{0x11,0x19,0x15,0x13,0x11,0x11,0x11});
        FONT.put('O', new int[]{0x0E,0x11,0x11,0x11,0x11,0x11,0x0E});
        FONT.put('P', new int[]{0x1E,0x11,0x11,0x1E,0x10,0x10,0x10});
        FONT.put('Q', new int[]{0x0E,0x11,0x11,0x11,0x15,0x12,0x0D});
        FONT.put('R', new int[]{0x1E,0x11,0x11,0x1E,0x14,0x12,0x11});
        FONT.put('S', new int[]{0x0F,0x10,0x10,0x0E,0x01,0x01,0x1E});
        FONT.put('T', new int[]{0x1F,0x04,0x04,0x04,0x04,0x04,0x04});
        FONT.put('U', new int[]{0x11,0x11,0x11,0x11,0x11,0x11,0x0E});
        FONT.put('V', new int[]{0x11,0x11,0x11,0x11,0x11,0x0A,0x04});
        FONT.put('W', new int[]{0x11,0x11,0x11,0x15,0x15,0x1B,0x11});
        FONT.put('X', new int[]{0x11,0x11,0x0A,0x04,0x0A,0x11,0x11});
        FONT.put('Y', new int[]{0x11,0x11,0x0A,0x04,0x04,0x04,0x04});
        FONT.put('Z', new int[]{0x1F,0x01,0x02,0x04,0x08,0x10,0x1F});
        FONT.put('0', new int[]{0x0E,0x11,0x13,0x15,0x19,0x11,0x0E});
        FONT.put('1', new int[]{0x04,0x0C,0x04,0x04,0x04,0x04,0x0E});
        FONT.put('2', new int[]{0x0E,0x11,0x01,0x06,0x08,0x10,0x1F});
        FONT.put('3', new int[]{0x1F,0x02,0x04,0x06,0x01,0x11,0x0E});
        FONT.put('4', new int[]{0x02,0x06,0x0A,0x12,0x1F,0x02,0x02});
        FONT.put('5', new int[]{0x1F,0x10,0x1E,0x01,0x01,0x11,0x0E});
        FONT.put('6', new int[]{0x06,0x08,0x10,0x1E,0x11,0x11,0x0E});
        FONT.put('7', new int[]{0x1F,0x01,0x02,0x04,0x08,0x08,0x08});
        FONT.put('8', new int[]{0x0E,0x11,0x11,0x0E,0x11,0x11,0x0E});
        FONT.put('9', new int[]{0x0E,0x11,0x11,0x0F,0x01,0x02,0x0C});
        FONT.put(':', new int[]{0x00,0x04,0x04,0x00,0x04,0x04,0x00});
        FONT.put('.', new int[]{0x00,0x00,0x00,0x00,0x00,0x0C,0x0C});
        FONT.put('-', new int[]{0x00,0x00,0x00,0x1F,0x00,0x00,0x00});
        FONT.put('/', new int[]{0x01,0x02,0x02,0x04,0x08,0x08,0x10});
        FONT.put('[', new int[]{0x0E,0x08,0x08,0x08,0x08,0x08,0x0E});
        FONT.put(']', new int[]{0x0E,0x02,0x02,0x02,0x02,0x02,0x0E});
        FONT.put('(', new int[]{0x02,0x04,0x08,0x08,0x08,0x04,0x02});
        FONT.put(')', new int[]{0x08,0x04,0x02,0x02,0x02,0x04,0x08});
        FONT.put('&', new int[]{0x0C,0x12,0x14,0x08,0x15,0x12,0x0D});
        FONT.put(',', new int[]{0x00,0x00,0x00,0x00,0x04,0x04,0x08});
        FONT.put('%', new int[]{0x19,0x1A,0x02,0x04,0x08,0x0B,0x13});
        FONT.put('#', new int[]{0x0A,0x0A,0x1F,0x0A,0x1F,0x0A,0x0A});
        FONT.put('+', new int[]{0x00,0x04,0x04,0x1F,0x04,0x04,0x00});
        FONT.put('>', new int[]{0x10,0x08,0x04,0x02,0x04,0x08,0x10});
        FONT.put('?', new int[]{0x0E,0x11,0x01,0x02,0x04,0x00,0x04});
        FONT.put('@', new int[]{0x0E,0x11,0x17,0x15,0x17,0x10,0x0E});
        FONT.put('_', new int[]{0x00,0x00,0x00,0x00,0x00,0x00,0x1F});
        FONT.put(' ', new int[]{0x00,0x00,0x00,0x00,0x00,0x00,0x00});
        FONT.put('\'', new int[]{0x04,0x04,0x08,0x00,0x00,0x00,0x00});
        FONT.put('"', new int[]{0x0A,0x0A,0x0A,0x00,0x00,0x00,0x00});
        FONT.put(';', new int[]{0x00,0x04,0x04,0x00,0x04,0x04,0x08});
        FONT.put('!', new int[]{0x04,0x04,0x04,0x04,0x04,0x00,0x04});
        FONT.put('*', new int[]{0x00,0x0A,0x04,0x1F,0x04,0x0A,0x00});
        FONT.put('=', new int[]{0x00,0x00,0x1F,0x00,0x1F,0x00,0x00});
        FONT.put('<', new int[]{0x01,0x02,0x04,0x08,0x04,0x02,0x01});
        FONT.put('$', new int[]{0x04,0x0F,0x14,0x0E,0x05,0x1E,0x04});
        FONT.put('Ö', new int[]{0x0A,0x00,0x0E,0x11,0x11,0x11,0x0E});
    }

    /** True if the font can draw this character, in either case. */
    public static boolean canDraw(char c) {
        return FONT.containsKey(Character.toUpperCase(c));
    }

    public static class Rgba {
        public final float r, g, b, a;
        public Rgba(float r, float g, float b, float a) { this.r = r; this.g = g; this.b = b; this.a = a; }
    }

    public static class Pos {
        public final float x, y;
        public Pos(float x, float y) { this.x = x; this.y = y; }
    }

    private static class WindowSpec {
        final Pos pos, size;
        final String title;
        final Rgba accent;
        final String transferLabel;
        WindowSpec(Pos pos, Pos size, String title, Rgba accent, String transferLabel) {
            this.pos = pos; this.size = size; this.title = title; this.accent = accent; this.transferLabel = transferLabel;
        }
    }

    public static final Rgba CYAN = new Rgba(0.38f, 0.90f, 1.00f, 1.0f);
    public static final Rgba GOLD = new Rgba(1.00f, 0.84f, 0.42f, 1.0f);
    public static final Rgba GREEN = new Rgba(0.45f, 0.94f, 0.68f, 1.0f);
    public static final Rgba WHITE = new Rgba(0.95f, 0.98f, 1.00f, 1.0f);
    public static final Rgba MUTED = new Rgba(0.65f, 0.72f, 0.82f, 0.9f);
    private static final Rgba BG_DARK = new Rgba(0.03f, 0.05f, 0.09f, 0.88f);

    public HudOverlay() {
        shader = new Shader("shaders/hud.vert", "shaders/hud.frag");
        buffer = MemoryUtil.memAllocFloat(MAX_VERTS * 6);

        vao = glGenVertexArrays();
        vbo = glGenBuffers();
        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, (long) MAX_VERTS * 6 * Float.BYTES, GL_DYNAMIC_DRAW);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 6 * Float.BYTES, 0);
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(1, 4, GL_FLOAT, false, 6 * Float.BYTES, 2L * Float.BYTES);
        glBindVertexArray(0);
    }

    public void render(GameState s, int fps) {
        render(s, fps, () -> { });
    }

    /**
     * Draws the screen. The galaxy map's stars are drawn by the renderer, so they are
     * drawn between the map panel and the windows that go over it.
     */
    public void render(GameState s, int fps, Runnable drawMapStars) {
        this.drawMapStars = drawMapStars;
        vertCount = 0;
        buffer.clear();
        screen = new WindowRect(0f, 0f, s.winWidth, s.winHeight);

        // The license screen covers the whole game, so nothing else needs drawing under it.
        if (s.legal.isOpen()) LegalOverlay.draw(this, s);
        else if (s.atTitle) TitleOverlay.draw(this, s);
        else drawGame(s, fps);

        flush();
    }

    /** Draws what has been collected so far and empties the buffer for more. */
    private void flush() {
        flushToScreen((int) screen.width(), (int) screen.height());
        vertCount = 0;
        buffer.clear();
    }

    private void drawGame(GameState s, int fps) {
        drawTopLeftPanel(s);
        HullGauges.draw(this, s);
        CombatTargetPanel.draw(this, s);
        TankGauges.draw(this, s);
        drawTargetCard(s);
        drawItemCard(s);
        AttackAlertBanner.draw(this, s);
        ThreatBanner.draw(this, s);
        InfoPanelButtons.draw(this, s);
        ObjectListOverlay.draw(this, s);
        MaterialsPanel.draw(this, s);
        CommsCard.draw(this, s);
        ObjectivePanel.draw(this, s);
        ContractPanel.draw(this, s);
        RankBanner.draw(this, s);
        spaceinc.ui.discovery.ScanBar.draw(this, s);
        drawGalaxyMap(s);
        if (s.galaxyMapOpen && !s.pauseMenuOpen) {
            flush();
            drawMapStars.run();
        }
        // The refinery and factory windows are the lowest of the windows.
        RefineryOverlay.draw(this, s);
        FactoryOverlay.draw(this, s);
        BuildOverlay.draw(this, s);
        drawInventoryOverlays(s);
        FittingOverlay.draw(this, s);
        FleetOverlay.draw(this, s);
        CommsLogWindow.draw(this, s);
        FactionsWindow.draw(this, s);
        spaceinc.ui.discovery.ArchiveWindow.draw(this, s);
        ContractsWindow.draw(this, s);
        spaceinc.ui.company.GateWindow.draw(this, s);
        spaceinc.ui.story.DirectiveWindow.draw(this, s);
        spaceinc.ui.story.EndingCard.draw(this, s);
        CompanyCard.draw(this, s);
        spaceinc.ui.story.PrologueCard.draw(this, s);
        drawMarketModal(s);
        drawSplitDialog(s);
        drawDraggedItems(s);
        drawPauseMenu(s);
        drawBottomHud(s, fps);
        SurvivalOverlay.draw(this, s);
        ConsoleOverlay.draw(this, s);
    }

    private void flushToScreen(int width, int height) {
        if (vertCount == 0) return;
        buffer.flip();

        glDisable(GL_DEPTH_TEST);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        shader.use();
        int loc = glGetUniformLocation(glGetInteger(GL_CURRENT_PROGRAM), "uScreenSize");
        if (loc != -1) glUniform2f(loc, (float) width, (float) height);

        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferSubData(GL_ARRAY_BUFFER, 0, buffer);
        glBindVertexArray(vao);
        glDrawArrays(GL_TRIANGLES, 0, vertCount);
        glBindVertexArray(0);

        glDisable(GL_BLEND);
        glEnable(GL_DEPTH_TEST);
    }

    private void drawTopLeftPanel(GameState s) {
        drawRect(18, 18, 560, 90, new Rgba(0.03f, 0.05f, 0.09f, 0.76f));
        String zone = s.starSystem.isCoreFederation ? "FEDERATION CORE (LOW PURITY)" : "FRONTIER (HIGH PURITY)";
        Rgba zoneCol = s.starSystem.isCoreFederation ? CYAN : new Rgba(1.0f, 0.58f, 0.28f, 1.0f);
        drawText(30, 28, 1.8f, "SYSTEM: " + s.starSystem.systemName + " // " + zone, zoneCol);

        drawText(30, 50, 1.5f, "STAR: " + s.starSystem.starType.displayName, GOLD);
        drawText(30, 70, 1.45f, String.format("CREDITS: %d CR", s.credits), GREEN);
        ThreatLine.draw(this, s);

        if (s.statusMsg != null && !s.statusMsg.isEmpty()) {
            drawRect(18, 114, 560, 28, new Rgba(0.16f, 0.09f, 0.04f, 0.92f));
            drawText(30, 122, 1.35f, s.statusMsg, GOLD);
        }
    }

    private void drawTargetCard(GameState s) {
        TargetInfo sel = s.selectedTarget;
        if (sel == null) return;

        float cardW = 590f;
        float cardH = computeTargetCardHeight(sel, FleetCommand.hasMiners(s));
        float cx = s.winWidth - cardW - 18f;
        float cy = 18f;

        drawCardFrame(new Pos(cx, cy), cardH, "TARGET: " + sel.name, sel.category);
        drawTargetCardBody(new Pos(cx, cy), sel, s);
    }

    private void drawCardFrame(Pos at, float height, String title, String category) {
        drawRect(at.x, at.y, 590f, height, BG_DARK);
        drawRect(at.x, at.y, 590f, 2, CYAN);
        drawText(at.x + 14, at.y + 12, 1.8f, title, CYAN);
        drawText(at.x + 14, at.y + 36, 1.5f, "CLASS:  " + category, new Rgba(0.72f, 0.82f, 0.92f, 0.95f));
    }

    /** Cargo or a listing, in its own card under the world target, which stays selected. */
    private void drawItemCard(GameState s) {
        if (!ItemInfoCard.isShown(s)) return;
        TargetInfo sel = s.selectedTarget;
        float top = sel == null ? 18f : 18f + computeTargetCardHeight(sel, FleetCommand.hasMiners(s)) + 8f;
        Pos at = new Pos(s.winWidth - 590f - 18f, top);
        drawCardFrame(at, ItemInfoCard.height(s.itemCard), "ITEM: " + s.itemCard.name, s.itemCard.category);
        ItemInfoCard.drawBody(this, at, s.itemCard);
    }

    private static float computeTargetCardHeight(TargetInfo sel, boolean hasMiners) {
        if (sel.jumpTargetSystemId != null) return 116f;
        if (sel.marketStation != null) return StationRepair.CARD_HEIGHT;
        if (sel.isPlayerShip) return TowButton.CARD_HEIGHT;
        if (sel.site != null) return SiteCard.height(sel, hasMiners);
        if (hasOneButtonRow(sel)) return 148f;
        if (sel.playerStructure != null && StationSupplies.sells(sel.playerStructure)) return SupplyButtons.CARD_HEIGHT;
        if (sel.playerStructure != null) return MaterialsPanel.CARD_HEIGHT;
        return bodyCardHeight(sel, hasMiners);
    }

    /**
     * An allied ship's card; else a planet, moon or asteroid: its ores, the mining button, and for a
     * planet or moon its survey.
     */
    private static float bodyCardHeight(TargetInfo sel, boolean hasMiners) {
        if (sel.ally != null) return AllyCard.HEIGHT;
        if (ChoirCard.shows(sel)) return ChoirCard.HEIGHT;
        if (RelayCard.shows(sel)) return RelayCard.HEIGHT;
        if (EldestCard.shows(sel)) return EldestCard.HEIGHT;
        float mining = 128f + sel.deposits.size() * 20f + (hasMiners ? 32f : 0f);
        return sel.body ? mining + BodyCard.HEIGHT : mining;
    }

    /** A station, a drone or the ship: a line of detail and a row of buttons. */
    private static boolean hasOneButtonRow(TargetInfo sel) {
        return sel.marketStation != null || sel.drone != null || sel.isPlayerShip;
    }

    private void drawTargetCardBody(Pos origin, TargetInfo sel, GameState s) {
        int miningDrones = FleetCommand.miners(s).size();
        float dist = sel.getPosition().distance(s.ship.position);
        if (sel.jumpTargetSystemId != null) {
            drawGateTargetAction(origin, s);
        } else if (sel.marketStation != null) {
            drawStationTargetActions(origin.x, origin.y, dist, miningDrones, sel.marketStation.isFactory);
            StationRepair.draw(this, s);
            ContractsButton.draw(this, s);
        } else if (sel.drone != null) {
            DroneCard.draw(this, s, origin);
        } else if (sel.playerStructure != null) {
            drawStructureTargetActions(origin.x, origin.y, sel.playerStructure, s);
        } else if (sel.isPlayerShip) {
            drawPlayerShipTargetActions(origin.x, origin.y, miningDrones, s);
        } else {
            drawSceneryCard(origin, sel, s);
        }
    }

    /** A site, or a planet, moon or asteroid: its ores, then what a scan or survey says of it. */
    private void drawSceneryCard(Pos origin, TargetInfo sel, GameState s) {
        if (sel.ally != null) {
            AllyCard.draw(this, s, origin);
            return;
        }
        if (ChoirCard.shows(sel)) {
            ChoirCard.draw(this, s, origin);
            return;
        }
        if (RelayCard.shows(sel)) {
            RelayCard.draw(this, s, origin);
            return;
        }
        if (EldestCard.shows(sel)) {
            EldestCard.draw(this, s, origin);
            return;
        }
        boolean hasMiners = FleetCommand.hasMiners(s);
        if (sel.site != null) {
            if (!sel.deposits.isEmpty()) drawMiningSection(origin, sel, s);
            SiteCard.draw(this, s, sel, hasMiners);
            return;
        }
        drawMiningSection(origin, sel, s);
        if (sel.body) BodyCard.draw(this, s, sel, origin.y + bodyCardHeight(sel, hasMiners) - BodyCard.HEIGHT);
    }

    /** The ores of a body, and why there is no button if the selection leaves out every miner. */
    private void drawMiningSection(Pos origin, TargetInfo sel, GameState s) {
        int miners = FleetCommand.miners(s).size();
        drawOreDepositsList(origin.x, origin.y, sel, miners);
        if (miners == 0 && FleetCommand.hasMiners(s)) {
            drawText(origin.x + 14, origin.y + 128 + sel.deposits.size() * 20, 1.25f,
                "NO MINING DRONES SELECTED IN FLEET COMMAND", MUTED);
        }
    }

    private void drawGateTargetAction(Pos origin, GameState s) {
        boolean atGate = JumpController.isAtSelectedGate(s);
        String action = atGate ? "AT THE GATE: READY TO JUMP" : "FLY TO THE GATE (GO TO) TO JUMP";
        drawText(origin.x + 14, origin.y + 82, 1.5f, action, atGate ? GREEN : GOLD);
    }

    private void drawPlayerShipTargetActions(float cx, float cy, int miningDrones, GameState s) {
        int allDrones = DroneController.countDeployedInSystem(s);
        drawText(cx + 14, cy + 78, 1.35f,
            String.format("CARGO: %.0f / %.0f KG   DEPLOYED DRONES: %d",
                s.ship.inventory.getUsedMassKg(), s.ship.inventory.maxMassKg, allDrones), WHITE);
        float btnY = cy + 104;
        drawRect(cx + 14, btnY, 124, 30, new Rgba(0.09f, 0.20f, 0.28f, 0.95f));
        drawRect(cx + 14, btnY, 124, 1.5f, CYAN);
        drawText(cx + 26, btnY + 9, 1.40f, "INVENTORY", WHITE);
        if (miningDrones > 0) {
            drawRect(cx + 150, btnY, 154, 30, new Rgba(0.24f, 0.16f, 0.06f, 0.95f));
            drawRect(cx + 150, btnY, 154, 1.5f, GOLD);
            drawText(cx + 160, btnY + 9, 1.25f, "DRONE DROPOFF (" + miningDrones + ")", GOLD);
        }
        if (allDrones > 0) {
            drawRect(cx + 316, btnY, 124, 30, new Rgba(0.28f, 0.14f, 0.10f, 0.95f));
            drawRect(cx + 316, btnY, 124, 1.5f, GOLD);
            drawText(cx + 328, btnY + 9, 1.35f, "RECALL ALL", WHITE);
        }
        drawRect(cx + 452, btnY, 114, 30, new Rgba(0.09f, 0.20f, 0.28f, 0.95f));
        drawRect(cx + 452, btnY, 114, 1.5f, CYAN);
        drawText(cx + 474, btnY + 9, 1.35f, "FITTING", WHITE);
        TowButton.draw(this, s, cx, cy);
    }

    private void drawStructureTargetActions(float cx, float cy, PlayerStructure ps, GameState s) {
        if (ps.proto) {
            int pct = Math.round(ps.completionFraction() * 100f);
            drawText(cx + 14, cy + 78, 1.35f,
                String.format("CONSTRUCTION: %d / %d PARTS (%d%%)", ps.totalDelivered(), ps.totalRequired(), pct), GOLD);
            String nextId = ps.nextNeededItemId();
            ShipInventory.ItemSpec nextSpec = (nextId != null) ? ItemCatalog.get().items.get(nextId) : null;
            String nextLabel = (nextSpec != null) ? (nextSpec.name + " (" + ps.remainingFor(nextId) + " LEFT)") : "COMPLETE";
            drawText(cx + 14, cy + 98, 1.2f, "NEXT NEEDED: " + nextLabel, MUTED);
            int builders = FleetCommand.builders(s).size();
            if (builders > 0) {
                drawStationBtn(cx + 14, cy + 120, 186, "ASSIGN BUILDERS (" + builders + ")", GREEN);
            } else if (FleetCommand.hasBuilders(s)) {
                drawText(cx + 14, cy + 130, 1.25f, "NO BUILDER DRONES SELECTED IN FLEET COMMAND", MUTED);
            }
            MaterialsPanel.drawButton(this, s);
            return;
        }
        StructureCard.draw(this, s, new Pos(cx, cy), ps);
        BatteryPanel.draw(this, s);
    }

    private void drawStationTargetActions(float cx, float cy, float dist, int miningDrones, boolean isFactory) {
        boolean inRange = dist <= StorageWindow.TRANSFER_RANGE;
        String msg = inRange ? "DOCKING PROXIMITY: IN RANGE (TRANSFER READY)"
            : String.format("PROXIMITY: APPROACH <= %.1f KM TO TRANSFER", StorageWindow.TRANSFER_RANGE);
        drawText(cx + 14, cy + 78, 1.35f, msg, inRange ? GREEN : new Rgba(1.0f, 0.65f, 0.25f, 1.0f));

        float btnY = cy + 104;
        drawStationBtn(cx + 14, btnY, 78, "BUY", CYAN);
        drawStationBtn(cx + 100, btnY, 78, "SELL", CYAN);
        drawStationBtn(cx + 186, btnY, 114, "INVENTORY", CYAN);
        drawStationBtn(cx + 308, btnY, 108, isFactory ? "FACTORY" : "REFINERY", isFactory ? CYAN : GOLD);
        if (miningDrones > 0) {
            drawStationBtn(cx + 424, btnY, 152, "DRONE DROPOFF (" + miningDrones + ")", GOLD);
        }
    }

    private void drawStationBtn(float bx, float by, float bw, String label, Rgba accent) {
        drawRect(bx, by, bw, 30, new Rgba(0.09f, 0.20f, 0.28f, 0.95f));
        drawRect(bx, by, bw, 1.5f, accent);
        drawText(bx + 10, by + 9, 1.25f, label, WHITE);
    }

    private void drawOreDepositsList(float cx, float cy, TargetInfo sel, int miningDrones) {
        String heading = "MINABLE ORES (SHARE @ PURITY) -> REFINED ELEMENTS:";
        if (sel.takeUnit == null) heading += "  " + OrePurity.yieldText(sel.deposits);
        drawText(cx + 14, cy + 78, 1.4f, heading, GREEN);
        float rowY = cy + 98;
        for (MineralRegistry.OreDeposit dep : sel.deposits) {
            String line = String.format("- %s (%d%% @ %d%%) -> %s",
                dep.ore.displayName, dep.percent, dep.purityPercent, dep.ore.elementListText);
            drawText(cx + 18, rowY, 1.4f, line, WHITE);
            rowY += 20;
        }
        drawText(cx + 14, rowY + 6, 1.4f, "OWNER:  " + sel.faction, MUTED);
        if (miningDrones > 0) {
            drawRect(cx + 14, rowY + 26, 204, 26, new Rgba(0.10f, 0.24f, 0.34f, 0.95f));
            drawRect(cx + 14, rowY + 26, 204, 1.5f, CYAN);
            drawText(cx + 24, rowY + 33, 1.35f, "ASSIGN DRONES (" + miningDrones + ")", WHITE);
            SalvageAllButton.draw(this, sel, cx, rowY + 26);
        }
    }

    private void drawInventoryOverlays(GameState s) {
        if (s.inventoryOpen) {
            String xfer = StorageWindow.isOpen(s) ? StorageWindow.sendLabel(s) : null;
            boolean recall = DroneController.countDeployedInSystem(s) > 0;
            drawInventoryWindow(s.ship.inventory,
                new WindowSpec(new Pos(s.invX, s.invY), new Pos(s.invW, s.invH),
                    "CORVETTE CARGO HOLD", CYAN, xfer), s.draggingItem, recall);
            InventorySortButton.draw(this, InventorySortButton.onShipWindow(s));
        }
        if (StorageWindow.isOpen(s)) {
            drawInventoryWindow(StorageWindow.inventory(s),
                new WindowSpec(new Pos(s.stationInvX, s.stationInvY), new Pos(s.stationInvW, s.stationInvH),
                    StorageWindow.title(s), GOLD, "<- TO SHIP"),
                s.draggingItem, false);
            InventorySortButton.draw(this, InventorySortButton.onHangarWindow(s));
            LogisticsPickupButton.draw(this, s);
        }
        drawContextPopups(s);
    }

    private void drawContextPopups(GameState s) {
        if (s.shipMenuOpen) drawContextPopup(s.shipMenuX, s.shipMenuY, "INVENTORY", CYAN);
        if (s.droneMenuTarget != null) {
            String lbl = (s.droneMenuTarget.count > 1) ? ("DEPLOY X" + s.droneMenuTarget.count) : "DEPLOY";
            drawContextPopup(s.droneMenuX, s.droneMenuY, lbl, GOLD);
        }
    }

    /** What the player is dragging follows the cursor above every window. */
    private void drawDraggedItems(GameState s) {
        if (s.draggingItem != null) {
            drawCargoTile(new Pos(s.dragMouseX - 32f, s.dragMouseY - 32f), 64f, s.draggingItem, true);
        }
        FittingOverlay.drawDraggedMod(this, s);
    }

    private void drawContextPopup(float px, float py, String label, Rgba accent) {
        drawRect(px, py, 156, 36, new Rgba(0.04f, 0.07f, 0.12f, 0.95f));
        drawRect(px, py, 156, 2, accent);
        drawText(px + 16, py + 11, 1.55f, label, WHITE);
    }

    private void drawInventoryWindow(ShipInventory inv, WindowSpec spec, ShipInventory.CargoItem draggingItem,
                                     boolean showRecallAll) {
        float wx = spec.pos.x, wy = spec.pos.y, w = spec.size.x, h = spec.size.y;
        drawRect(wx, wy, w, h, new Rgba(0.03f, 0.05f, 0.09f, 0.92f));
        drawRect(wx, wy, w, 28, new Rgba(0.08f, 0.14f, 0.22f, 0.96f));
        drawRect(wx, wy, w, 2, spec.accent);
        drawText(wx + 12, wy + 8, 1.55f, spec.title, spec.accent);

        if (showRecallAll) {
            drawRect(wx + w - 134, wy + 4, 102, 20, new Rgba(0.28f, 0.14f, 0.10f, 0.95f));
            drawText(wx + w - 126, wy + 8, 1.25f, "RECALL ALL", GOLD);
        }
        drawRect(wx + w - 26, wy + 4, 20, 20, new Rgba(0.32f, 0.08f, 0.10f, 0.92f));
        drawText(wx + w - 20, wy + 8, 1.5f, "X", WHITE);

        int visRows = Math.max(2, (int) ((h - 140f) / 72f));
        float trackH = Math.max(64f, h - 140f);
        drawCapacityBars(inv, wx, wy, w);
        drawInventoryGrid(inv, new Pos(wx + 16, wy + 72), visRows, draggingItem);
        drawVerticalScrollbar(new Pos(wx + w - 16, wy + 72),
            new ScrollSpec(trackH, inv.scrollRow, visRows, ShipInventory.ROWS, spec.accent));
        drawInventoryFooter(inv, spec, w, h);
        drawRect(wx + w - 14, wy + h - 14, 10, 10, spec.accent);
    }

    private void drawCapacityBars(ShipInventory inv, float wx, float wy, float w) {
        float halfBarW = (w - 40) * 0.5f;
        double usedM = inv.getUsedMassKg(), maxM = inv.maxMassKg;
        drawText(wx + 14, wy + 38, 1.2f, String.format("MASS: %.0f / %.0f KG", usedM, maxM), GOLD);
        drawRect(wx + 14, wy + 53, halfBarW, 7, new Rgba(0.08f, 0.11f, 0.16f, 0.95f));
        drawRect(wx + 14, wy + 53, halfBarW * (float) Math.min(1.0, usedM / maxM), 7, GOLD);

        float volX = wx + 26 + halfBarW;
        double usedV = inv.getUsedVolumeM3(), maxV = inv.maxVolumeM3;
        drawText(volX, wy + 38, 1.2f, String.format("VOL:  %.0f / %.0f M3", usedV, maxV), CYAN);
        drawRect(volX, wy + 53, halfBarW, 7, new Rgba(0.08f, 0.11f, 0.16f, 0.95f));
        drawRect(volX, wy + 53, halfBarW * (float) Math.min(1.0, usedV / maxV), 7, CYAN);
    }

    private void drawInventoryGrid(ShipInventory inv, Pos gridPos, int visRows, ShipInventory.CargoItem draggingItem) {
        float cell = 64f, gap = 8f;
        for (ShipInventory.CargoItem item : inv.items) {
            if (item == draggingItem) continue;
            int visRow = item.gridRow - inv.scrollRow;
            if (visRow < 0 || visRow >= visRows) continue;
            drawCargoTile(new Pos(gridPos.x + item.gridCol * (cell + gap), gridPos.y + visRow * (cell + gap)),
                cell, item, item == inv.selectedItem);
        }
    }

    private void drawInventoryFooter(ShipInventory inv, WindowSpec spec, float w, float h) {
        float wx = spec.pos.x, wy = spec.pos.y, footY = wy + h - 54;
        drawRect(wx + 12, footY, w - 24, 42, new Rgba(0.05f, 0.08f, 0.13f, 0.90f));
        if (inv.selectedItem == null) {
            drawText(wx + 20, footY + 14, 1.2f, "SELECT AN ITEM TO SEE IT HERE", MUTED);
            return;
        }
        ShipInventory.CargoItem sel = inv.selectedItem;
        drawText(wx + 20, footY + 7, 1.35f, sel.name + "  X" + sel.count, WHITE);
        drawText(wx + 20, footY + 24, 1.25f,
            String.format("MASS: %.1f KG   VOL: %.1f M3", sel.getTotalMassKg(), sel.getTotalVolumeM3()), CYAN);
        if (!"<- TO SHIP".equals(spec.transferLabel) && "DRONE".equals(sel.kind)) {
            float dx = (spec.transferLabel != null) ? (wx + w - 252) : (wx + w - 146);
            float dw = (spec.transferLabel != null) ? 98f : 126f;
            drawRect(dx, footY + 6, dw, 30, new Rgba(0.24f, 0.16f, 0.06f, 0.95f));
            drawText(dx + 14, footY + 15, 1.25f, "DEPLOY", GOLD);
        }
        if (spec.transferLabel != null) {
            drawRect(wx + w - 146, footY + 6, 126, 30, new Rgba(0.10f, 0.24f, 0.34f, 0.95f));
            drawText(wx + w - 138, footY + 15, 1.25f, spec.transferLabel, WHITE);
        }
    }

    private void drawMarketModal(GameState s) {
        if (s.marketMode == null || s.activeStation == null) return;
        float mw = s.marketW, mh = s.marketH;
        float mx = (s.marketX >= 0f) ? s.marketX : (s.winWidth - mw) * 0.5f;
        float my = (s.marketY >= 0f) ? s.marketY : (s.winHeight - mh) * 0.5f;

        drawRect(mx, my, mw, mh, new Rgba(0.03f, 0.05f, 0.09f, 0.95f));
        drawRect(mx, my, mw, 28, new Rgba(0.10f, 0.16f, 0.24f, 0.96f));
        drawRect(mx, my, mw, 2, CYAN);
        drawText(mx + 14, my + 8, 1.55f, s.activeStation.name + " // " + s.marketMode + " TERMINAL", CYAN);
        drawRect(mx + mw - 26, my + 4, 20, 20, new Rgba(0.32f, 0.08f, 0.10f, 0.92f));
        drawText(mx + mw - 20, my + 8, 1.5f, "X", WHITE);

        int visRows = Math.max(2, (int) ((mh - 64f) / 38f));
        float trackH = Math.max(48f, mh - 64f);
        java.util.List<MarketCatalog.MarketListing> listings = MarketCatalog.listingsFor(s, s.activeStation);
        int totalRows = "BUY".equals(s.marketMode) ? listings.size() : SellRows.of(s).size();
        int scroll = Math.max(0, Math.min(s.marketScrollRow, Math.max(0, totalRows - visRows)));

        if ("BUY".equals(s.marketMode)) {
            MarketDelivery.draw(this, s, mx, my, mw);
            drawMarketBuyRows(listings, new Pos(mx, my + 44), mw, visRows, scroll);
        } else if ("SELL".equals(s.marketMode)) {
            MarketSellOverlay.draw(this, s, new MarketSellOverlay.Rows(mx, my + 44, mw, visRows, scroll));
        }
        drawVerticalScrollbar(new Pos(mx + mw - 16, my + 44),
            new ScrollSpec(trackH, scroll, visRows, Math.max(1, totalRows), CYAN));
        drawRect(mx + mw - 14, my + mh - 14, 10, 10, CYAN);
    }

    private void drawMarketBuyRows(java.util.List<MarketCatalog.MarketListing> listings, Pos pos,
                                   float mw, int visRows, int scroll) {
        float mx = pos.x, rowY = pos.y;
        int end = Math.min(listings.size(), scroll + visRows);
        for (int i = scroll; i < end; i++) {
            MarketCatalog.MarketListing m = listings.get(i);
            drawText(mx + 16, rowY + 8, 1.35f, m.item.name, WHITE);
            drawText(mx + mw - 290, rowY + 8, 1.35f, m.buyPrice + " CR", GOLD);
            drawRect(mx + mw - 200, rowY, 82, 26, new Rgba(0.10f, 0.25f, 0.34f, 0.95f));
            drawText(mx + mw - 186, rowY + 7, 1.3f, "BUY 1", WHITE);
            drawRect(mx + mw - 106, rowY, 82, 26, new Rgba(0.10f, 0.25f, 0.34f, 0.95f));
            drawText(mx + mw - 92, rowY + 7, 1.3f, "BUY 5", WHITE);
            rowY += 38;
        }
    }

    private void drawSplitDialog(GameState s) {
        if (s.splitDialogTarget == null) return;
        float dw = 340f, dh = 160f;
        float dx = (s.winWidth - dw) * 0.5f, dy = (s.winHeight - dh) * 0.5f;

        drawRect(dx, dy, dw, dh, new Rgba(0.03f, 0.05f, 0.09f, 0.96f));
        drawRect(dx, dy, dw, 2, CYAN);
        drawText(dx + 14, dy + 12, 1.5f, "SPLIT STACK: " + s.splitDialogTarget.name, CYAN);

        int leave = s.splitDialogTarget.count - s.splitDialogAmount;
        drawText(dx + 14, dy + 38, 1.35f, String.format("TAKE: %d    LEAVE: %d", s.splitDialogAmount, leave), GOLD);

        float trackX = dx + 20, trackY = dy + 68, trackW = dw - 40;
        float frac = (s.splitDialogTarget.count > 2) ? (float) (s.splitDialogAmount - 1) / (s.splitDialogTarget.count - 2) : 0.5f;
        drawRect(trackX, trackY, trackW, 8, new Rgba(0.10f, 0.14f, 0.20f, 0.95f));
        drawRect(trackX, trackY, trackW * frac, 8, CYAN);
        drawRect(trackX + trackW * frac - 6, trackY - 5, 12, 18, WHITE);

        float btnW = 136, btnH = 32, btnY = dy + dh - 46;
        drawRect(dx + 20, btnY, btnW, btnH, new Rgba(0.10f, 0.26f, 0.34f, 0.95f));
        drawRect(dx + 20, btnY, btnW, 1.5f, CYAN);
        drawText(dx + 58, btnY + 10, 1.45f, "SPLIT", WHITE);
        drawRect(dx + dw - 20 - btnW, btnY, btnW, btnH, new Rgba(0.16f, 0.10f, 0.12f, 0.95f));
        drawText(dx + dw - 20 - btnW + 34, btnY + 10, 1.45f, "CANCEL", MUTED);
    }

    private void drawGalaxyMap(GameState s) {
        if (!s.galaxyMapOpen) return;
        float mw = GalaxyMap.panelWidth(s.winWidth), mh = GalaxyMap.panelHeight(s.winHeight);
        float mx = (s.winWidth - mw) * 0.5f, my = (s.winHeight - mh) * 0.5f;
        drawRect(mx, my, mw, mh, new Rgba(0.02f, 0.04f, 0.08f, 0.94f));
        drawRect(mx, my, mw, 2, CYAN);
        drawText(mx + 20, my + 16, 1.9f, "MILKY WAY SECTOR MAP // 16 SYSTEMS (12 STAR CLASSES)", CYAN);
        drawText(mx + 20, my + 42, 1.3f, "CLICK A STAR TO JUMP WITH THE XENON DRIVE", MUTED);

        float mapCx = mx + mw * 0.5f + s.mapPanX;
        float mapCy = my + mh * 0.54f + s.mapPanY;
        float scaleX = mw * 0.36f * s.mapZoom, scaleY = mh * 0.30f * s.mapZoom;
        float boxHalf = 22f * Math.max(0.75f, Math.min(1.6f, s.mapZoom));

        WindowRect panel = GalaxyMap.panel(s.winWidth, s.winHeight);
        WellMarks.drawLinks(this, s, node -> new Pos(mapCx + node.mapX * scaleX, mapCy + node.mapY * scaleY), panel);
        for (int i = 0; i < s.galaxyMap.systems.size(); i++) {
            GalaxyMap.SystemNode node = s.galaxyMap.systems.get(i);
            float nx = mapCx + node.mapX * scaleX;
            float ny = mapCy + node.mapY * scaleY;
            if (!isInsideMap(nx, ny, panel)) continue;
            drawMapSystemLabel(node, i, nx, ny, boxHalf, s.currentSystemId);
            SettlementMark.draw(this, s, node.id, nx - 58, ny + boxHalf + 50);
            CampaignMark.draw(this, s, node.id, new Pos(nx, ny), boxHalf);
            WellMarks.drawNote(this, s, node.id, nx - 58, ny + boxHalf + 64);
            DirectiveMarks.draw(this, s, node.id, nx - 58, ny + boxHalf + 78);
        }
    }

    /** True if a star at this position is within the part of the map panel that shows stars. */
    public static boolean isInsideMap(float nx, float ny, WindowRect panel) {
        return nx >= panel.x() + 12 && nx <= panel.x() + panel.width() - 12
            && ny >= panel.y() + 62 && ny <= panel.y() + panel.height() - 18;
    }

    private void drawMapSystemLabel(GalaxyMap.SystemNode node, int idx, float nx, float ny, float boxHalf, String currentId) {
        if (node.id.equals(currentId)) {
            drawRect(nx - boxHalf, ny - boxHalf, boxHalf * 2f, 2, GREEN);
            drawRect(nx - boxHalf, ny + boxHalf - 2, boxHalf * 2f, 2, GREEN);
        }
        Rgba tierCol = node.isCoreFederation ? CYAN : new Rgba(1.00f, 0.52f, 0.22f, 0.9f);
        drawText(nx - 58, ny + boxHalf + 6, 1.35f, "[" + (idx + 1) + "] " + node.name, WHITE);
        drawText(nx - 58, ny + boxHalf + 22, 1.15f, node.isCoreFederation ? "CORE (LOW PURITY)" : "FRONTIER (HIGH PURITY)", tierCol);
        ThreatTierLabel.draw(this, node, nx - 58, ny + boxHalf + 36);
    }

    private void drawPauseMenu(GameState s) {
        if (!s.pauseMenuOpen) return;
        drawRect(0, 0, s.winWidth, s.winHeight, new Rgba(0.0f, 0.01f, 0.02f, 0.55f));
        if (!MenuScreens.draw(this, s)) PauseMenu.draw(this, s);
    }

    private void drawBottomHud(GameState s, int fps) {
        int h = s.winHeight;
        drawRect(18, h - 92, 410, 74, new Rgba(0.03f, 0.05f, 0.09f, 0.72f));
        drawText(30, h - 80, 1.6f, String.format("SPEED: %5.1f M/S   MODE: %s",
            s.ship.velocity.length(), s.ship.autopilot.modeLabel()), WHITE);
        drawText(30, h - 58, 1.6f, "CAM FOCUS: " + s.cameraFocus.name(), GREEN);
        drawText(30, h - 38, 1.4f, "FPS: " + fps, MUTED);
    }

    private static final class ScrollSpec {
        final float h;
        final int scrollRow, visRows, totalRows;
        final Rgba col;
        ScrollSpec(float h, int scrollRow, int visRows, int totalRows, Rgba col) {
            this.h = h;
            this.scrollRow = scrollRow;
            this.visRows = visRows;
            this.totalRows = totalRows;
            this.col = col;
        }
    }

    private void drawVerticalScrollbar(Pos pos, ScrollSpec sb) {
        drawRect(pos.x, pos.y, 8, sb.h, new Rgba(0.07f, 0.10f, 0.15f, 0.90f));
        int maxScroll = Math.max(1, sb.totalRows - sb.visRows);
        float thumbH = (sb.totalRows <= sb.visRows) ? sb.h : Math.max(24f, sb.h * ((float) sb.visRows / sb.totalRows));
        float thumbY = pos.y + ((sb.totalRows <= sb.visRows) ? 0f : ((float) sb.scrollRow / maxScroll) * (sb.h - thumbH));
        drawRect(pos.x + 1, thumbY, 6, thumbH, new Rgba(sb.col.r, sb.col.g, sb.col.b, 0.85f));
    }

    private void drawCargoTile(Pos pos, float size, ShipInventory.CargoItem item, boolean selected) {
        float x = pos.x, y = pos.y;
        DroneType droneType = "DRONE".equals(item.kind) ? DroneType.fromItemId(item.id) : null;
        Rgba base = tileAccentColor(item.kind, droneType);
        if (selected) {
            drawRect(x - 2, y - 2, size + 4, size + 4, CYAN);
        }
        drawRect(x, y, size, size, new Rgba(base.r * 0.55f, base.g * 0.55f, base.b * 0.55f, 0.95f));
        drawRect(x, y, size, 3, base);
        if (droneType != null) {
            drawDroneTileIcon(x, y, droneType, base);
            drawTextFitted(new Pos(x + 8, y + 36), size - 16, 1.15f, item.shortCode, WHITE);
        } else {
            drawTextFitted(new Pos(x + 12, y + 18), size - 18, 2.0f, item.shortCode, WHITE);
        }

        if (item.stackable) {
            String qty = String.valueOf(item.count);
            float bw = Math.max(18, qty.length() * 8 + 6);
            drawRect(x + size - bw - 2, y + size - 15, bw, 13, new Rgba(0.02f, 0.04f, 0.07f, 0.88f));
            drawText(x + size - bw + 1, y + size - 13, 1.2f, qty, GOLD);
        }
    }

    private static Rgba tileAccentColor(String kind, DroneType droneType) {
        if (droneType != null) return new Rgba(droneType.accentR, droneType.accentG, droneType.accentB, 1.0f);
        float[] color = ItemCatalog.get().tileColor(kind);
        return new Rgba(color[0], color[1], color[2], 1.0f);
    }

    private void drawDroneTileIcon(float x, float y, DroneType type, Rgba accent) {
        float cx = x + 32f, cy = y + 20f;
        if (type.model == DroneType.Model.MINING) {
            drawRect(cx - 10, cy - 5, 20, 12, accent);
            drawRect(cx - 14, cy - 11, 5, 8, WHITE);
            drawRect(cx + 9, cy - 11, 5, 8, WHITE);
            drawRect(cx - 3, cy - 10, 6, 5, CYAN);
        } else if (type.model == DroneType.Model.COMBAT) {
            drawRect(cx - 4, cy - 12, 8, 20, accent);
            drawRect(cx - 16, cy - 2, 32, 6, WHITE);
            drawRect(cx - 3, cy + 6, 6, 4, GOLD);
        } else if (type.model == DroneType.Model.LOGISTICS) {
            drawCrateIcon(cx, cy, accent);
        } else if (type.model == DroneType.Model.REPAIR) {
            drawRect(cx - 12, cy - 8, 24, 16, accent);
            drawRect(cx - 2, cy - 6, 4, 12, WHITE);
            drawRect(cx - 6, cy - 2, 12, 4, WHITE);
        } else {
            drawRect(cx - 12, cy - 6, 24, 12, accent);
            drawRect(cx - 16, cy - 11, 6, 10, WHITE);
            drawRect(cx + 10, cy - 11, 6, 10, WHITE);
            drawRect(cx - 2, cy - 12, 4, 6, GOLD);
        }
    }

    /** A hauler: a wide cargo crate with pods on its flanks and a cab light in front. */
    private void drawCrateIcon(float cx, float cy, Rgba accent) {
        drawRect(cx - 14, cy - 9, 28, 18, accent);
        drawRect(cx - 14, cy - 1, 28, 2, WHITE);
        drawRect(cx - 19, cy - 6, 5, 12, WHITE);
        drawRect(cx + 14, cy - 6, 5, 12, WHITE);
        drawRect(cx - 4, cy - 13, 8, 4, CYAN);
    }

    /** How wide a line of text is at a scale: six units a character, less the last one's spacing. */
    public static float textWidth(String text, float scale) {
        return text.isEmpty() ? 0f : (text.length() * 6f - 1f) * scale;
    }

    /**
     * Text at this scale, or smaller if it would not fit in the width given. Shrunk text
     * keeps the same middle line, so it still sits where the full-size text would.
     */
    public void drawTextFitted(Pos at, float maxWidth, float scale, String text, Rgba col) {
        float width = textWidth(text, scale);
        float fitted = width > maxWidth ? scale * maxWidth / width : scale;
        // Glyphs are seven units tall.
        drawText(at.x, at.y + 3.5f * (scale - fitted), fitted, text, col);
    }

    public void drawText(float x, float y, float scale, String text, Rgba col) {
        String upper = text.toUpperCase();
        float cx = x;
        for (int i = 0; i < upper.length(); i++) {
            int[] glyph = FONT.get(upper.charAt(i));
            if (glyph != null) drawGlyph(new Pos(cx, y), scale, glyph, col);
            cx += 6.0f * scale;
        }
    }

    private void drawGlyph(Pos pos, float scale, int[] glyph, Rgba col) {
        for (int row = 0; row < 7; row++) {
            int bits = glyph[row];
            for (int colIdx = 0; colIdx < 5; colIdx++) {
                if ((bits & (1 << (4 - colIdx))) != 0) {
                    drawRect(pos.x + colIdx * scale, pos.y + row * scale, scale, scale, col);
                }
            }
        }
    }

    /** Until {@link #clearClip}, only what falls inside this area is drawn. */
    public void clipTo(WindowRect area) {
        clip = area;
    }

    public void clearClip() {
        clip = null;
    }

    public void drawRect(float x, float y, float w, float h, Rgba c) {
        if (clip == null) {
            putRect(new WindowRect(x, y, w, h), c);
            return;
        }
        WindowRect inside = new WindowRect(x, y, w, h).overlap(clip);
        if (inside.width() > 0f && inside.height() > 0f) putRect(inside, c);
    }

    private void putRect(WindowRect r, Rgba c) {
        // A busy screen is drawn in several batches, so nothing is ever left out.
        if (vertCount + 6 > MAX_VERTS) flush();
        float right = r.x() + r.width(), bottom = r.y() + r.height();
        putVert(r.x(), r.y(), c);
        putVert(r.x(), bottom, c);
        putVert(right, bottom, c);
        putVert(r.x(), r.y(), c);
        putVert(right, bottom, c);
        putVert(right, r.y(), c);
    }

    private void putVert(float x, float y, Rgba c) {
        buffer.put(x).put(y).put(c.r).put(c.g).put(c.b).put(c.a);
        vertCount++;
    }

    public void dispose() {
        glDeleteVertexArrays(vao);
        glDeleteBuffers(vbo);
        MemoryUtil.memFree(buffer);
        shader.dispose();
    }
}
