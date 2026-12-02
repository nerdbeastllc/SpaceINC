package spaceinc.ui;

import spaceinc.game.GameState;
import spaceinc.game.PlayerSettings;
import spaceinc.testsupport.PersistenceFiles;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WindowLayoutsTest {
    private final WindowLayouts layouts = new WindowLayouts();
    private GameState game;

    @BeforeEach
    void newGame() {
        TestSandbox.empty();
        game = TestGames.sol();
    }

    private static List<Optional<WindowRect>> saved() {
        PlayerSettings settings = PlayerSettings.load(PlayerSettings.FILE);
        return Arrays.stream(UiWindow.values()).map(w -> settings.windowLayout(w.key)).toList();
    }

    @ParameterizedTest
    @EnumSource(UiWindow.class)
    void aWindowMovedBetweenPressAndReleaseIsSaved(UiWindow window) {
        WindowRect moved = new WindowRect(21f, 31f, 700f, 450f);
        layouts.mousePressed(game);
        window.apply(game, moved);

        layouts.mouseReleased(game);

        List<Optional<WindowRect>> expected = Arrays.stream(UiWindow.values())
            .map(w -> w == window ? Optional.of(moved) : Optional.<WindowRect>empty()).toList();
        assertEquals(expected, saved());
    }

    @ParameterizedTest
    @EnumSource(UiWindow.class)
    void aSavedWindowComesBackInTheNextGame(UiWindow window) {
        layouts.mousePressed(game);
        window.apply(game, new WindowRect(21f, 31f, 700f, 450f));
        layouts.mouseReleased(game);

        GameState next = TestGames.sol();

        assertEquals(new WindowRect(21f, 31f, 700f, 450f), window.read(next));
    }

    @Test
    void nothingIsSavedWhenNoWindowMoved() {
        layouts.mousePressed(game);

        layouts.mouseReleased(game);

        assertFalse(Files.exists(PersistenceFiles.SETTINGS));
    }

    @Test
    void aReleaseWithoutAPressSavesNothing() {
        layouts.mousePressed(game);
        layouts.mouseReleased(game);
        game.invX += 50f;

        layouts.mouseReleased(game);

        assertFalse(Files.exists(PersistenceFiles.SETTINGS));
    }

    @Test
    void restoringLeavesUnsavedWindowsAlone() {
        game.invX = 77f;

        WindowLayouts.restore(game);

        assertEquals(77f, game.invX);
    }

    @Test
    void aFailureToSaveIsReported() {
        PersistenceFiles.block(PersistenceFiles.SETTINGS);
        layouts.mousePressed(game);
        game.invX += 50f;

        layouts.mouseReleased(game);

        assertTrue(game.statusMsg.startsWith("COULD NOT SAVE SETTINGS: "), game.statusMsg);
    }

    @Test
    void draggingTheCargoWindowSavesWhereItWasDropped() {
        TestUi player = new TestUi(game);
        game.inventoryOpen = true;
        float x = game.invX, y = game.invY;

        player.drag(x + 100f, y + 12f, x + 340f, y + 92f);

        assertEquals(Optional.of(new WindowRect(x + 240f, y + 80f, game.invW, game.invH)),
            PlayerSettings.load(PlayerSettings.FILE).windowLayout(UiWindow.SHIP_INVENTORY.key));
    }
}
