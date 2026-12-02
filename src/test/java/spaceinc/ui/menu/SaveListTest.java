package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaveListTest {
    private static final SaveList THREE_ROWS =
        new SaveList(3, position -> new WindowRect(100f, 100f + position * 40f, 200f, 30f));

    private GameState game;

    @BeforeEach
    void newGame() {
        TestSandbox.empty();
        game = TestGames.sol();
    }

    private void haveSaves(int count) {
        game.availableSaves = IntStream.range(0, count).mapToObj(i -> "S" + i).toList();
    }

    @ParameterizedTest
    @CsvSource({"0, 0, 0, ''", "2, 0, 2, ''", "3, 0, 3, ''",
        "8, 0, 3, SCROLL FOR MORE: 1-3 OF 8", "8, 5, 3, SCROLL FOR MORE: 6-8 OF 8"})
    void showsAsManySavesAsFit(int saves, int scroll, int visible, String note) {
        haveSaves(saves);
        game.saveScroll = scroll;

        assertEquals(visible, THREE_ROWS.visibleRows(game));
        assertEquals(note, THREE_ROWS.moreText(game));
    }

    @Test
    void clickingARowPicksTheSaveShownThere() {
        haveSaves(8);
        game.saveScroll = 4;

        assertEquals(Optional.of("S5"), THREE_ROWS.clicked(game, 150f, 155f));
    }

    @ParameterizedTest
    @CsvSource({"99, 115", "301, 115", "150, 135", "150, 195"})
    void clickingBesideTheRowsPicksNothing(float x, float y) {
        haveSaves(2);

        assertEquals(Optional.empty(), THREE_ROWS.clicked(game, x, y));
    }

    private record Screen(String name, Consumer<GameState> show, int rows) {}

    static Stream<Screen> screensWithAList() {
        return Stream.of(
            new Screen("pause save", s -> showOnPauseMenu(s, SaveMenu.MODE), 5),
            new Screen("pause load", s -> showOnPauseMenu(s, LoadMenu.MODE), 6),
            new Screen("title load", s -> {
                s.atTitle = true;
                s.menuSubMode = LoadMenu.MODE;
            }, 6),
            new Screen("game over", s -> s.peril = Peril.DEAD, 6));
    }

    private static void showOnPauseMenu(GameState s, String mode) {
        s.pauseMenuOpen = true;
        s.menuSubMode = mode;
    }

    @ParameterizedTest
    @MethodSource("screensWithAList")
    void theWheelScrollsTheListOnScreenBetweenItsEnds(Screen screen) {
        haveSaves(20);
        screen.show().accept(game);

        assertTrue(SaveList.scrollShown(game, 1.0));
        assertEquals(0, game.saveScroll);
        SaveList.scrollShown(game, -2.5);
        SaveList.scrollShown(game, -1.0);
        assertEquals(2, game.saveScroll);
        for (int i = 0; i < 30; i++) SaveList.scrollShown(game, -1.0);
        assertEquals(20 - screen.rows(), game.saveScroll);
        SaveList.scrollShown(game, 1.0);
        assertEquals(19 - screen.rows(), game.saveScroll);
    }

    @Test
    void aShortListDoesNotScroll() {
        haveSaves(2);
        showOnPauseMenu(game, LoadMenu.MODE);

        SaveList.scrollShown(game, -1.0);

        assertEquals(0, game.saveScroll);
    }

    static Stream<Consumer<GameState>> screensWithoutAList() {
        return Stream.of(
            s -> { },
            s -> s.menuSubMode = LoadMenu.MODE,
            s -> s.pauseMenuOpen = true,
            s -> showOnPauseMenu(s, SettingsMenu.MODE),
            s -> s.atTitle = true,
            s -> s.peril = Peril.STRANDED);
    }

    @ParameterizedTest
    @MethodSource("screensWithoutAList")
    void theWheelIsLeftForOtherThingsWithoutAList(Consumer<GameState> show) {
        game.availableSaves = List.of("A", "B", "C", "D", "E", "F", "G", "H", "I");
        show.accept(game);

        assertFalse(SaveList.scrollShown(game, -1.0));
        assertEquals(0, game.saveScroll);
    }
}
