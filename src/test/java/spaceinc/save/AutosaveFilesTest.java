package spaceinc.save;

import spaceinc.game.GameState;
import spaceinc.testsupport.PersistenceFiles;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AutosaveFilesTest {
    private GameState game;
    /** The date given to the latest autosave, so that each is clearly older than the next. */
    private long clock = 1000;

    @BeforeEach
    void noSaves() {
        TestSandbox.empty();
        game = TestGames.sol();
    }

    /** Autosaves the named game holding these credits, then dates it after the earlier ones. */
    private void autosave(String gameName, int credits) throws IOException {
        game.gameName = gameName;
        game.credits = credits;
        String written = AutosaveFiles.write(game);
        PersistenceFiles.writtenAt(written, clock++);
    }

    private static List<Integer> credits(String... names) {
        return java.util.Arrays.stream(names).map(PersistenceFiles::savedCredits).toList();
    }

    @ParameterizedTest
    @CsvSource({"A, 1, A-autosave", "A, 2, A-autosave-2", "My_Game, 5, My_Game-autosave-5"})
    void autosavesAreNamedAfterTheirGame(String gameName, int slot, String expected) {
        assertEquals(expected, AutosaveFiles.name(gameName, slot));
    }

    @ParameterizedTest
    @ValueSource(strings = {"A-autosave", "A-autosave-4", "SAVE_1-autosave", "a-b-autosave-2"})
    void theFilesItWritesAreRecognised(String name) {
        assertEquals(true, AutosaveFiles.isAutosave(name));
    }

    @ParameterizedTest
    @ValueSource(strings = {"A", "A-AUTOSAVE", "autosave", "-autosave", "A-autosave-10", "A-autosave-old"})
    void otherNamesAreThePlayersOwn(String name) {
        assertFalse(AutosaveFiles.isAutosave(name));
    }

    @ParameterizedTest
    @CsvSource({
        "ALPHA, ALPHA",
        "A-autosave, A",
        "A-autosave-5, A",
        "A-AUTOSAVE, A",
        "A-AutoSave-12, A",
        "A-autosave-autosave-2, A",
        "-autosave, -autosave",
        "autosave, autosave",
        "A-autosaved, A-autosaved",
    })
    void anAutosaveBelongsToTheGameItWasMadeFrom(String saveName, String gameName) {
        assertEquals(gameName, AutosaveFiles.gameNameOf(saveName));
    }

    @Test
    void theFirstNewGameIsNumberOne() {
        assertEquals("SAVE_1", AutosaveFiles.unusedGameName());
    }

    @ParameterizedTest
    @ValueSource(strings = {"SAVE_1", "SAVE_1-autosave", "SAVE_1-autosave-5"})
    void aNameWithASaveOrAutosaveIsNotUsedAgain(String taken) {
        PersistenceFiles.writeBytes(taken, new byte[0]);

        assertEquals("SAVE_2", AutosaveFiles.unusedGameName());
    }

    @Test
    void newGameNamesFillTheFirstGap() {
        PersistenceFiles.writeBytes("SAVE_1", new byte[0]);
        PersistenceFiles.writeBytes("SAVE_3", new byte[0]);

        assertEquals("SAVE_2", AutosaveFiles.unusedGameName());
    }

    @Test
    void writingGivesTheNameItSavedUnder() throws IOException {
        game.gameName = "TWO WORDS";

        assertEquals("TWO_WORDS-autosave", AutosaveFiles.write(game));
        assertEquals(List.of("TWO_WORDS-autosave"), SaveManager.listSaveNames());
        assertFalse(Files.exists(PersistenceFiles.SAVES.resolve("autosave.tmp")));
    }

    @Test
    void onlyTheNewestFiveAreKeptInOrder() throws IOException {
        for (int i = 1; i <= 8; i++) autosave("A", i);

        String[] names = {"A-autosave", "A-autosave-2", "A-autosave-3", "A-autosave-4", "A-autosave-5"};
        assertEquals(List.of(names), SaveManager.listSaveNames());
        assertEquals(List.of(8, 7, 6, 5, 4), credits(names));
    }

    @Test
    void theFiveAreCountedAcrossGames() throws IOException {
        for (int i = 1; i <= 5; i++) autosave("A", i);

        autosave("B", 6);
        autosave("B", 7);

        assertEquals(List.of("A-autosave", "A-autosave-2", "A-autosave-3", "B-autosave", "B-autosave-2"),
            SaveManager.listSaveNames());
        assertEquals(List.of(5, 7, 6), credits("A-autosave", "B-autosave", "B-autosave-2"));
    }

    @Test
    void thePlayersOwnSavesAreNeverMovedOrDeleted() throws IOException {
        List<String> own = List.of("A", "A-AUTOSAVE-OLD", "B", "C", "D", "E", "F");
        for (String name : own) PersistenceFiles.saveWithCredits(game, name, 77);
        for (String name : own) PersistenceFiles.writtenAt(name, 1);

        for (int i = 1; i <= 7; i++) autosave("A", i);

        assertEquals(own.size() + AutosaveFiles.KEPT, SaveManager.listSaveNames().size());
        assertEquals(own.stream().map(n -> 77).toList(), own.stream().map(PersistenceFiles::savedCredits).toList());
    }

    @Test
    void autosavesWrittenAtTheSameTimeDropTheOlderSlotFirst() throws IOException {
        for (int slot = 1; slot <= AutosaveFiles.KEPT; slot++) {
            String name = AutosaveFiles.name("A", slot);
            PersistenceFiles.writeBytes(name, new byte[0]);
            PersistenceFiles.writtenAt(name, 500);
        }

        autosave("B", 1);

        assertEquals(List.of("A-autosave", "A-autosave-2", "A-autosave-3", "A-autosave-4", "B-autosave"),
            SaveManager.listSaveNames());
    }

    @Test
    void rotationCopesWithMissingSlots() throws IOException {
        for (int i = 1; i <= 3; i++) autosave("A", i);
        TestSandbox.delete(PersistenceFiles.save("A-autosave"));
        TestSandbox.delete(PersistenceFiles.save("A-autosave-2"));

        autosave("A", 4);

        assertEquals(List.of("A-autosave", "A-autosave-4"), SaveManager.listSaveNames());
        assertEquals(List.of(4, 1), credits("A-autosave", "A-autosave-4"));
    }

    @Test
    void aFailedWriteLeavesTheEarlierAutosavesAsTheyWere() throws IOException {
        autosave("A", 1);
        autosave("A", 2);
        PersistenceFiles.block(PersistenceFiles.SAVES.resolve("autosave.tmp"));

        assertThrows(IOException.class, () -> autosave("A", 3));

        assertEquals(List.of("A-autosave", "A-autosave-2"), SaveManager.listSaveNames());
        assertEquals(List.of(2, 1), credits("A-autosave", "A-autosave-2"));
    }
}
