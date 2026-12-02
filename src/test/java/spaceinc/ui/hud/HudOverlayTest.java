package spaceinc.ui.hud;

import spaceinc.game.GameState;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.ScreenPixels;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.ui.WindowRect;
import spaceinc.game.Simulation;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.BuildUiController;
import spaceinc.ui.menu.LegalState;
import spaceinc.ui.menu.PauseMenu;
import spaceinc.ui.menu.SettingsMenu;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;

/** The letters and rectangles the HUD is made of, and the panels always on screen. */
@GraphicsTest
class HudOverlayTest {
    private static final HudOverlay.Rgba RED = new HudOverlay.Rgba(1f, 0f, 0f, 1f);
    private static ScreenHud hud;

    private GameState game;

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
    }

    private BufferedImage pictureWith(Runnable drawing) {
        hud.alsoDraw = drawing;
        return hud.picture(game);
    }

    private static boolean isRed(BufferedImage picture, float x, float y) {
        return ScreenPixels.at(picture, x, y) == 0xFF0000;
    }

    @ParameterizedTest
    @ValueSource(strings = { "T", "t" })
    void lettersAreDrawnFromTheirBitmapInEitherCase(String letter) {
        BufferedImage picture = pictureWith(() -> hud.drawText(600f, 300f, 10f, letter, RED));

        assertAll(
            () -> assertTrue(isRed(picture, 605f, 305f), "left end of the bar"),
            () -> assertTrue(isRed(picture, 645f, 305f), "right end of the bar"),
            () -> assertTrue(isRed(picture, 625f, 365f), "foot of the stem"),
            () -> assertFalse(isRed(picture, 605f, 335f), "beside the stem"),
            () -> assertFalse(isRed(picture, 655f, 305f), "past the letter"));
    }

    @Test
    void aCharacterTheFontLacksLeavesAGapOfItsWidth() {
        BufferedImage picture = pictureWith(() -> hud.drawText(600f, 300f, 10f, "~T", RED));

        assertEquals(0, ScreenPixels.count(picture, new WindowRect(600f, 300f, 59f, 70f), c -> c == 0xFF0000));
        assertTrue(isRed(picture, 665f, 305f));
    }

    @ParameterizedTest
    @CsvSource({ "a, true", "A, true", "Ö, true", "ö, true", "7, true", "[, true", "~, false", "é, false" })
    void theFontSaysWhichCharactersItHas(char c, boolean drawable) {
        assertEquals(drawable, HudOverlay.canDraw(c));
    }

    @Test
    void clippedRectanglesAreCutOffAtTheEdgesOfTheClip() {
        BufferedImage picture = pictureWith(() -> {
            hud.clipTo(new WindowRect(600f, 300f, 50f, 50f));
            hud.drawRect(550f, 280f, 200f, 200f, RED);
            hud.drawRect(700f, 300f, 20f, 20f, RED);
            hud.clearClip();
            hud.drawRect(800f, 300f, 20f, 20f, RED);
        });

        assertEquals(2500, ScreenPixels.count(picture, new WindowRect(540f, 270f, 230f, 220f), c -> c == 0xFF0000));
        assertTrue(isRed(picture, 810f, 310f));
    }

    @Test
    void moreRectanglesThanOneBatchHoldsAreAllDrawn() {
        BufferedImage picture = pictureWith(() -> {
            for (int i = 0; i < 60_000; i++) hud.drawRect(400f + i % 300 * 2, 200f + i / 300 * 2, 2f, 2f, RED);
        });

        assertEquals(600 * 400, ScreenPixels.count(picture, new WindowRect(400f, 200f, 600f, 400f), c -> c == 0xFF0000));
    }

    @Test
    void halfClearColoursLetWhatIsUnderneathShowThrough() {
        BufferedImage picture = pictureWith(() -> {
            hud.drawRect(600f, 300f, 20f, 20f, RED);
            hud.drawRect(600f, 300f, 20f, 20f, new HudOverlay.Rgba(0f, 0f, 1f, 0.5f));
        });

        ScreenPixels.assertColor(0x800080, ScreenPixels.at(picture, 610f, 310f));
    }

    @Test
    void theTopPanelDescribesTheSystemAndTheCredits() {
        game.credits = 4321;

        hud.show(game);

        assertTrue(hud.says("SYSTEM: SOL SYSTEM // FEDERATION CORE (LOW PURITY)"));
        assertTrue(hud.says("STAR: " + game.starSystem.starType.displayName));
        assertTrue(hud.says("CREDITS: 4321 CR"));
    }

    @Test
    void aFrontierSystemSaysSo() {
        game = TestGames.in("VEGA");

        hud.show(game);

        assertTrue(hud.says("FRONTIER (HIGH PURITY)"));
    }

    @Test
    void theStatusMessageIsShownOnlyWhileThereIsOne() {
        hud.show(game);
        int without = hud.fills.size();
        game.setStatus("DOCKED SAFELY");

        hud.show(game);

        assertTrue(hud.says("DOCKED SAFELY"));
        assertEquals(without + 1, hud.fills.size());
    }

    @Test
    void theBottomPanelsShowSpeedModeFocusAndFrameRate() {
        game.ship.velocity.set(3f, 0f, 4f);

        hud.show(game);

        assertTrue(hud.says("SPEED:   5.0 M/S   MODE: " + game.ship.autopilot.modeLabel()));
        assertTrue(hud.says("CAM FOCUS [TAB]: PLAYER CORVETTE"));
        assertTrue(hud.says("FPS: 60"));
    }

    /** The "[KEY] NAME" hints of the top panel, as pairs of key and name. */
    private List<String[]> keyHints() {
        List<String[]> hints = new ArrayList<>();
        Pattern hint = Pattern.compile("\\[(\\w+)] (\\w+)");
        for (String text : hud.show(game).texts()) {
            Matcher found = hint.matcher(text);
            while (found.find() && !text.startsWith("CAM FOCUS")) {
                hints.add(new String[] { found.group(1), found.group(2) });
            }
        }
        return hints;
    }

    private boolean opened(String name) {
        return switch (name) {
            case "INVENTORY" -> game.inventoryOpen;
            case "GALAXY" -> game.galaxyMapOpen;
            case "FLEET" -> game.fleet.open;
            case "BUILD" -> game.buildMenuOpen;
            case "FITTING" -> game.fittingOpen;
            case "MENU" -> game.pauseMenuOpen;
            default -> false;
        };
    }

    @Test
    void everyKeyOfferedOnScreenDoesWhatItSays() {
        List<String[]> hints = keyHints();
        assertEquals(6, hints.size());

        for (String[] hint : hints) {
            newGame();
            int key = hint[0].equals("ESC") ? GLFW_KEY_ESCAPE : GLFW_KEY_A + (hint[0].charAt(0) - 'A');

            new TestUi(game).key(key);

            assertTrue(opened(hint[1]), "[" + hint[0] + "] " + hint[1]);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = { GLFW_KEY_W, GLFW_KEY_UP, GLFW_KEY_S, GLFW_KEY_A, GLFW_KEY_RIGHT })
    void theThrustHelpMatchesTheKeys(int key) {
        assertTrue(hud.show(game).says("WASD / ARROWS : THRUST"));

        assertTrue(Simulation.moveInput(game.camera, Set.of(key)::contains).length() > 0.9f);
    }

    @Test
    void eitherShiftKeyEngagesTheAfterburnerAsTheHelpSays() {
        assertTrue(hud.show(game).says("SHIFT         : AFTERBURNER"));

        Simulation.frame(game, Set.of(GLFW_KEY_W, GLFW_KEY_RIGHT_SHIFT)::contains, 0.05f);

        assertTrue(game.ship.isAfterburning());
    }

    @Test
    void everyCharacterOfThePlacementMessageCanBeDrawn() {
        game.ship.position.set(ScreenScenes.EMPTY_SPACE);
        ScreenScenes.aim(game, new org.joml.Vector3f(400f, 0f, 400f));
        BuildUiController build = new BuildUiController(game);
        game.placingStructureType = StructureType.STORAGE_DEPOT;
        build.updatePlacementCursor(720f, 450f);
        build.handleLeftClick(720f, 450f);

        assertTrue(game.statusMsg.startsWith("PLACED PROTO"), game.statusMsg);
        assertTrue(game.statusMsg.chars().allMatch(c -> HudOverlay.canDraw((char) c)), game.statusMsg);
    }

    @Test
    void thePauseMenuDimsTheGameAndDrawsItsButtons() {
        game.pauseMenuOpen = true;

        hud.show(game);

        for (PauseMenu.Item item : PauseMenu.Item.values()) assertTrue(hud.says(item.label), item.label);
    }

    @Test
    void aMenuScreenReplacesThePauseMenu() {
        game.pauseMenuOpen = true;
        game.menuSubMode = SettingsMenu.MODE;

        hud.show(game);

        assertTrue(hud.says("MUSIC VOLUME"));
        assertFalse(hud.says("SPACEINC MENU"));
    }

    @Test
    void theLicenseScreenIsDrawnAloneOverEverything() {
        game.legal.open(LegalState.Mode.ACCEPT);
        game.atTitle = true;

        hud.show(game);

        assertTrue(hud.says("I ACCEPT"));
        assertFalse(hud.says("NEW GAME") || hud.says("CREDITS:"));
    }

    @Test
    void onTheMainMenuNoGamePanelsAreDrawn() {
        game.atTitle = true;

        hud.show(game);

        assertTrue(hud.says("NEW GAME"));
        assertFalse(hud.says("CREDITS:") || hud.says("OXYGEN"));
    }

    @Test
    void theHudStretchesToTheWindowItIsDrawnIn() {
        Graphics.resize(game, 1000, 700);

        BufferedImage picture = hud.picture(game);

        // The controls help sits in the bottom right corner whatever the size.
        assertTrue(ScreenPixels.lit(picture, new WindowRect(636f, 598f, 340f, 90f)) > 200);
    }
}
