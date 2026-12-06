package spaceinc.ui.story;

import spaceinc.game.GameLoader;
import spaceinc.game.GameMode;
import spaceinc.game.GameState;
import spaceinc.game.Simulation;
import spaceinc.save.SaveManager;
import spaceinc.ship.ShipTanks;
import spaceinc.story.Prologue;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.menu.ModeMenu;
import spaceinc.ui.menu.TitleMenu;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;

/** The prologue at the start of a STORY game: it pauses the game, moves on, skips, and can be seen again. */
class PrologueCardTest {
    private static final String LOT_7 = "vo_okafor_prologue_lot7_01";
    private static final String GREETING = "vo_ledger_new_game_";

    private GameState game;
    private TestUi player;

    @BeforeEach
    void title() {
        TestSandbox.empty();
        game = TestGames.sol();
        player = new TestUi(game);
        TitleMenu.open(game);
    }

    private void start(GameMode mode) {
        player.click(TitleMenu.button(game, TitleMenu.Item.NEW_GAME));
        player.click(ModeMenu.button(game, mode));
    }

    private void run(int frames) {
        for (int i = 0; i < frames; i++) Simulation.frame(game, k -> false, 0.05f);
    }

    /** Lets every waiting comms line have its turn on the card. */
    private void hearEverything() {
        run(2000);
    }

    private long greetings() {
        return game.story.log.newestFirst().stream().filter(m -> m.resource().contains(GREETING)).count();
    }

    private boolean heard(String file) {
        return game.story.log.newestFirst().stream().anyMatch(m -> m.resource().contains(file));
    }

    @Test
    void aStoryGameOpensOnTheFirstCardWithOkaforSpeaking() {
        start(GameMode.STORY);

        assertEquals(0, game.storyWindows.prologueCard);
        assertTrue(game.isPaused());
        assertTrue(game.story.comms.showing().resource().contains(LOT_7));
    }

    @Test
    void noOxygenIsUsedWhileThePrologueShows() {
        start(GameMode.STORY);
        double oxygen = game.ship.tanks.level(ShipTanks.Tank.OXYGEN);

        run(400);

        assertEquals(oxygen, game.ship.tanks.level(ShipTanks.Tank.OXYGEN));
        assertEquals(0.0, game.playClock.seconds());
        assertEquals(0, game.storyWindows.prologueCard);
    }

    @Test
    void goOnThenStartPlaysBothCardsAndLedgerGreetsOnce() {
        start(GameMode.STORY);

        player.click(PrologueCard.button(game, "GO ON"));
        assertEquals(1, game.storyWindows.prologueCard);
        assertTrue(game.story.comms.showing().resource().contains(GREETING + "01"));
        assertNull(PrologueCard.button(game, "SKIP"));
        player.click(PrologueCard.button(game, "START"));

        assertFalse(PrologueCard.isOpen(game));
        assertFalse(game.isPaused());
        hearEverything();
        assertEquals(1, greetings());
    }

    @Test
    void skipClosesThePrologueAndLedgerStillGreets() {
        start(GameMode.STORY);

        player.click(PrologueCard.button(game, "SKIP"));

        assertFalse(PrologueCard.isOpen(game));
        assertFalse(game.isPaused());
        hearEverything();
        assertTrue(heard(LOT_7));
        assertEquals(1, greetings());
    }

    @Test
    void escapeSkipsThePrologue() {
        start(GameMode.STORY);
        player.click(PrologueCard.button(game, "GO ON"));

        player.ui.handleKeyPress(GLFW_KEY_ESCAPE, 0);

        assertFalse(PrologueCard.isOpen(game));
        assertFalse(game.pauseMenuOpen);
        hearEverything();
        assertEquals(1, greetings());
    }

    @Test
    void otherKeysAndClicksOffTheCardDoNothing() {
        start(GameMode.STORY);

        player.ui.handleKeyPress(GLFW_KEY_M, 0);
        player.ui.handleKeyPress(GLFW_KEY_I, 0);
        player.click(4f, 4f);

        assertEquals(0, game.storyWindows.prologueCard);
        assertFalse(game.galaxyMapOpen);
        assertFalse(game.storyWindows.logOpen);
    }

    @Test
    void theReplayPausesAgainAndSkippingItGreetsNobody() {
        start(GameMode.STORY);
        player.click(PrologueCard.button(game, "SKIP"));
        hearEverything();

        Prologue.replay(game);
        assertEquals(0, game.storyWindows.prologueCard);
        assertTrue(game.isPaused());
        player.click(PrologueCard.button(game, "SKIP"));

        hearEverything();
        assertEquals(1, greetings());
    }

    @Test
    void freePlayHasNoPrologue() {
        start(GameMode.FREE_PLAY);

        assertFalse(PrologueCard.isOpen(game));
        assertFalse(game.isPaused());
    }

    @Test
    void aLoadedGameHasNoPrologue() throws IOException {
        GameLoader.newGame(game, GameMode.STORY);
        SaveManager.saveGame("OLD", game);

        GameState back = TestGames.sol();
        GameLoader.load(back, "OLD");

        assertFalse(PrologueCard.isOpen(back));
        assertFalse(back.isPaused());
    }
}
