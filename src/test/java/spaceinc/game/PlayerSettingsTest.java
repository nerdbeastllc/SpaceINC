package spaceinc.game;

import spaceinc.testsupport.PersistenceFiles;
import spaceinc.testsupport.TestSandbox;
import spaceinc.ui.GameWindowPlacement;
import spaceinc.ui.UiWindow;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerSettingsTest {
    private static final Path FILE = PersistenceFiles.SETTINGS;

    @BeforeEach
    void noSettings() {
        TestSandbox.empty();
    }

    private static PlayerSettings load() {
        return PlayerSettings.load(FILE);
    }

    private static PlayerSettings loadText(String yaml) throws IOException {
        Files.writeString(FILE, yaml);
        return load();
    }

    /** Everything a settings file holds. */
    private static List<Object> everything(PlayerSettings s) {
        return Arrays.asList(s.getMusicVolume(), s.getSfxVolume(), s.getSystemScale(), s.acceptedAgreement(), s.difficulty(), s.gameWindow(),
            Arrays.stream(UiWindow.values()).map(w -> s.windowLayout(w.key)).toList());
    }

    private static PlayerSettings chosen() {
        PlayerSettings s = load();
        s.setMusicVolume(35);
        s.setSfxVolume(45);
        s.setSystemScale(150);
        s.setAcceptedAgreement(3);
        s.setDifficulty(Difficulty.BRUTAL);
        s.setGameWindow(new GameWindowPlacement(new WindowRect(-1200f, 40f, 1024f, 700f), true));
        for (UiWindow window : UiWindow.values()) {
            float n = window.ordinal();
            s.setWindowLayout(window.key, new WindowRect(10f + n, 20f + n, 600f + n, 400f + n));
        }
        return s;
    }

    @Test
    void withoutAFileEverySettingHasItsDefault() {
        PlayerSettings s = load();

        assertEquals(Arrays.asList(PlayerSettings.DEFAULT_MUSIC_VOLUME, 0, Optional.empty()),
            Arrays.asList(s.getMusicVolume(), s.acceptedAgreement(), s.gameWindow()));
        assertEquals(Optional.empty(), s.windowLayout("shipInventory"));
        assertFalse(Files.exists(FILE));
    }

    @Test
    void everySettingIsReadBack() throws IOException {
        PlayerSettings s = chosen();

        s.save();

        assertEquals(everything(s), everything(load()));
    }

    @Test
    void layoutsAreSavedToTheNearestPixel() throws IOException {
        PlayerSettings s = load();
        s.setWindowLayout("market", new WindowRect(10.6f, 20.4f, 600.5f, 399.9f));

        s.save();

        assertEquals(Optional.of(new WindowRect(11f, 20f, 601f, 400f)), load().windowLayout("market"));
    }

    @Test
    void settingsNeverChosenAreLeftOutOfTheFile() throws IOException {
        load().save();

        String text = Files.readString(FILE);

        assertTrue(text.contains("musicVolume: 50"), text);
        assertFalse(text.contains("acceptedAgreement") || text.contains("gameWindow") || text.contains("windows"),
            text);
    }

    @ParameterizedTest
    @CsvSource({"-20, 0", "0, 0", "64, 64", "100, 100", "900, 100"})
    void theVolumeStaysBetweenZeroAndAHundred(int chosenVolume, int kept) throws IOException {
        PlayerSettings s = load();

        s.setMusicVolume(chosenVolume);

        assertEquals(kept, s.getMusicVolume());
        assertEquals(kept, loadText("musicVolume: " + chosenVolume).getMusicVolume());
        s.setSfxVolume(chosenVolume);
        assertEquals(kept, s.getSfxVolume());
        assertEquals(kept, loadText("sfxVolume: " + chosenVolume).getSfxVolume());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "just a sentence",
        "- a\n- list",
        "musicVolume: loud\nacceptedAgreement: yes please",
        "gameWindow: 12\nwindows: none",
        "gameWindow: {x: 1, y: 2, width: 800}",
        "windows:\n  market: {x: left, y: 2, width: 600, height: 300}",
        "windows:\n  market: {x: 1, y: top, width: 600, height: 300}",
        "windows:\n  market: {x: 1, y: 2, width: wide, height: 300}",
        "windows:\n  market: {x: 1, y: 2, width: 600, height: tall}",
        "windows:\n  market: somewhere",
        "musicVolume: [unclosed",
        "musicVolume: !!java.io.File x",
    })
    void whatCannotBeUnderstoodFallsBackToTheDefaults(String yaml) throws IOException {
        PlayerSettings s = loadText(yaml);

        assertEquals(everything(PlayerSettings.load(Path.of("no-such-file.yaml"))), everything(s));
    }

    @Test
    void goodEntriesAreKeptBesideBadOnes() throws IOException {
        PlayerSettings s = loadText("""
            musicVolume: 12
            acceptedAgreement: maybe
            unknownSetting: 4
            windows:
              market: {x: 1}
              shipFitting: {x: 5, y: 6, width: 700.5, height: 500}
            """);

        assertEquals(12, s.getMusicVolume());
        assertEquals(Optional.empty(), s.windowLayout("market"));
        assertEquals(Optional.of(new WindowRect(5f, 6f, 700.5f, 500f)), s.windowLayout("shipFitting"));
    }

    @ParameterizedTest
    @CsvSource({"'', false", "', maximized: false', false", "', maximized: yes', true"})
    void theGameWindowIsMaximizedOnlyIfTheFileSaysSo(String entry, boolean maximized) throws IOException {
        PlayerSettings s = loadText("gameWindow: {x: 1, y: 2, width: 800, height: 600" + entry + "}");

        assertEquals(maximized, s.gameWindow().orElseThrow().maximized());
    }

    @Test
    void aFileThatIsNotTextGivesTheDefaults() throws IOException {
        Files.write(FILE, new byte[] {(byte) 0xC3, (byte) 0x28, (byte) 0xFF, (byte) 0xFE, 0});

        assertEquals(PlayerSettings.DEFAULT_MUSIC_VOLUME, load().getMusicVolume());
    }

    @Test
    void aFileThatCannotBeOpenedGivesTheDefaults() {
        PersistenceFiles.block(FILE);

        assertEquals(PlayerSettings.DEFAULT_MUSIC_VOLUME, load().getMusicVolume());
    }

    @Test
    void savingFailsWhenTheFileCannotBeWritten() {
        PersistenceFiles.block(FILE);
        PlayerSettings s = load();

        assertThrows(IOException.class, s::save);
    }

    @Test
    void savingMakesTheFolderTheFileGoesIn() throws IOException {
        Path nested = PersistenceFiles.SAVES.resolve("data").resolve("settings.yaml");
        PlayerSettings s = PlayerSettings.load(nested);
        s.setMusicVolume(8);

        s.save();

        assertEquals(8, PlayerSettings.load(nested).getMusicVolume());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ar-EG", "fa-IR", "bn-BD"})
    void settingsAreReadBackWhateverThePlayersLanguage(String language) throws IOException {
        Locale before = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag(language));
        try {
            PlayerSettings s = chosen();
            s.save();

            assertEquals(everything(s), everything(load()));
        } finally {
            Locale.setDefault(before);
        }
    }

    @Test
    void theSystemScaleDefaultsToTheUsualSizeAndIsNotWrittenWhileItIs() throws IOException {
        PlayerSettings s = load();
        s.save();

        assertEquals(100, s.getSystemScale());
        assertFalse(Files.readString(FILE).contains("systemScale"));
    }

    @Test
    void aSystemScaleOffTheStepsOrOutsideTheRangeIsSnapped() throws IOException {
        assertEquals(40, loadText("systemScale: 3\n").getSystemScale());
        assertEquals(200, loadText("systemScale: 900\n").getSystemScale());
        assertEquals(130, loadText("systemScale: 134\n").getSystemScale());
    }

    @Test
    void aSystemScaleThatIsNotANumberFallsBackToTheDefault() throws IOException {
        assertEquals(100, loadText("systemScale: big\n").getSystemScale());
    }

    @Test
    void theDifficultyIsStandardUnlessChosen() throws IOException {
        assertEquals(Difficulty.STANDARD, load().difficulty());
        assertEquals(Difficulty.RELAXED, loadText("difficulty: relaxed\n").difficulty());
        assertEquals(Difficulty.STANDARD, loadText("difficulty: NIGHTMARE\n").difficulty());
    }
}
