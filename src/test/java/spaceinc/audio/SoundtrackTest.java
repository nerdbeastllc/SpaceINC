package spaceinc.audio;

import spaceinc.testsupport.PersistenceIsolatedClasses;
import spaceinc.testsupport.TestSandbox;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.OutputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundtrackTest {
    /** Resources for copies of the game, inside the sandbox. */
    private static final Path OTHER_FILES = Path.of("soundtrack-test-files");
    private static final List<String> NAMES =
        List.of("b second.mp3", "A first.MP3", "cover.png", "mp3", "c third.mp3");
    private static final List<String> TRACKS = List.of("/audio/soundtrack/A first.MP3",
        "/audio/soundtrack/b second.mp3", "/audio/soundtrack/c third.mp3");

    @BeforeEach
    @AfterEach
    void removeOtherFiles() {
        TestSandbox.delete(OTHER_FILES);
    }

    private static Object tracksSeenBy(Path resources) throws Throwable {
        try (PersistenceIsolatedClasses game = new PersistenceIsolatedClasses(resources)) {
            return game.call(Soundtrack.class, "tracks");
        }
    }

    @Test
    void theGamesOwnTracksAreFoundInNameOrder() {
        List<String> tracks = Soundtrack.tracks();

        assertFalse(tracks.isEmpty());
        assertEquals(tracks.stream().sorted().toList(), tracks);
        tracks.forEach(track -> assertNotNull(Soundtrack.class.getResource(track), track));
    }

    @Test
    void onlyMp3FilesInAFolderAreTracks() throws Throwable {
        Path folder = Files.createDirectories(OTHER_FILES.resolve("audio").resolve("soundtrack"));
        for (String name : NAMES) Files.createFile(folder.resolve(name));

        assertEquals(TRACKS, tracksSeenBy(OTHER_FILES));
    }

    @Test
    void tracksAreFoundInsideAJar() throws Throwable {
        Files.createDirectories(OTHER_FILES);
        Path jar = OTHER_FILES.resolve("game.jar");
        try (OutputStream out = Files.newOutputStream(jar); JarOutputStream entries = new JarOutputStream(out)) {
            addEntry(entries, "audio/");
            addEntry(entries, "audio/soundtrack/");
            addEntry(entries, "audio/elsewhere.mp3");
            for (String name : NAMES) addEntry(entries, "audio/soundtrack/" + name);
        }

        assertEquals(TRACKS, tracksSeenBy(jar));
    }

    private static void addEntry(JarOutputStream jar, String name) throws IOException {
        jar.putNextEntry(new JarEntry(name));
        jar.closeEntry();
    }

    @Test
    void thereAreNoTracksWithoutASoundtrackFolder() throws Throwable {
        Files.createDirectories(OTHER_FILES);

        assertEquals(List.of(), tracksSeenBy(OTHER_FILES));
    }

    /** A copy of the game that is told its soundtrack folder is at this address. */
    private static final class Misplaced extends ClassLoader {
        private final URL folder;

        Misplaced(URL folder) {
            super(ClassLoader.getPlatformClassLoader());
            this.folder = folder;
        }

        @Override
        public URL getResource(String name) {
            return folder;
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            String file = "/" + name.replace('.', '/') + ".class";
            try (var in = SoundtrackTest.class.getResourceAsStream(file)) {
                byte[] code = in.readAllBytes();
                return defineClass(name, code, 0, code.length, Soundtrack.class.getProtectionDomain());
            } catch (IOException e) {
                throw new ClassNotFoundException(name, e);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
        // A jar that is not there, and an address that is not properly written.
        "jar:file:/no-such-folder/no-such.jar!/audio/soundtrack/",
        "file:/no such folder/audio/soundtrack/",
    })
    void aFolderThatCannotBeListedGivesNoTracks(String address) throws Exception {
        Class<?> soundtrack = new Misplaced(address(address)).loadClass(Soundtrack.class.getName());
        var tracks = soundtrack.getDeclaredMethod("tracks");
        tracks.setAccessible(true);

        Object found = tracks.invoke(null);

        assertTrue(((List<?>) found).isEmpty());
    }

    @SuppressWarnings("deprecation")
    private static URL address(String text) throws MalformedURLException {
        return new URL(text);
    }
}
