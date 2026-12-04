package spaceinc.ui.inventory;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.ScreenPixels;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ship fitting window as drawn: its slots, the ship's figures and the dragged mod. */
@GraphicsTest
class FittingOverlayTest {
    private static ScreenHud hud;

    private GameState game;
    private TestUi ui;

    @BeforeAll
    static void createHud() {
        hud = new ScreenHud();
    }

    @AfterAll
    static void dispose() {
        if (hud != null) hud.dispose();
    }

    @BeforeEach
    void openFitting() {
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        ui = new TestUi(game);
        game.ship.fitting.clear();
        game.ship.syncFittingStats();
        ScreenScenes.emptied(game.ship.inventory);
        game.fittingOpen = true;
    }

    private static ModSpec mod(String id) {
        return ItemCatalog.get().mods.get(id);
    }

    private static ModSpec anyModFor(ModSlotType type) {
        return ItemCatalog.get().mods.values().stream().filter(m -> m.slotType() == type).findFirst().orElseThrow();
    }

    private ModSpec fit(ModSlotType type, int slot) {
        ModSpec chosen = anyModFor(type);
        game.ship.fitting.fit(type, slot, chosen);
        game.ship.syncFittingStats();
        return chosen;
    }

    /** The top left corner of a slot. */
    private HudOverlay.Pos slot(ModSlotType type, int index) {
        return new HudOverlay.Pos(game.fittingX + 16f + index * 62f, game.fittingY + 56f + type.ordinal() * 80f);
    }

    @ParameterizedTest
    @EnumSource(ModSlotType.class)
    void eachKindOfSlotIsHeadedWithHowManyAreFilled(ModSlotType type) {
        int slots = game.ship.fitting.slotCount(type);
        assertTrue(hud.show(game).says(type.groupTitle + " (0/" + slots + ")"));

        ModSpec fitted = fit(type, 1);
        hud.show(game);

        assertTrue(hud.says(type.groupTitle + " (1/" + slots + ")"));
        assertTrue(hud.says(fitted.item().shortCode));
        assertEquals(1, hud.texts().stream().filter("FIT"::equals).count());
    }

    private String figure(String name) {
        hud.show(game);
        float y = hud.exactly(name + ":").y();
        return hud.labels.stream().filter(l -> l.y() == y && l.x() == game.fittingX + 378f)
            .findFirst().orElseThrow().text();
    }

    @Test
    void thePanelShowsTheShipsFigures() {
        assertEquals(String.format("%.0f KM/S", game.ship.maxSpeed(false)), figure("CRUISE SPEED"));
        assertEquals(String.format("%.0f KM/S", game.ship.maxSpeed(true)), figure("BOOST SPEED"));
        assertEquals(String.format("%.1f RAD/S", game.ship.turnRate()), figure("TURN RATE"));
        assertEquals(String.format("%.0f HP  (EHP %.0f)", game.ship.maxHullHp(), game.ship.maxHullHp()),
            figure("HULL ARMOR"));
        assertEquals("0/3  (0 DPS)", figure("WEAPONS"));
    }

    @Test
    void theWeaponsLineAddsUpTheFittedWeaponsDamage() {
        game.ship.fitting.fit(ModSlotType.WEAPON, 0, mod("MOD_PULSE_LASER"));
        game.ship.fitting.fit(ModSlotType.WEAPON, 1, mod("MOD_RAILGUN"));

        // 24 x 2.2 + 110 x 0.45 = 52.8 + 49.5
        assertEquals("2/3  (102 DPS)", figure("WEAPONS"));
    }

    @Test
    void theFiguresFollowTheFittedMods() {
        String before = figure("CARGO CAP");

        game.ship.fitting.fit(ModSlotType.UTILITY, 0, mod("MOD_CARGO_EXPANDER"));
        game.ship.syncFittingStats();

        assertFalse(before.equals(figure("CARGO CAP")));
        assertEquals(String.format("%.0f KG / %.0f M3", game.ship.inventory.maxMassKg,
            game.ship.inventory.maxVolumeM3), figure("CARGO CAP"));
    }

    @Test
    void withNoSlotChosenThePanelSaysHowToFit() {
        assertTrue(hud.show(game).says("DRAG MODS FROM CARGO TO FIT"));
        game.selectedFitCategory = ModSlotType.WEAPON;

        assertTrue(hud.show(game).says("DRAG MODS FROM CARGO TO FIT"));
    }

