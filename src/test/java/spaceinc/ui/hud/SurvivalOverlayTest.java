package spaceinc.ui.hud;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.items.ModSlotType;
import spaceinc.ship.ShipTanks;
import spaceinc.ship.SurvivalController;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.ScreenPixels;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The low oxygen warning, the jump drive's state and the rescue and game over screens. */
@GraphicsTest
class SurvivalOverlayTest {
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
    void newGame() {
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        ui = new TestUi(game);
    }

    private void carryOxygen(int units) {
        ScreenScenes.emptied(game.ship.inventory);
        if (units > 0) TestGames.give(game.ship.inventory, "EL_O", units);
    }

    @ParameterizedTest
    @CsvSource({
        "0, 0.5, NO SPARE UNITS IN CARGO - AIR RUNS OUT IN 0:30",
        "1, 1.0, 1 SPARE UNIT IN CARGO - AIR RUNS OUT IN 2:00",
        "6, 0.25, 6 SPARE UNITS IN CARGO - AIR RUNS OUT IN 6:15"
    })
    void runningLowOnOxygenWarnsWithTheTimeLeft(int spare, double level, String detail) {
        carryOxygen(spare);
        game.ship.tanks.setLevel(ShipTanks.Tank.OXYGEN, level);

        hud.show(game);

        assertTrue(hud.says("WARNING: LOW OXYGEN"));
        assertTrue(hud.says(detail), hud.texts().toString());
    }

    @Test
    void runningLowOnHydrogenWarnsWithTheFlyingTimeLeftUnderTheOxygenWarning() {
        carryOxygen(0);
        TestGames.give(game.ship.inventory, "EL_H", 1);
        game.ship.tanks.setLevel(ShipTanks.Tank.HYDROGEN, 0.5);

        hud.show(game);

        assertTrue(hud.says("WARNING: LOW HYDROGEN"));
        assertTrue(hud.label("WARNING: LOW HYDROGEN").y() > hud.label("WARNING: LOW OXYGEN").y());
        int seconds = (int) Math.ceil(1.5 * ItemCatalog.get().survival.burn().hydrogenSeconds());
        String left = String.format("1 SPARE UNIT IN CARGO - ABOUT %d:%02d OF FLYING LEFT", seconds / 60, seconds % 60);
        assertTrue(hud.says(left), hud.texts().toString());
    }

    @Test
    void withEnoughHydrogenThereIsNoHydrogenWarning() {
        carryOxygen(0);
        TestGames.give(game.ship.inventory, "EL_H", ItemCatalog.get().survival.warnings().lowHydrogenUnits());

        assertFalse(hud.show(game).says("LOW HYDROGEN"));
    }

    @Test
    void withEnoughSpareOxygenThereIsNoWarning() {
        carryOxygen(ItemCatalog.get().survival.lowOxygenUnits());

        assertFalse(hud.show(game).says("LOW OXYGEN"));
    }

    @Test
    void theWarningFramesTheScreenAndPulses() {
        carryOxygen(0);
        game.currentElapsed = 0.26f;
        BufferedImage bright = hud.picture(game);
        game.currentElapsed = 0.79f;
        BufferedImage dim = hud.picture(game);

        for (float[] edge : new float[][] { { 700, 3 }, { 700, 896 }, { 3, 400 }, { 1436, 400 } }) {
            int strong = ScreenPixels.red(ScreenPixels.at(bright, edge[0], edge[1]));
            int weak = ScreenPixels.red(ScreenPixels.at(dim, edge[0], edge[1]));
            assertTrue(strong > 240 && weak > 100 && weak < 150, strong + " then " + weak);
        }
    }

    @Test
    void theWarningWaitsWhilePaused() {
        carryOxygen(0);
        game.pauseMenuOpen = true;

        assertFalse(hud.show(game).says("LOW OXYGEN"));
    }

    /** The seconds the warning gives before the air is gone. */
    private int secondsPromised() {
        Matcher time = Pattern.compile("(\\d+):(\\d\\d)").matcher(hud.show(game).label("AIR RUNS OUT").text());
        assertTrue(time.find());
        return Integer.parseInt(time.group(1)) * 60 + Integer.parseInt(time.group(2));
    }

    private int secondsUntilDead() {
        int seconds = 0;
        while (game.peril != Peril.DEAD && seconds < 10_000) {
            SurvivalController.update(game, 1f);
            seconds++;
        }
        return seconds;
    }

