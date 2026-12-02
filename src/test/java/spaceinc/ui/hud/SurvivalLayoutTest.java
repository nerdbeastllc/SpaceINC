package spaceinc.ui.hud;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.WindowRect;
import spaceinc.ui.menu.SaveList;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SurvivalLayoutTest {
    private GameState game;

    @BeforeEach
    void sol() {
        game = TestGames.sol();
    }

    private static boolean holds(WindowRect outer, WindowRect inner) {
        return inner.x() >= outer.x() && inner.y() >= outer.y()
            && inner.x() + inner.width() <= outer.x() + outer.width()
            && inner.y() + inner.height() <= outer.y() + outer.height();
    }

    /** Everything that can be clicked on the game over screen, from the top down. */
    private List<WindowRect> deadButtons() {
        List<WindowRect> buttons = new ArrayList<>();
        SaveList list = SurvivalLayout.saveList(game);
        for (int i = 0; i < list.rows(); i++) buttons.add(list.area(i));
        buttons.add(SurvivalLayout.newGameButton(game));
        buttons.add(SurvivalLayout.mainMenuButton(game));
        return buttons;
    }

    @ParameterizedTest
    @CsvSource({"1440, 900", "1000, 700", "2560, 1440"})
    void thePanelsStayCentred(int width, int height) {
        game.resizeWindow(width, height);

        for (WindowRect panel : List.of(SurvivalLayout.deadPanel(game), SurvivalLayout.strandedPanel(game))) {
            assertEquals(width * 0.5f, panel.x() + panel.width() * 0.5f, 0.001f);
            assertEquals(height * 0.5f, panel.y() + panel.height() * 0.5f, 0.001f);
        }
    }

    @Test
    void sixSavesAreListed() {
        assertEquals(6, SurvivalLayout.saveList(game).rows());
    }

    @Test
    void theGameOverButtonsSitInThePanelWithoutOverlapping() {
        List<WindowRect> buttons = deadButtons();

        for (int i = 0; i < buttons.size(); i++) {
            assertTrue(holds(SurvivalLayout.deadPanel(game), buttons.get(i)), "button " + i);
            if (i == 0) continue;
            WindowRect above = buttons.get(i - 1);
            assertTrue(above.y() + above.height() < buttons.get(i).y(), "button " + i + " overlaps");
        }
    }

    @Test
    void theRescueButtonSitsInItsPanel() {
        assertTrue(holds(SurvivalLayout.strandedPanel(game), SurvivalLayout.rescueButton(game)));
    }

    @ParameterizedTest
    @CsvSource({"10, 20, true", "110, 70, true", "60, 45, true", "9, 45, false", "111, 45, false",
        "60, 19, false", "60, 71, false"})
    void anAreaContainsItsEdgesAndNothingBeyond(float x, float y, boolean inside) {
        assertEquals(inside, SurvivalLayout.contains(new WindowRect(10f, 20f, 100f, 50f), x, y));
    }
}