    @Test
    void aClickedEmptySlotSaysWhatGoesInIt() {
        HudOverlay.Pos at = slot(ModSlotType.SHIELD, 0);

        ui.click(at.x + 20f, at.y + 20f);
        hud.show(game);

        assertTrue(hud.says("EMPTY " + ModSlotType.SHIELD.label + " SLOT"));
        assertTrue(hud.says("DROP A " + ModSlotType.SHIELD.label + " MOD HERE"));
        assertFalse(hud.says("UNFIT"));
    }

    @Test
    void aClickedModIsDescribedAndTheUnfitButtonRemovesIt() {
        ModSpec fitted = fit(ModSlotType.UTILITY, 0);
        HudOverlay.Pos at = slot(ModSlotType.UTILITY, 0);

        ui.click(at.x + 20f, at.y + 20f);
        hud.show(game);
        assertTrue(hud.says(fitted.item().name));
        assertTrue(hud.says(fitted.summary()));
        hud.click(ui, "UNFIT");

        assertEquals(0, game.ship.fitting.fittedCount(ModSlotType.UTILITY));
        assertEquals(1, TestGames.count(game.ship.inventory, fitted.item().id));
    }

    @Test
    void theChosenSlotIsFramed() {
        BufferedImage plain = hud.picture(game);
        game.selectedFitCategory = ModSlotType.PROPULSION;
        game.selectedFitSlot = 1;

        BufferedImage framed = hud.picture(game);

        HudOverlay.Pos at = slot(ModSlotType.PROPULSION, 1);
        assertTrue(ScreenPixels.changed(plain, framed, new WindowRect(at.x, at.y - 2f, 54f, 2f)) > 90);
    }

    @Test
    void aDraggedModLeavesItsSlotEmptyAndFollowsTheMouse() {
        ModSpec fitted = fit(ModSlotType.WEAPON, 0);
        game.draggingFitCategory = ModSlotType.WEAPON;
        game.draggingFitSlot = 0;
        game.dragMouseX = 1000f;
        game.dragMouseY = 700f;

        ScreenHud.Label code = hud.show(game).exactly(fitted.item().shortCode);

        assertEquals(979f, code.x());
        assertEquals(691f, code.y());
        assertFalse(hud.texts().contains("FIT"));
    }

    /** Where a label was drawn among everything drawn: later is on top. */
    private int drawnAt(String text) {
        List<String> texts = hud.texts();
        assertTrue(texts.contains(text), text);
        return texts.lastIndexOf(text);
    }

    @Test
    void aCargoItemDraggedOntoTheFittingWindowIsDrawnOnTopOfIt() {
        game.inventoryOpen = true;
        game.draggingItem = ScreenScenes.put(game.ship.inventory, "EL_H", 7);
        game.dragMouseX = game.fittingX + 60f;
        game.dragMouseY = game.fittingY + 80f;

        hud.show(game);

        assertTrue(drawnAt("7") > drawnAt("PLAYER CORVETTE // SHIP FITTING"));
    }

    @Test
    void aDraggedModIsDrawnOnTopOfTheOtherWindows() {
        ModSpec fitted = fit(ModSlotType.WEAPON, 0);
        game.draggingFitCategory = ModSlotType.WEAPON;
        game.draggingFitSlot = 0;
        game.fleet.open = true;

        hud.show(game);

        assertTrue(drawnAt(fitted.item().shortCode) > drawnAt("FLEET COMMAND"));
    }

    @Test
    void draggingAnEmptySlotDrawsNothingAtTheMouse() {
        BufferedImage plain = hud.picture(game);
        game.draggingFitCategory = ModSlotType.WEAPON;
        game.draggingFitSlot = 0;
        game.dragMouseX = 1000f;
        game.dragMouseY = 700f;

        BufferedImage dragging = hud.picture(game);

        assertEquals(0, ScreenPixels.changed(plain, dragging, new WindowRect(960f, 660f, 80f, 80f)));
        game.draggingFitSlot = -1;
        assertEquals(0, ScreenPixels.changed(plain, hud.picture(game), new WindowRect(960f, 660f, 80f, 80f)));
    }

    @Test
    void theWindowAndItsCrossAreDrawnWhereTheyWork() {
        game.fittingX = 500f;
        game.fittingY = 400f;

        ScreenHud.Label title = hud.show(game).label("PLAYER CORVETTE // SHIP FITTING");
        assertEquals(512f, title.x());
        hud.click(ui, "X");

        assertFalse(game.fittingOpen);
        assertFalse(hud.show(game).says("SHIP PERFORMANCE"));
    }
}
