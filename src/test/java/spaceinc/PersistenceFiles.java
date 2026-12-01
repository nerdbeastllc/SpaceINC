package spaceinc;

import spaceinc.proto.SaveGame;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;

/**
 * Saved games and settings as files, for the persistence tests.
 */
final class PersistenceFiles {
    static final Path SAVES = Path.of("saves");
    static final Path SETTINGS = Path.of("settings.yaml");

    private PersistenceFiles() {}

    static Path save(String name) {
        return SAVES.resolve(name + ".pb");
    }

    static void writeBytes(String name, byte[] content) {
        try {
            Files.createDirectories(SAVES);
            Files.write(save(name), content);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void writeProto(String name, SaveGame proto) {
        writeBytes(name, proto.toByteArray());
    }

    static byte[] readBytes(String name) {
        try {
            return Files.readAllBytes(save(name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static SaveGame readProto(String name) {
        try {
            return SaveGame.parseFrom(readBytes(name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static int savedCredits(String name) {
        return readProto(name).getCredits();
    }

    /** Saves the game under this name, holding this many credits. */
    static void saveWithCredits(GameState s, String name, int credits) {
        int before = s.credits;
        s.credits = credits;
        try {
            SaveManager.saveGame(name, s);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            s.credits = before;
        }
    }

    /** Dates a saved game, in seconds after 1970. */
    static void writtenAt(String name, long seconds) {
        try {
            Files.setLastModifiedTime(save(name), FileTime.fromMillis(seconds * 1000L));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Puts a folder with something in it where a file would go, so that it cannot be written. */
    static void block(Path path) {
        try {
            Files.createDirectories(path.resolve("blocker"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
