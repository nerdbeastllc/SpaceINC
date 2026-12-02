package spaceinc.ui.inventory;

import spaceinc.game.GameState;
import spaceinc.items.EconomyItems;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.UiWindow;
import spaceinc.ui.WindowRect;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;

/**
 * A game with an empty ship, a station beside it and the cargo windows placed apart,
 * and where on screen each part of those windows is.
 */
final class EconomyCargoScene {
    static final WindowRect SHIP_AT = new WindowRect(40f, 180f, 456f, 356f);
    static final WindowRect HANGAR_AT = new WindowRect(560f, 180f, 456f, 356f);

    final GameState game = TestGames.sol();
    final TestUi mouse = new TestUi(game);
    final StarSystem.MarketStation station = game.starSystem.marketStations.get(0);
    final ShipInventory ship = game.ship.inventory;
    final ShipInventory hangar = game.getHangarFor(station);

    EconomyCargoScene() {
        ship.items.clear();
        UiWindow.SHIP_INVENTORY.apply(game, SHIP_AT);
        UiWindow.STATION_HANGAR.apply(game, HANGAR_AT);
    }

    static EconomyCargoScene shipOpen() {
        EconomyCargoScene scene = new EconomyCargoScene();
        scene.game.inventoryOpen = true;
        return scene;
    }

    /** Both windows open and the ship close enough to the station to move cargo. */
    static EconomyCargoScene docked() {
        EconomyCargoScene scene = new EconomyCargoScene();
        StorageWindow.showStation(scene.game, scene.station);
        scene.moveShipFromStation(10f);
        return scene;
    }

    void moveShipFromStation(float km) {
        game.ship.position.set(new Vector3f(station.position).add(0f, 0f, km));
    }

    ShipInventory.CargoItem inShip(String id, int count, int col, int row) {
        return EconomyItems.put(ship, id, count, col, row);
    }

    ShipInventory.CargoItem inHangar(String id, int count, int col, int row) {
        return EconomyItems.put(hangar, id, count, col, row);
    }

    /** The cell shown at this column and visible row of a cargo window. */
    WindowRect cell(UiWindow window, int col, int visibleRow) {
        WindowRect at = window.read(game);
        return new WindowRect(at.x() + 16f + col * 72f, at.y() + 72f + visibleRow * 72f, 64f, 64f);
    }

    WindowRect shipCell(int col, int row) {
        return cell(UiWindow.SHIP_INVENTORY, col, row);
    }

    WindowRect hangarCell(int col, int row) {
        return cell(UiWindow.STATION_HANGAR, col, row);
    }

    WindowRect closeButton(UiWindow window) {
        WindowRect at = window.read(game);
        return new WindowRect(at.x() + at.width() - 26f, at.y() + 4f, 20f, 20f);
    }

    WindowRect resizeCorner(UiWindow window) {
        WindowRect at = window.read(game);
        return new WindowRect(at.x() + at.width() - 18f, at.y() + at.height() - 18f, 18f, 18f);
    }

    /** A button in the bar along the bottom, placed by its distance from the right edge. */
    WindowRect footerButton(UiWindow window, float fromRight, float width) {
        WindowRect at = window.read(game);
        return new WindowRect(at.x() + at.width() - fromRight, at.y() + at.height() - 48f, width, 30f);
    }

    WindowRect sendToStationButton() {
        return footerButton(UiWindow.SHIP_INVENTORY, 146f, 126f);
    }

    WindowRect takeToShipButton() {
        return footerButton(UiWindow.STATION_HANGAR, 146f, 126f);
    }

    void drag(WindowRect from, WindowRect to) {
        mouse.drag(middleX(from), middleY(from), middleX(to), middleY(to));
    }

    /** Presses on an area while holding these modifier keys, without letting go. */
    void pressWith(WindowRect area, int mods) {
        mouse.ui.handleLeftButton(org.lwjgl.glfw.GLFW.GLFW_PRESS, mods, middleX(area), middleY(area));
    }

    void releaseOn(WindowRect area) {
        mouse.ui.handleMouseMove(middleX(area), middleY(area));
        mouse.release(middleX(area), middleY(area));
    }

    static float middleX(WindowRect area) {
        return area.x() + area.width() * 0.5f;
    }

    static float middleY(WindowRect area) {
        return area.y() + area.height() * 0.5f;
    }
}
