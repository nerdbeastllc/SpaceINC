package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegalLayoutTest {
    private GameState game;

    @BeforeEach
    void newGame() {
        game = TestGames.sol();
    }

    private LegalLayout at(int width, int height) {
        game.resizeWindow(width, height);
        return LegalLayout.of(game);
    }

    @ParameterizedTest
    @CsvSource({"640, 480, 600, 440", "800, 600, 760, 560", "1440, 900, 900, 760", "2560, 1440, 900, 760"})
    void thePanelIsCentredAndFitsTheWindow(int width, int height, float panelWidth, float panelHeight) {
        LegalLayout layout = at(width, height);

        assertEquals(new LegalLayout((width - panelWidth) * 0.5f, (height - panelHeight) * 0.5f,
            panelWidth, panelHeight), layout);
    }

    @ParameterizedTest
    @CsvSource({"640, 480", "800, 600", "1440, 900", "2560, 1440"})
    void theTabsAndButtonsAreInsideThePanel(int width, int height) {
        LegalLayout layout = at(width, height);
        List<WindowRect> parts = List.of(layout.tab(0), layout.tab(1), layout.tab(2), layout.acceptButton(),
            layout.declineButton(), layout.backButton(), layout.scrollTrack());

        parts.forEach(part -> assertTrue(isInside(part, layout), part.toString()));
    }

    private static boolean isInside(WindowRect part, LegalLayout panel) {
        return part.x() >= panel.x() && part.y() >= panel.y()
            && part.x() + part.width() <= panel.x() + panel.width() + 0.01f
            && part.y() + part.height() <= panel.y() + panel.height() + 0.01f;
    }

    @ParameterizedTest
    @CsvSource({"640, 480", "1440, 900"})
    void tabsAndChoicesDoNotOverlap(int width, int height) {
        LegalLayout layout = at(width, height);

        assertTrue(layout.tab(0).overlap(layout.tab(1)).width() < 0f);
        assertTrue(layout.tab(1).overlap(layout.tab(2)).width() < 0f);
        assertTrue(layout.acceptButton().overlap(layout.declineButton()).width() < 0f);
    }

    @ParameterizedTest
    @CsvSource({"640, 480", "800, 600", "1440, 900"})
    void theTextStopsAboveTheNoteAndButtons(int width, int height) {
        LegalLayout layout = at(width, height);

        float textBottom = layout.textTop() + layout.visibleLines() * LegalLayout.LINE_HEIGHT;

        assertTrue(textBottom <= layout.scrollNoteY());
        assertTrue(layout.scrollNoteY() < layout.acceptButton().y());
        assertEquals(textBottom - layout.textTop(), layout.scrollTrack().height());
    }

    @ParameterizedTest
    @CsvSource({"640, 480", "1440, 900"})
    void aLineOfTextFitsBesideTheScrollBar(int width, int height) {
        LegalLayout layout = at(width, height);

        float textRight = layout.x() + LegalLayout.MARGIN + layout.lineLength() * 6f * LegalLayout.TEXT;

        assertTrue(textRight <= layout.scrollTrack().x());
    }

    @Test
    void aTinyWindowStillShowsALineOfAtLeastACharacter() {
        LegalLayout layout = at(50, 50);

        assertEquals(List.of(1, 1), List.of(layout.visibleLines(), layout.lineLength()));
    }
}
