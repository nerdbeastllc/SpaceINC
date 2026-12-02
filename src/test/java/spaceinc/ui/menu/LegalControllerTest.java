package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.game.PlayerSettings;
import spaceinc.testsupport.PersistenceFiles;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;

/**
 * The license screen, driven with the mouse and keyboard.
 */
class LegalControllerTest {
    private GameState game;
    private TestUi player;

    @BeforeEach
    void firstStart() {
        TestSandbox.empty();
        game = TestGames.sol();
        player = new TestUi(game);
    }

    private LegalLayout layout() {
        return LegalLayout.of(game);
    }

    private void ask() {
        LegalController.requireAcceptanceIfNeeded(game);
    }

    private int lastLineInView() {
        return LegalController.lines(game).size() - layout().visibleLines();
    }

    @Test
    void theAgreementIsPutUpUntilItIsAccepted() {
        ask();

        assertEquals(LegalState.Mode.ACCEPT, game.legal.mode);
        assertEquals(LegalState.Page.AGREEMENT, game.legal.page);
        assertTrue(game.isPaused());
    }

    @Test
    void anAcceptedAgreementIsNotAskedAgain() {
        game.settings.setAcceptedAgreement(LegalDocuments.agreementVersion());

        ask();

        assertFalse(game.legal.isOpen());
    }

    @Test
    void aNewerAgreementIsAskedAgain() {
        game.settings.setAcceptedAgreement(LegalDocuments.agreementVersion() - 1);

        ask();

        assertTrue(game.legal.isOpen());
    }

    @Test
    void acceptingClosesTheScreenAndIsRemembered() {
        ask();

        player.click(layout().acceptButton());

        assertFalse(game.legal.isOpen());
        assertFalse(player.quit);
        assertEquals(LegalDocuments.agreementVersion(),
            PlayerSettings.load(PlayerSettings.FILE).acceptedAgreement());
    }

    @Test
    void decliningClosesTheGameAndRecordsNothing() {
        ask();

        player.click(layout().declineButton());

        assertTrue(player.quit);
        assertEquals(0, game.settings.acceptedAgreement());
        assertFalse(Files.exists(PersistenceFiles.SETTINGS));
    }

    @ParameterizedTest
    @ValueSource(ints = {GLFW_KEY_ESCAPE, GLFW_KEY_ENTER, GLFW_KEY_I, GLFW_KEY_M, GLFW_KEY_C, GLFW_KEY_B})
    void noKeyGetsPastTheAgreement(int key) {
        ask();

        player.key(key);

        assertEquals(LegalState.Mode.ACCEPT, game.legal.mode);
        assertEquals(List.of(false, false, false, false, false),
            List.of(game.pauseMenuOpen, game.inventoryOpen, game.galaxyMapOpen, game.fleet.open,
                game.buildMenuOpen));
    }

    @Test
    void clickingElsewhereDoesNotGetPastTheAgreement() {
        ask();

        player.click(5f, 5f);
        // Where BACK is when the screen is opened from a menu: between the two choices.
        player.click(layout().backButton());

        assertEquals(LegalState.Mode.ACCEPT, game.legal.mode);
        assertFalse(player.quit);
    }

    @Test
    void theGameGoesOnIfTheAcceptanceCannotBeSaved() {
        PersistenceFiles.block(PersistenceFiles.SETTINGS);
        ask();

        player.click(layout().acceptButton());

        assertFalse(game.legal.isOpen());
        assertTrue(game.statusMsg.startsWith("COULD NOT SAVE SETTINGS: "), game.statusMsg);
    }

    @ParameterizedTest
    @EnumSource(LegalState.Page.class)
    void eachTabShowsItsDocumentFromTheTop(LegalState.Page page) {
        ask();
        game.legal.scroll = 4;

        player.click(layout().tab(page.ordinal()));

        assertEquals(page, game.legal.page);
        assertEquals(0, game.legal.scroll);
        assertEquals(LegalDocuments.wrap(LegalDocuments.text(page), layout().lineLength()),
            LegalController.lines(game));
    }

    @ParameterizedTest
    @CsvSource({"-1, 13", "-0.2, 13", "1, 7"})
    void theWheelScrollsThreeLinesAtATime(double wheel, int line) {
        ask();
        game.legal.scroll = 10;

        player.ui.handleScroll(wheel, 700f, 450f);

        assertEquals(line, game.legal.scroll);
    }

    @ParameterizedTest
    @CsvSource({"265, -1", "264, 1"})
    void theArrowKeysScrollALine(int key, int change) {
        ask();
        game.legal.scroll = 10;

        player.key(key);

        assertEquals(10 + change, game.legal.scroll);
    }

    @ParameterizedTest
    @CsvSource({"266, -1", "267, 1"})
    void thePageKeysScrollAlmostAScreen(int key, int direction) {
        ask();
        game.legal.scroll = 40;

        player.key(key);

        assertEquals(40 + direction * (layout().visibleLines() - 1), game.legal.scroll);
    }

    @Test
    void scrollingStopsAtBothEnds() {
        ask();

        player.key(GLFW_KEY_UP);
        assertEquals(0, game.legal.scroll);
        for (int i = 0; i < 200; i++) player.ui.handleScroll(-1, 700f, 450f);

        assertEquals(lastLineInView(), game.legal.scroll);
    }

    @Test
    void aShortDocumentDoesNotScroll() {
        ask();
        game.legal.show(LegalState.Page.AI_CONTENT);

        player.key(GLFW_KEY_PAGE_DOWN);

        assertEquals(0, game.legal.scroll);
    }

    @Test
    void aScrollPositionLeftBeyondTheEndIsBroughtBack() {
        ask();
        game.legal.scroll = 5000;

        assertEquals(20, LegalController.clampedScroll(game, 20 + layout().visibleLines()));
        game.legal.scroll = -3;
        assertEquals(0, LegalController.clampedScroll(game, 500));
    }

    private void openFromThePauseMenu() {
        player.key(GLFW_KEY_ESCAPE);
        player.click(PauseMenu.button(game, PauseMenu.Item.ABOUT));
    }

    @Test
    void backReturnsToTheMenu() {
        openFromThePauseMenu();

        player.click(layout().backButton());

        assertFalse(game.legal.isOpen());
        assertTrue(game.pauseMenuOpen);
    }

    @Test
    void escapeReturnsToTheMenu() {
        openFromThePauseMenu();

        player.key(GLFW_KEY_ESCAPE);

        assertFalse(game.legal.isOpen());
        assertTrue(game.pauseMenuOpen);
    }

    @Test
    void openedFromTheMenuThereIsNoAcceptOrDecline() {
        openFromThePauseMenu();
        WindowRect accept = layout().acceptButton();
        WindowRect decline = layout().declineButton();

        player.click(accept.x() + 4f, accept.y() + 4f);
        player.click(decline.x() + decline.width() - 4f, decline.y() + 4f);

        assertEquals(LegalState.Mode.ABOUT, game.legal.mode);
        assertFalse(player.quit);
        assertEquals(0, game.settings.acceptedAgreement());
    }
}
