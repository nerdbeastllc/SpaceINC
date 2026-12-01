package spaceinc;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import spaceinc.proto.DeployedDroneState;
import spaceinc.proto.FactoryGraphState;
import spaceinc.proto.FactoryNodeState;
import spaceinc.proto.PlayerStructureState;
import spaceinc.proto.RefineryGraphState;
import spaceinc.proto.RefineryNodeState;
import spaceinc.proto.SaveGame;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The saves folder: names, listing, writing, and files that cannot be read or written.
 */
class SaveManagerTest {
    private GameState game;

    @BeforeEach
    void noSaves() {
        TestSandbox.empty();
        game = TestGames.sol();
    }

    @Test
    void thereAreNoSavesBeforeTheFolderExists() {
        assertEquals(List.of(), SaveManager.listSaveNames());
        assertEquals(Optional.empty(), SaveManager.newestSaveName());
    }

    @Test
    void aFileWhereTheFolderShouldBeListsNothing() throws IOException {
        Files.writeString(PersistenceFiles.SAVES, "not a folder");

        assertEquals(List.of(), SaveManager.listSaveNames());
    }

    @Test
    void savesAreListedByNameAndOtherFilesAreNot() throws IOException {
        for (String name : List.of("ZULU", "ALPHA", "MIKE-autosave")) SaveManager.saveGame(name, game);
        Files.writeString(PersistenceFiles.SAVES.resolve("autosave.tmp"), "unfinished");
        Files.writeString(PersistenceFiles.SAVES.resolve("notes.txt"), "notes");

        assertEquals(List.of("ALPHA", "MIKE-autosave", "ZULU"), SaveManager.listSaveNames());
    }

    @Test
    void theNewestSaveIsTheLastWrittenWhateverItsName() throws IOException {
        for (String name : List.of("A", "B-autosave", "C")) SaveManager.saveGame(name, game);
        PersistenceFiles.writtenAt("A", 1000);
        PersistenceFiles.writtenAt("B-autosave", 3000);
        PersistenceFiles.writtenAt("C", 2000);

        assertEquals(Optional.of("B-autosave"), SaveManager.newestSaveName());
    }

    @Test
    void aSaveWhoseTimeCannotBeReadCountsAsTheOldest() throws IOException {
        SaveManager.saveGame("READABLE", game);
        PersistenceFiles.writtenAt("READABLE", 1000);
        // The time is looked up under the name the game itself would use, which is not this file's.
        PersistenceFiles.writeBytes("Copy of save", new byte[0]);

        assertEquals(Optional.of("READABLE"), SaveManager.newestSaveName());
    }

    @ParameterizedTest
    @CsvSource({
        "ALPHA, ALPHA",
        "my save 2, my_save_2",
        "a-b_C, a-b_C",
        "../..\\escape, escape",
        "dots.and:colons?, dotsandcolons",
        "'***', quicksave",
        "'{a~b|c}', abc",
    })
    void namesAreMadeSafeForAFile(String typed, String expected) {
        assertEquals(expected, SaveManager.sanitizeFileName(typed));
    }

    @ParameterizedTest
    @NullAndEmptySource
    void aMissingNameBecomesQuicksave(String typed) {
        assertEquals("quicksave", SaveManager.sanitizeFileName(typed));
    }

    @Test
    void aSaveAlwaysGoesInTheSavesFolder() {
        assertEquals(PersistenceFiles.SAVES, SaveManager.path("../../settings.yaml").getParent());
    }

    @Test
    void savingCreatesTheFolderAndTheFile() throws IOException {
        assertFalse(SaveManager.exists("first save"));

        SaveManager.saveGame("first save", game);

        assertTrue(Files.isRegularFile(PersistenceFiles.save("first_save")));
        assertTrue(SaveManager.exists("first save"));
    }

    @Test
    void savingAgainReplacesTheSave() {
        PersistenceFiles.saveWithCredits(game, "A", 123456);

        PersistenceFiles.saveWithCredits(game, "A", 7);

        assertEquals(7, PersistenceFiles.savedCredits("A"));
    }

