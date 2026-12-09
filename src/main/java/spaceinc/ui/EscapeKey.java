package spaceinc.ui;

import spaceinc.game.GameState;
import spaceinc.ui.fleet.FleetController;
import spaceinc.ui.menu.SaveMenu;

/**
 * Esc backs out of one thing at a time: a menu screen, a choice, a story window, placing a
 * structure, the refinery, the galaxy map, then the game's windows, and only then opens or
 * closes the pause menu. Windows do not keep an order on screen, so the ones usually opened
 * on top of others close first.
 */
final class EscapeKey {
    private EscapeKey() {}

    static void press(GameState s) {
        if (s.menuSubMode != null) SaveMenu.leave(s);
        else if (s.pauseMenuOpen) s.pauseMenuOpen = false;
        else if (!closesOneThing(s)) s.pauseMenuOpen = true;
    }

    /** @return true if something was open and is now closed */
    private static boolean closesOneThing(GameState s) {
        return closesAChoiceOrStoryWindow(s) || closesAMode(s) || closeAutomation(s) || closeTrading(s)
            || closePanels(s);
    }

    /** A fleet choice first, then the comms log or factions window. */
    private static boolean closesAChoiceOrStoryWindow(GameState s) {
        if (FleetController.cancelChoice(s)) return true;
        if (!s.storyWindows.anyOpen()) return false;
        s.storyWindows.closeAll();
        return true;
    }

    private static boolean closesAMode(GameState s) {
        if (s.placingStructureType != null) s.placingStructureType = null;
        else if (s.refineryOpen) {
            s.refineryOpen = false;
            s.wiringFromNodeId = 0;
        } else if (s.galaxyMapOpen) s.galaxyMapOpen = false;
        else return false;
        return true;
    }

    private static boolean closeAutomation(GameState s) {
        if (s.factoryOpen) {
            s.factoryOpen = false;
            s.factoryWiringFromNodeId = 0;
            s.draggingFactoryNodeId = 0;
            s.factoryDropdownNodeId = 0;
            return true;
        }
        if (s.materialsStructureId == null) return false;
        s.materialsStructureId = null;
        return true;
    }

    private static boolean closeTrading(GameState s) {
        if (s.marketMode != null) {
            s.marketMode = null;
            return true;
        }
        if (!s.stationHangarOpen) return false;
        s.stationHangarOpen = false;
        return true;
    }

    private static boolean closePanels(GameState s) {
        if (s.shipMenuOpen) s.shipMenuOpen = false;
        else if (s.buildMenuOpen) s.buildMenuOpen = false;
        else if (s.fittingOpen) s.fittingOpen = false;
        else if (s.inventoryOpen) s.inventoryOpen = false;
        else if (s.fleet.open) s.fleet.open = false;
        else return false;
        return true;
    }
}
