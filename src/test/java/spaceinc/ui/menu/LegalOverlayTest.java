package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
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
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The license and notices screen as drawn. */
@GraphicsTest
class LegalOverlayTest {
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
    void openAgreement() {
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        ui = new TestUi(game);
        game.legal.open(LegalState.Mode.ACCEPT);
    }

    /** The lines of the document now on screen. */
    private List<String> body() {
        LegalLayout at = LegalLayout.of(game);
        return hud.show(game).labels.stream()
            .filter(l -> l.scale() == LegalLayout.TEXT && l.x() == at.x() + LegalLayout.MARGIN)
            .filter(l -> l.y() >= at.textTop() && l.y() < at.textTop() + at.visibleLines() * 18f)
            .map(ScreenHud.Label::text).toList();
    }

    @ParameterizedTest
    @EnumSource(LegalState.Page.class)
    void aTabClickedShowsItsDocumentUnderTheAiStatement(LegalState.Page page) {
        hud.click(ui, page.label);

        List<String> lines = LegalController.lines(game);
        int shown = Math.min(lines.size(), LegalLayout.of(game).visibleLines());
        assertEquals(page, game.legal.page);
        assertEquals(lines.subList(0, shown), body());
        assertTrue(hud.says(LegalDocuments.wrap(LegalDocuments.aiSummary(), 108).get(0).substring(0, 30)));
        assertTrue(hud.says(LegalDocuments.COPYRIGHT));
    }

    @Test
    void scrollingMovesTheTextAndSaysWhichLinesAreShown() {
        int visible = LegalLayout.of(game).visibleLines();
        int total = LegalController.lines(game).size();
        ui.ui.handleScroll(-2, 10f, 10f);

        assertEquals(LegalController.lines(game).subList(3, 3 + visible), body());
        assertTrue(hud.says("SCROLL FOR MORE: LINES 4-" + (3 + visible) + " OF " + total));
    }

    @Test
    void theScrollbarThumbReachesTheBottomWithTheText() {
        game.legal.scroll = 100_000;
        WindowRect track = LegalLayout.of(game).scrollTrack();

        hud.show(game);

        WindowRect thumb = hud.fills.stream()
            .filter(f -> f.area().x() == track.x() && f.color() == HudOverlay.CYAN)
            .findFirst().orElseThrow().area();
        assertEquals(track.y() + track.height(), thumb.y() + thumb.height(), 0.01f);
        assertTrue(thumb.height() < track.height());
    }

    @Test
    void aDocumentThatFitsHasNoScrollbar() {
        Graphics.resize(game, 1440, 900);
        game.legal.show(LegalState.Page.AI_CONTENT);
        List<String> lines = LegalController.lines(game);

        hud.show(game);

        assertEquals(lines.size() > LegalLayout.of(game).visibleLines(), hud.says("SCROLL FOR MORE"));
    }

    @ParameterizedTest
    @CsvSource({ "640, 480", "1000, 700", "1440, 900" })
    void everythingStaysInsideThePanelAtAnySize(int width, int height) {
        Graphics.resize(game, width, height);
        LegalLayout at = LegalLayout.of(game);

        for (ScreenHud.Label label : hud.show(game).labels) {
            assertTrue(label.x() >= at.x() && label.x() + label.area().width() <= at.x() + at.width() + 0.5f,
                label.text());
            assertTrue(label.y() >= at.y() && label.y() + label.area().height() <= at.y() + at.height(),
                label.text());
        }
    }

    @Test
    void firstTimeTheAgreementMustBeAcceptedOrDeclined() {
        hud.show(game);

        assertTrue(hud.says("I ACCEPT"));
        assertFalse(hud.says("BACK"));
        hud.click(ui, "DECLINE AND QUIT");
        assertTrue(ui.quit);
        hud.click(ui, "I ACCEPT");

        assertFalse(game.legal.isOpen());
    }

    @Test
    void openedFromAMenuItOnlyOffersTheWayBack() {
        game.legal.open(LegalState.Mode.ABOUT);

        assertFalse(hud.show(game).texts().contains("I ACCEPT"));
        hud.click(ui, "BACK");

        assertFalse(game.legal.isOpen());
    }
}
