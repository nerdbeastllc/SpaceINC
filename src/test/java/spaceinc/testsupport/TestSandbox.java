package spaceinc.testsupport;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * Keeps tests away from the player's own saved games. It is applied to every test class
 * and refuses to run them unless the working folder is the one Gradle sets aside for
 * them, because tests delete the saves they find there.
 */
public final class TestSandbox implements BeforeAllCallback {
    private static final String FOLDER = "test-run";

    @Override
    public void beforeAll(ExtensionContext context) {
        requireSandbox();
        empty();
    }

    private static void requireSandbox() {
        Path here = Path.of("").toAbsolutePath();
        if (!here.endsWith(FOLDER)) {
            throw new IllegalStateException("Tests delete saved games, so they only run in a folder named "
                + FOLDER + ", not in " + here + ". Run them with gradlew test, or set the run configuration's"
                + " working directory to build/" + FOLDER + ".");
        }
    }

    /** Removes every saved game and the settings that an earlier test left behind. */
    public static void empty() {
        requireSandbox();
        delete(Path.of("saves"));
        delete(Path.of("settings.yaml"));
    }

    /** Deletes a file or folder inside the sandbox, if it is there. */
    public static void delete(Path path) {
        requireSandbox();
        Path here = Path.of("").toAbsolutePath();
        if (!path.toAbsolutePath().normalize().startsWith(here)) {
            throw new IllegalArgumentException(path + " is outside the test folder");
        }
        if (!Files.exists(path)) return;
        try (Stream<Path> all = Files.walk(path)) {
            for (Path each : all.sorted(Comparator.reverseOrder()).toList()) Files.delete(each);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
