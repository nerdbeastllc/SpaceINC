package spaceinc.save;

import spaceinc.game.GameLoader;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.PersistenceFiles;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutosaveTest {
    private static final String AUTOSAVE = "GAME-autosave";

    private GameState game;
    private Autosave autosave;

    @BeforeEach
    void newGame() {
        TestSandbox.empty();
        game = TestGames.sol();
        game.gameName = "GAME";
        autosave = game.autosave;
    }

    private void playPastTheInterval() {
        autosave.update(game, Autosave.INTERVAL_SECONDS + 1f);
    }

    private static List<String> saves() {
        return SaveManager.listSaveNames();
    }

    @Test
    void savesOnlyOnceFiveMinutesHavePassed() {
        autosave.update(game, 200f);
        autosave.update(game, 99f);
        assertEquals(List.of(), saves());

        autosave.update(game, 1f);

        assertEquals(List.of(AUTOSAVE), saves());
        assertEquals("AUTOSAVED: GAME-autosave.PB", game.statusMsg);
    }

    @Test
    void waitsAFullIntervalBeforeSavingAgain() {
        playPastTheInterval();

        autosave.update(game, 299f);
        assertEquals(List.of(AUTOSAVE), saves());
        autosave.update(game, 1f);

        assertEquals(List.of(AUTOSAVE, "GAME-autosave-2"), saves());
    }

    @Test
    void restartingStartsTheWaitAgain() {
        autosave.update(game, 299f);

        autosave.restart();
        autosave.update(game, 299f);

        assertEquals(List.of(), saves());
    }

    @ParameterizedTest
    @EnumSource(value = Peril.class, names = {"DEAD", "STRANDED"})
    void aShipInTroubleIsNotSavedUntilItIsOutOfIt(Peril peril) {
        game.peril = peril;
        playPastTheInterval();
        assertEquals(List.of(), saves());

        game.peril = Peril.NONE;
        autosave.update(game, 0.05f);

        assertEquals(List.of(AUTOSAVE), saves());
    }

    /** Picks up part of the first stack that can be split, as the player would. */
    private ShipInventory.CargoItem dragPartOfAStack() {
        ShipInventory.CargoItem stack = game.ship.inventory.items.stream()
            .filter(i -> i.stackable && i.count > 1).findFirst().orElseThrow();
        game.draggingItem = game.ship.inventory.detachSplit(stack, 3);
        game.splitSourceItem = stack;
        game.draggingFromInventory = game.ship.inventory;
        return stack;
    }

    @Test
    void waitsWhilePartOfAStackIsBeingDragged() {
        ShipInventory.CargoItem stack = dragPartOfAStack();
        playPastTheInterval();
        assertEquals(List.of(), saves());

        stack.count += game.draggingItem.count;
        game.splitSourceItem = null;
        autosave.update(game, 0.05f);

        assertEquals(List.of(AUTOSAVE), saves());
    }

    @Test
    void aFailureIsReportedAndNotRetriedEveryFrame() {
        PersistenceFiles.block(PersistenceFiles.SAVES.resolve("autosave.tmp"));
        playPastTheInterval();
        assertTrue(game.statusMsg.startsWith("AUTOSAVE FAILED: "), game.statusMsg);

        game.statusMsg = "";
        autosave.update(game, 1f);

        assertEquals("", game.statusMsg);
        assertEquals(List.of(), saves());
    }

    @Test
    void leavingAGameSavesItAndStartsTheWaitAgain() {
        autosave.update(game, 200f);

        assertTrue(autosave.leave(game));
        autosave.update(game, 200f);

        assertEquals(List.of(AUTOSAVE), saves());
    }

    @Test
    void thereIsNothingToSaveAtTheMainMenu() {
        game.atTitle = true;

        assertTrue(autosave.leave(game));
        assertEquals(List.of(), saves());
    }

    @ParameterizedTest
    @EnumSource(value = Peril.class, names = {"DEAD", "STRANDED"})
    void leavingALostShipSavesNothing(Peril peril) {
        game.peril = peril;

        assertTrue(autosave.leave(game));
        assertEquals(List.of(), saves());
    }

    @Test
    void leavingPutsADraggedSplitBackBeforeSaving() {
        int before = TestGames.count(game.ship.inventory, "EL_H");
        ShipInventory.CargoItem stack = dragPartOfAStack();

        assertTrue(autosave.leave(game));

        assertEquals(before, TestGames.count(game.ship.inventory, stack.id));
        assertNull(game.draggingItem);
        assertNull(game.splitSourceItem);
        assertNull(game.draggingFromInventory);
        GameLoader.load(game, AUTOSAVE);
        assertEquals(before, TestGames.count(game.ship.inventory, "EL_H"));
    }

    @Test
    void leavingSaysWhenTheGameCouldNotBeSaved() {
        PersistenceFiles.block(PersistenceFiles.SAVES.resolve("autosave.tmp"));

        assertFalse(autosave.leave(game));
        assertTrue(game.statusMsg.startsWith("AUTOSAVE FAILED: "), game.statusMsg);
    }
}
