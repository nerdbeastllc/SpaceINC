package spaceinc.save;

import spaceinc.game.GameLoader;
import spaceinc.game.GameMode;
import spaceinc.game.GameState;
import spaceinc.proto.SaveGame;
import spaceinc.testsupport.PersistenceFiles;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The game mode, chosen on NEW GAME, kept by the save; a save made before modes is STORY. */
class GameModeSavesTest {
    @BeforeEach
    void noSaves() {
        TestSandbox.empty();
    }

    @ParameterizedTest
    @EnumSource(GameMode.class)
    void theModeComesBackFromASave(GameMode mode) throws IOException {
        GameState s = TestGames.sol();
        GameLoader.newGame(s, mode);
        SaveManager.saveGame("MODE", s);

        GameState back = TestGames.sol();
        GameLoader.load(back, "MODE");

        assertEquals(mode, back.mode);
    }

    @Test
    void aSaveFromBeforeModesIsStory() throws IOException {
        PersistenceFiles.writeProto("OLD", SaveGame.newBuilder().setCurrentSystemId("SOL").build());

        assertEquals(GameMode.STORY, SaveManager.loadGame("OLD").mode);
    }

    @Test
    void aNewGameAfterTheLastKeepsItsMode() {
        GameState s = TestGames.sol();
        GameLoader.newGame(s, GameMode.FREE_PLAY);

        GameLoader.newGame(s);

        assertEquals(GameMode.FREE_PLAY, s.mode);
    }

    @Test
    void anUnknownModeIsStory() {
        assertEquals(GameMode.STORY, GameMode.named(""));
        assertEquals(GameMode.STORY, GameMode.named("SANDBOX"));
        assertEquals(GameMode.FREE_PLAY, GameMode.named("FREE_PLAY"));
    }
}
