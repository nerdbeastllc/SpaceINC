package spaceinc.audio;

import java.io.IOException;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

/**
 * Finds the MP3 files bundled under resources/audio/soundtrack, so adding a
 * track only takes copying it into that folder.
 */
public final class Soundtrack {
    private static final String FOLDER = "audio/soundtrack/";

    private Soundtrack() {}

    /** Resource paths of the tracks, in file name order. Empty if there are none. */
    public static List<String> tracks() {
        URL folder = Soundtrack.class.getResource("/" + FOLDER);
        if (folder == null) return List.of();
        try {
            URLConnection connection = folder.openConnection();
            List<String> names = (connection instanceof JarURLConnection jar)
                ? namesInJar(jar)
                : namesInDirectory(Path.of(folder.toURI()));
            return names.stream()
                .filter(name -> name.toLowerCase(Locale.ROOT).endsWith(".mp3"))
                .sorted()
                .map(name -> "/" + FOLDER + name)
                .toList();
        } catch (IOException | URISyntaxException e) {
            System.err.println("Could not list the soundtrack: " + e.getMessage());
            return List.of();
        }
    }

    private static List<String> namesInDirectory(Path directory) throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.map(file -> file.getFileName().toString()).toList();
        }
    }

    private static List<String> namesInJar(JarURLConnection connection) throws IOException {
        connection.setUseCaches(false);
        try (JarFile jar = connection.getJarFile()) {
            return jar.stream()
                .map(JarEntry::getName)
                .filter(name -> name.startsWith(FOLDER))
                .map(name -> name.substring(FOLDER.length()))
                .toList();
        }
    }
}
