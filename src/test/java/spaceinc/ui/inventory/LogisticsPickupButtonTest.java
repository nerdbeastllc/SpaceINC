package spaceinc.ui.inventory;

import spaceinc.drones.logistics.LogisticsKit;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.testsupport.AutomationKit;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogisticsPickupButtonTest {
    private GameState game;

    @BeforeEach
    void openAHangar() {
        game = AutomationKit.game();
        StorageWindow.showStation(game, AutomationKit.market(game));
    }

    private boolean clickButton() {
        WindowRect at = LogisticsPickupButton.at(game);
        return LogisticsPickupButton.tryClick(game, AutomationKit.midX(at), AutomationKit.midY(at));
    }

    @Test
    void everyStorageAllowsPickupAtFirst() {
        assertTrue(LogisticsPickupButton.isAllowed(game));
    }

    @Test
    void clickingSwitchesPickupOffAndOnAgain() {
        String id = AutomationKit.market(game).id;

        assertTrue(clickButton());
        assertEquals(Set.of(id), game.logisticsPickupBlocked);
        assertEquals("ALLOW LOGISTICS PICKUP: OFF - " + StorageWindow.title(game), game.statusMsg);

        clickButton();
        assertTrue(game.logisticsPickupBlocked.isEmpty());
    }

    @Test
    void aStructuresStorageHasItsOwnSwitch() {
        PlayerStructure depot = LogisticsKit.depot(game, 30f, 0, 0);
        StorageWindow.showStructure(game, depot);

        clickButton();

        assertEquals(Set.of(depot.id), game.logisticsPickupBlocked);
    }

    @Test
    void clicksBesideTheButtonDoNothing() {
        WindowRect at = LogisticsPickupButton.at(game);

        assertFalse(LogisticsPickupButton.tryClick(game, at.x() - 5f, at.y()));
        assertTrue(game.logisticsPickupBlocked.isEmpty());
    }
}
