package spaceinc.game;

import spaceinc.save.SaveManager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataFolderTest {
    private static final Path HOME = Path.of("home").toAbsolutePath();
    private static final Path CHOSEN = Path.of("chosen").toAbsolutePath();

    @ParameterizedTest
    @CsvSource({"Windows 11, APPDATA", "windows server, APPDATA", "Linux, XDG_DATA_HOME",
        "FreeBSD, XDG_DATA_HOME"})
    void theSystemsOwnChoiceOfFolderIsUsed(String os, String variable) {
        Path folder = DataFolder.ofPlayer(os, Map.of(variable, CHOSEN.toString())::get, HOME);

        assertEquals(CHOSEN.resolve("SpaceINC"), folder);
    }

    @ParameterizedTest
    @CsvSource({
        "Windows 11, AppData/Roaming/SpaceINC",
        "Linux, .local/share/SpaceINC",
        "Mac OS X, Library/Application Support/SpaceINC",
    })
    void withoutASettingTheUsualFolderIsUsed(String os, String usual) {
        assertEquals(HOME.resolve(usual), DataFolder.ofPlayer(os, name -> null, HOME));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "relative/folder"})
    void aSettingThatIsNotAFullPathIsIgnored(String setting) {
        Path folder = DataFolder.ofPlayer("Linux", name -> setting, HOME);

        assertEquals(HOME.resolve(".local/share/SpaceINC"), folder);
    }

    @Test
    void aMacIgnoresTheOtherSystemsSettings() {
        Path folder = DataFolder.ofPlayer("Mac OS X", name -> CHOSEN.toString(), HOME);

        assertTrue(folder.startsWith(HOME), folder.toString());
    }

    @Test
    void runFromTheSourceFilesStayInTheWorkingFolder() {
        assertEquals(Path.of("saves"), DataFolder.resolve("saves"));
    }

    @Test
    void thePackagedGameKeepsFilesInThePlayersFolder() {
        // These work out their paths when first used, which must not happen while the game seems packaged.
        assertEquals(Path.of("saves"), SaveManager.path("A").getParent());
        assertEquals(Path.of("settings.yaml"), PlayerSettings.FILE);
        String before = System.getProperty(DataFolder.PACKAGED_PROPERTY);
        System.setProperty(DataFolder.PACKAGED_PROPERTY, "true");
        try {
            Path saves = DataFolder.resolve("saves");

            assertTrue(saves.isAbsolute(), saves.toString());
            assertTrue(saves.endsWith(Path.of("SpaceINC", "saves")), saves.toString());
        } finally {
            if (before == null) System.clearProperty(DataFolder.PACKAGED_PROPERTY);
            else System.setProperty(DataFolder.PACKAGED_PROPERTY, before);
        }
    }
}
