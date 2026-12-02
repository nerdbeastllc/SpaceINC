package spaceinc.ui.inventory;

import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.EconomyItems;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.UiWindow;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class InventorySortButtonTest {
    private GameState game;
    private ShipInventory hold;
    private ShipInventory.CargoItem first;
    private ShipInventory.CargoItem second;

    @BeforeEach
    void twoStacksOfIron() {
        game = TestGames.sol();
        hold = game.ship.inventory;
        hold.items.clear();
        first = EconomyItems.put(hold, "EL_FE", 2, 3, 3);
        second = EconomyItems.put(hold, "EL_FE", 3, 4, 4);
    }

    @Test
    void sitsInTheTitleBarOfTheShipWindowLeftOfRecallAll() {
        UiWindow.SHIP_INVENTORY.apply(game, new WindowRect(100f, 50f, 456f, 356f));

        assertEquals(new WindowRect(354f, 54f, 60f, 20f), InventorySortButton.onShipWindow(game));
    }

    @Test
    void sitsInTheTitleBarOfTheHangarWindowLeftOfItsCloseButton() {
        UiWindow.STATION_HANGAR.apply(game, new WindowRect(600f, 80f, 500f, 356f));

        assertEquals(new WindowRect(1006f, 84f, 60f, 20f), InventorySortButton.onHangarWindow(game));
    }

    @ParameterizedTest
    @CsvSource({"10, 20, true", "70, 40, true", "40, 30, true",
        "9.9, 30, false", "70.1, 30, false", "40, 19.9, false", "40, 40.1, false"})
    void isHitOnlyWithinItsArea(float x, float y, boolean hit) {
        assertEquals(hit, InventorySortButton.isHit(new WindowRect(10f, 20f, 60f, 20f), x, y));
    }

    @Test
    void sortingTidiesTheHoldAndSaysSo() {
        InventorySortButton.sort(game, hold);

        assertEquals(List.of("EL_FE x5 @0,0"), EconomyItems.layout(hold));
        assertEquals("SORTED CARGO", game.statusMsg);
    }

    @Test
    void sortingClosesTheInfoPanelOfAStackThatWasJoinedAway() {
        game.selectedTarget = TargetInfo.forCargoItem(second, game.ship);

        InventorySortButton.sort(game, hold);

        assertNull(game.selectedTarget);
    }

    @Test
    void sortingKeepsTheInfoPanelOfAStackThatRemains() {
        TargetInfo panel = TargetInfo.forCargoItem(first, game.ship);
        game.selectedTarget = panel;

        InventorySortButton.sort(game, hold);

        assertSame(panel, game.selectedTarget);
    }

    @Test
    void sortingKeepsAnInfoPanelThatIsNotAboutCargo() {
        TargetInfo panel = TargetInfo.forPlayerShip(game.ship);
        game.selectedTarget = panel;

        InventorySortButton.sort(game, hold);

        assertSame(panel, game.selectedTarget);
    }
}
