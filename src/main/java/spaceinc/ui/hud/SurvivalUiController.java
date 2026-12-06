package spaceinc.ui.hud;

import spaceinc.game.GameLoader;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.ship.DisabledShip;
import spaceinc.ship.SurvivalController;
import spaceinc.ui.menu.TitleMenu;

/**
 * Clicks on the game over and rescue screens.
 */
public final class SurvivalUiController {
    private SurvivalUiController() {}

    public static void click(GameState s, float x, float y) {
        boolean onButton = SurvivalLayout.contains(SurvivalLayout.rescueButton(s), x, y);
        if (s.peril == Peril.STRANDED) {
            if (onButton) SurvivalController.rescue(s);
        } else if (s.peril == Peril.DISABLED) {
            if (onButton) DisabledShip.tow(s);
        } else if (s.peril == Peril.DEAD) {
            clickGameOver(s, x, y);
        }
    }

    private static void clickGameOver(GameState s, float x, float y) {
        if (SurvivalLayout.contains(SurvivalLayout.newGameButton(s), x, y)) {
            GameLoader.newGame(s, s.mode, true);
            return;
        }
        if (SurvivalLayout.contains(SurvivalLayout.mainMenuButton(s), x, y)) {
            TitleMenu.open(s);
            return;
        }
        SurvivalLayout.saveList(s).clicked(s, x, y).ifPresent(name -> GameLoader.load(s, name));
    }
}
