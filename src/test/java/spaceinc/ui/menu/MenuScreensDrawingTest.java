package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.PersistenceFiles;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.opengl.GL11.*;

/**
 * The pause, load and settings screens are drawn where they can be clicked.
 */
@GraphicsTest
class MenuScreensDrawingTest {
    private static HudOverlay hud;

    private GameState game;

    @BeforeAll
    static void makeTheHud() {
        hud = new HudOverlay();
    }

    @AfterAll
    static void disposeOfTheHud() {
        hud.dispose();
    }

    @BeforeEach
    void atTheMainMenu() {
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        game.atTitle = true;
    }

    private BufferedImage draw() {
        glViewport(0, 0, TestGames.WIDTH, TestGames.HEIGHT);
        glClearColor(0f, 0f, 0f, 1f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        hud.render(game, 60);
        return Graphics.capture(TestGames.WIDTH, TestGames.HEIGHT);
    }

    /** The colour just inside the right-hand end of an area, clear of any label. */
    private static int colour(BufferedImage picture, WindowRect area) {
        return picture.getRGB((int) (area.x() + area.width() - 6f), (int) (area.y() + area.height() * 0.5f))
            & 0xFFFFFF;
    }

    private static int red(int colour) {
        return colour >> 16;
    }

    private static int blue(int colour) {
        return colour & 255;
    }

    @Test
    void thePauseMenuDrawsEveryButtonWithQuitInRed() {
        game.atTitle = false;
        game.pauseMenuOpen = true;

        BufferedImage picture = draw();

        for (PauseMenu.Item item : PauseMenu.Item.values()) {
            int colour = colour(picture, PauseMenu.button(game, item));
            assertEquals(item == PauseMenu.Item.QUIT, red(colour) > blue(colour), item + " " + colour);
        }
    }

    @Test
    void theLoadScreenDrawsARowForEachSaveThereIs() {
        PersistenceFiles.saveWithCredits(game, "ONLY", 1);
        LoadMenu.open(game);

        BufferedImage picture = draw();

        SaveList list = LoadMenu.list(game);
        assertNotEquals(colour(picture, list.area(0)), colour(picture, list.area(1)));
        assertEquals(colour(picture, list.area(1)), colour(picture, list.area(2)));
        assertNotEquals(0, colour(picture, LoadMenu.backButton(game)));
    }

    @Test
    void anEmptyLoadScreenSaysThereAreNoSaves() {
        LoadMenu.open(game);

        BufferedImage picture = draw();

        // The note is written where the first rows would be.
        WindowRect first = LoadMenu.list(game).area(0);
        long colours = java.util.stream.IntStream.range((int) first.x(), (int) (first.x() + first.width()))
            .flatMap(x -> java.util.stream.IntStream.range((int) first.y(), (int) first.y() + 32)
                .map(y -> picture.getRGB(x, y)))
            .distinct().count();
        assertTrue(colours > 1, "text drawn in the empty list");
    }

    @ParameterizedTest
    @CsvSource({"0", "25", "75", "100"})
    void theVolumeSliderIsFilledAsFarAsTheVolume(int volume) {
        game.menuSubMode = SettingsMenu.MODE;
        game.settings.setMusicVolume(volume);

        BufferedImage picture = draw();

        float left = (game.winWidth - 400f) * 0.5f + 24f;
        int y = (int) ((game.winHeight - SettingsMenu.PANEL_H) * 0.5f + SettingsMenu.MUSIC_SLIDER_Y) + 5;
        List<Integer> samples = List.of(40, 120, 232, 312);
        List<Boolean> filled = samples.stream()
            .map(along -> blue(picture.getRGB((int) left + along, y) & 0xFFFFFF) > 200).toList();
        assertEquals(samples.stream().map(along -> along < 352 * volume / 100).toList(), filled);
    }

    @Test
    void withNoScreenOpenNothingIsDrawnForOne() {
        assertEquals(false, MenuScreens.draw(hud, game));
    }

    @ParameterizedTest
    @CsvSource({"SAVE", "LOAD", "SETTINGS"})
    void eachOpenScreenIsDrawnInPlaceOfTheMenu(String mode) {
        game.menuSubMode = mode;

        assertTrue(MenuScreens.draw(hud, game));
    }
}