    @Test
    void theAirLastsAsLongAsTheWarningSays() {
        carryOxygen(2);

        int promised = secondsPromised();

        assertEquals(promised, secondsUntilDead(), 2);
    }

    @Test
    void theAirLastsAsLongAsTheWarningSaysWithARecyclerFitted() {
        carryOxygen(2);
        game.ship.fitting.fit(ModSlotType.UTILITY, 0, ItemCatalog.get().mods.get("MOD_ATMOSPHERIC_RECYCLER"));

        int promised = secondsPromised();

        assertEquals(promised, secondsUntilDead(), 2);
    }

    @ParameterizedTest
    @CsvSource({
        "1.0, 2, XENON DRIVE READY - SPARE UNITS: 2",
        "0.0, 0, 'XENON DRIVE EMPTY - LOAD XENON INTO CARGO, OR FLY TO A JUMP GATE'"
    })
    void theMapSaysWhetherTheDriveCanJump(double level, int spare, String message) {
        ScreenScenes.emptied(game.ship.inventory);
        if (spare > 0) TestGames.give(game.ship.inventory, "EL_XE", spare);
        game.ship.tanks.setLevel(ShipTanks.Tank.XENON, level);
        game.galaxyMapOpen = true;

        hud.show(game);

        assertTrue(hud.says(message), hud.texts().toString());
        assertEquals(level < 1.0, hud.label(message).color().r > 0.9f);
    }

    @Test
    void aOneWayJumpAsksToBeClickedAgain() {
        ScreenScenes.emptied(game.ship.inventory);
        game.galaxyMapOpen = true;
        game.unconfirmedJumpId = "VEGA";

        List<String> texts = hud.show(game).texts();

        assertTrue(texts.stream().anyMatch(t -> t.startsWith("VEGA - ")
            && t.endsWith(" - NO SPARE XENON TO GET BACK - JUMP? CLICK OR PRESS AGAIN")), texts.toString());
    }

    @Test
    void beingStrandedExplainsTheRescueAndItsPrice() {
        game.peril = Peril.STRANDED;
        game.credits = 9000;

        hud.show(game);

        assertTrue(hud.says("OUT OF HYDROGEN"));
        assertTrue(hud.says("A RESCUE COSTS 50% OF YOUR CREDITS: 4500 CR"), hud.texts().toString());
        assertTrue(hud.says("EXCEPT OXYGEN AND HYDROGEN"));
        assertFalse(hud.says("GAME OVER"));
    }

    @Test
    void theRescueTakesWhatTheScreenSaysItWill() {
        game.peril = Peril.STRANDED;
        ScreenScenes.emptied(game.ship.inventory);
        List.of("EL_O", "EL_H", "EL_XE", "SUB_HULL_PLATE")
            .forEach(id -> TestGames.give(game.ship.inventory, id, 1));

        hud.click(ui, "ACCEPT RESCUE");

        assertEquals(List.of("EL_O", "EL_H"), game.ship.inventory.items.stream().map(i -> i.id).toList());
    }

    private void die(String... saves) {
        game.peril = Peril.DEAD;
        game.availableSaves = List.of(saves);
    }

    @Test
    void theGameOverScreenOffersTheSavedGames() {
        die("ONE", "TWO");

        hud.show(game);

        assertTrue(hud.says("GAME OVER"));
        assertTrue(hud.says("THE SHIP RAN OUT OF OXYGEN"));
        assertTrue(hud.says("LOAD A SAVED GAME:"));
        assertTrue(hud.texts().containsAll(List.of("ONE", "TWO", "NEW GAME", "MAIN MENU")));
    }

    @Test
    void withNoSavedGamesTheScreenSaysSo() {
        die();

        assertTrue(hud.show(game).says("NO SAVED GAMES"));
    }

    @Test
    void aFailedLoadIsExplainedOnTheScreen() {
        die("MISSING");
        assertEquals(0, hud.show(game).texts().stream().filter(t -> t.startsWith("LOAD FAILED")).count());

        hud.click(ui, "MISSING");
        hud.show(game);

        assertEquals(Peril.DEAD, game.peril);
        assertTrue(hud.exactly(game.statusMsg).y() > SurvivalLayout.deadPanel(game).y() + 480f);
    }

    @ParameterizedTest
    @CsvSource({ "NEW GAME, false", "MAIN MENU, true" })
    void theGameOverButtonsAreWhereTheyAreDrawn(String label, boolean title) {
        die();

        hud.click(ui, label);

        assertEquals(Peril.NONE, game.peril);
        assertEquals(title, game.atTitle);
    }
}
