package spaceinc.ui.menu;

import spaceinc.testsupport.PersistenceIsolatedClasses;
import spaceinc.testsupport.TestSandbox;
import spaceinc.ui.hud.HudOverlay;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegalDocumentsTest {
    /** Resources for copies of the game, inside the sandbox. */
    private static final Path OTHER_FILES = Path.of("legal-test-files");

    @BeforeEach
    @AfterEach
    void removeOtherFiles() {
        TestSandbox.delete(OTHER_FILES);
    }

    @ParameterizedTest
    @EnumSource(LegalState.Page.class)
    void everyDocumentGivesTheCompanysContact(LegalState.Page page) {
        assertTrue(LegalDocuments.text(page).contains("nerdbeastllc@gmail.com"));
    }

    @ParameterizedTest
    @EnumSource(LegalState.Page.class)
    void theGamesFontCanDrawEveryCharacter(LegalState.Page page) {
        List<Character> missing = LegalDocuments.text(page).chars()
            .mapToObj(c -> (char) c)
            .filter(c -> c != '\n' && c != '\r' && !HudOverlay.canDraw(c))
            .distinct().toList();

        assertEquals(List.of(), missing);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Apache-2.0", "LGPL-2.1", "LWJGL", "GLFW", "libffi", "JOML", "protobuf", "webgl-noise"})
    void everyLicenseTheNoticesReferToIsBundled(String name) {
        assertTrue(LegalDocuments.text(LegalState.Page.THIRD_PARTY).contains(name + ".txt"));
        assertNotNull(LegalDocumentsTest.class.getResource("/legal/licenses/" + name + ".txt"));
    }

    @Test
    void theAgreementHasAVersionAndNamesItsOwner() {
        String agreement = LegalDocuments.text(LegalState.Page.AGREEMENT);

        assertTrue(LegalDocuments.agreementVersion() >= 1);
        assertTrue(agreement.contains("Version " + LegalDocuments.agreementVersion() + " "));
        assertTrue(agreement.contains("NERDBEAST LLC"));
        assertTrue(LegalDocuments.COPYRIGHT.contains("NERDBEAST LLC"));
    }

    @Test
    void theAiSummaryIsTheNoticesOpeningStatement() {
        assertEquals("The music, the character voices and much of the visual content in SpaceINC were created with generative AI tools.",
            LegalDocuments.aiSummary());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        7  | one two three | one two,three
        13 | one two three | one two three
        5  | exact         | exact
        3  | abcdefgh ij   | abc,def,gh,ij
        4  | 'ab    cd'    | ab ,cd
        """)
    void textIsBrokenBetweenWordsWherePossible(int width, String text, String lines) {
        List<String> wrapped = LegalDocuments.wrap(text, width).stream().map(String::stripTrailing).toList();

        assertEquals(java.util.Arrays.stream(lines.split(",")).map(String::stripTrailing).toList(), wrapped);
    }

    @Test
    void blankLinesAreKeptAndIndentsDropped() {
        assertEquals(List.of("a", "", "b"), LegalDocuments.wrap("  a  \n\nb", 5));
    }

    @ParameterizedTest
    @CsvSource({"AGREEMENT, 40", "AGREEMENT, 92", "AI_CONTENT, 40", "THIRD_PARTY, 40", "THIRD_PARTY, 77"})
    void wrappingADocumentFitsTheWidthAndLosesNothing(LegalState.Page page, int width) {
        String text = LegalDocuments.text(page);

        List<String> lines = LegalDocuments.wrap(text, width);

        assertTrue(lines.stream().allMatch(line -> line.length() <= width));
        assertEquals(text.replaceAll("\\s+", ""), String.join(" ", lines).replaceAll("\\s+", ""));
    }

    @Test
    void aGameMissingADocumentSaysWhich() throws IOException {
        try (PersistenceIsolatedClasses game = new PersistenceIsolatedClasses()) {
            UncheckedIOException failure = assertThrows(UncheckedIOException.class,
                () -> game.call(LegalDocuments.class, "agreementVersion"));

            assertTrue(failure.getCause().getMessage().contains("/legal/EULA.txt"), failure.getMessage());
        }
    }

    @Test
    void anAgreementWithoutAVersionIsRefused() throws IOException {
        Path legal = Files.createDirectories(OTHER_FILES.resolve("legal"));
        Files.writeString(legal.resolve("EULA.txt"), "AGREEMENT\nNo version here, Version 2 is mid-line.\n");

        try (PersistenceIsolatedClasses game = new PersistenceIsolatedClasses(OTHER_FILES)) {
            IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> game.call(LegalDocuments.class, "agreementVersion"));

            assertTrue(failure.getMessage().contains("no Version line"), failure.getMessage());
        }
    }
}
