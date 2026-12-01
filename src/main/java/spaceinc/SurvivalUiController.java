package spaceinc;

/**
 * Clicks on the game over and rescue screens.
 */
final class SurvivalUiController {
    private SurvivalUiController() {}

    static void click(GameState s, float x, float y) {
        if (s.peril == Peril.STRANDED) {
            if (SurvivalLayout.contains(SurvivalLayout.rescueButton(s), x, y)) SurvivalController.rescue(s);
        } else if (s.peril == Peril.DEAD) {
            clickGameOver(s, x, y);
        }
    }

    private static void clickGameOver(GameState s, float x, float y) {
        if (SurvivalLayout.contains(SurvivalLayout.newGameButton(s), x, y)) {
            GameLoader.newGame(s);
            return;
        }
        if (SurvivalLayout.contains(SurvivalLayout.mainMenuButton(s), x, y)) {
            TitleMenu.open(s);
            return;
        }
        SurvivalLayout.saveList(s).clicked(s, x, y).ifPresent(name -> GameLoader.load(s, name));
    }
}