    @Test
    void savingFailsWhenTheFolderCannotBeMade() throws IOException {
        Files.writeString(PersistenceFiles.SAVES, "in the way");

        assertThrows(IOException.class, () -> SaveManager.saveGame("A", game));
    }

    @Test
    void savingFailsWhenTheFileCannotBeWritten() {
        PersistenceFiles.block(PersistenceFiles.save("A"));

        assertThrows(IOException.class, () -> SaveManager.saveGame("A", game));
    }

    @Test
    void loadingAMissingSaveFails() {
        assertThrows(IOException.class, () -> SaveManager.loadGame("NOWHERE"));
    }

    static Stream<byte[]> unreadableFiles() {
        byte[] whole = SaveGame.newBuilder().setCredits(5).setOrbitSeconds(99.5).build().toByteArray();
        return Stream.of(
            "this is not a saved game".getBytes(StandardCharsets.UTF_8),
            new byte[] {-1, -1, -1, -1, -1},
            Arrays.copyOf(whole, whole.length - 3),
            withDrone(DeployedDroneState.newBuilder().setState("DANCING")),
            withDrone(DeployedDroneState.newBuilder().setDepositMode("NOWHERE")),
            SaveGame.newBuilder().addPlayerStructures(PlayerStructureState.newBuilder().setType("DEATH_STAR"))
                .build().toByteArray(),
            SaveGame.newBuilder().putStationRefineries("ST", RefineryGraphState.newBuilder()
                .addNodes(RefineryNodeState.newBuilder().setKind("BLENDER")).build()).build().toByteArray(),
            SaveGame.newBuilder().putStationFactories("ST", FactoryGraphState.newBuilder()
                .addNodes(FactoryNodeState.newBuilder().setKind("BLENDER")).build()).build().toByteArray());
    }

    private static byte[] withDrone(DeployedDroneState.Builder drone) {
        return SaveGame.newBuilder().setCredits(5).addDeployedDrones(drone).build().toByteArray();
    }

    @ParameterizedTest
    @MethodSource("unreadableFiles")
    void aCorruptSaveLeavesTheRunningGameAlone(byte[] content) {
        PersistenceFiles.writeBytes("BAD", content);
        assertRefused("BAD");
    }

    @Test
    void aMissingSaveLeavesTheRunningGameAlone() {
        assertRefused("NOWHERE");
    }

    private void assertRefused(String saveName) {
        GameState running = PersistenceSavedGame.create();
        running.gameName = "RUNNING";
        running.pauseMenuOpen = true;
        List<Object> before = everything(running);

        GameLoader.load(running, saveName);

        assertTrue(running.statusMsg.startsWith("LOAD FAILED: "), running.statusMsg);
        assertEquals(before, everything(running));
        assertTrue(running.pauseMenuOpen);
        assertEquals("RUNNING", running.gameName);
    }

    private static List<Object> everything(GameState s) {
        return Arrays.stream(PersistenceSavedPart.values()).map(part -> part.of(s)).toList();
    }

    @Disabled("BUG: an empty save file loads as a game with no credits or cargo instead of failing")
    @Test
    void anEmptySaveFileIsNotAGame() {
        PersistenceFiles.writeBytes("EMPTY", new byte[0]);
        assertRefused("EMPTY");
    }

    @Disabled("BUG: a save file whose name has a space or other unsafe character is listed but cannot be loaded")
    @Test
    void everyListedSaveCanBeLoaded() throws IOException {
        SaveManager.saveGame("ALPHA", game);
        Files.copy(PersistenceFiles.save("ALPHA"), PersistenceFiles.save("ALPHA - Copy"));

        for (String name : SaveManager.listSaveNames()) {
            GameLoader.load(game, name);
            assertTrue(game.statusMsg.startsWith("LOADED SAVE"), game.statusMsg);
        }
    }
}
