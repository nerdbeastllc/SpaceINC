package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.SurvivalLayout;
import spaceinc.ui.inventory.InventoryUiController;

import java.util.Optional;
import java.util.function.IntFunction;

/**
 * The scrolling list of saved games on the save, load and game over screens. The mouse
 * wheel moves it when there are more saves than rows.
 *
 * @param rows    saves shown at once
 * @param rowArea where the row at a position is, counted from 0 at the top
 */
public record SaveList(int rows, IntFunction<WindowRect> rowArea) {

    public int visibleRows(GameState s) {
        return Math.min(rows, s.availableSaves.size() - s.saveScroll);
    }

    /** The saved game shown in the row at this position. */
    public String nameInRow(GameState s, int position) {
        return s.availableSaves.get(s.saveScroll + position);
    }

    public WindowRect area(int position) {
        return rowArea.apply(position);
    }

    /** The saved game whose row is at this point, if there is one. */
    public Optional<String> clicked(GameState s, float x, float y) {
        for (int i = 0; i < visibleRows(s); i++) {
            WindowRect row = area(i);
            if (InventoryUiController.hitRect(x, y, row.x(), row.y(), row.width(), row.height())) {
                return Optional.of(nameInRow(s, i));
            }
        }
        return Optional.empty();
    }

    /** Which saves are in view, or nothing when they all are. */
    public String moreText(GameState s) {
        int total = s.availableSaves.size();
        if (total <= rows) return "";
        return "SCROLL FOR MORE: " + (s.saveScroll + 1) + "-" + (s.saveScroll + visibleRows(s)) + " OF " + total;
    }

    private void scroll(GameState s, double wheel) {
        int last = Math.max(0, s.availableSaves.size() - rows);
        s.saveScroll = Math.max(0, Math.min(last, s.saveScroll - (int) Math.signum(wheel)));
    }

    /** Moves the list on screen, if there is one; returns true if it took the mouse wheel. */
    public static boolean scrollShown(GameState s, double wheel) {
        Optional<SaveList> shown = onScreen(s);
        shown.ifPresent(list -> list.scroll(s, wheel));
        return shown.isPresent();
    }

    private static Optional<SaveList> onScreen(GameState s) {
        if (s.peril == Peril.DEAD) return Optional.of(SurvivalLayout.saveList(s));
        if (!s.pauseMenuOpen && !s.atTitle) return Optional.empty();
        if (SaveMenu.MODE.equals(s.menuSubMode)) return Optional.of(SaveMenu.list(s));
        if (LoadMenu.MODE.equals(s.menuSubMode)) return Optional.of(LoadMenu.list(s));
        return Optional.empty();
    }
}
