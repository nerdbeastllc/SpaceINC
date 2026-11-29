package spaceinc;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

/**
 * The player's chosen settings, kept in settings.yaml beside the saves folder.
 * Anything missing or unreadable falls back to its default.
 */
public final class PlayerSettings {
    static final Path FILE = Paths.get("settings.yaml");
    static final int DEFAULT_MUSIC_VOLUME = 50;
    private static final String MUSIC_VOLUME = "musicVolume";

    private final Path file;
    /** Percent, 0 to 100. Volatile because the music thread reads it. */
    private volatile int musicVolume = DEFAULT_MUSIC_VOLUME;

    private PlayerSettings(Path file) {
        this.file = file;
    }

    static PlayerSettings load(Path file) {
        PlayerSettings settings = new PlayerSettings(file);
        if (!Files.exists(file)) return settings;
        try (Reader in = Files.newBufferedReader(file)) {
            Object root = new Yaml(new SafeConstructor(new LoaderOptions())).load(in);
            if (root instanceof Map<?, ?> values && values.get(MUSIC_VOLUME) instanceof Number volume) {
                settings.setMusicVolume(volume.intValue());
            }
        } catch (IOException | YAMLException e) {
            System.err.println("Using default settings, could not read " + file + ": " + e.getMessage());
        }
        return settings;
    }

    void save() throws IOException {
        Files.writeString(file, "# SpaceINC player settings, written by the Settings menu.\n"
            + MUSIC_VOLUME + ": " + musicVolume + "\n");
    }

    int getMusicVolume() {
        return musicVolume;
    }

    void setMusicVolume(int percent) {
        musicVolume = Math.max(0, Math.min(100, percent));
    }
}
