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
import java.util.Optional;
import java.util.TreeMap;

/**
 * The player's chosen settings, kept in settings.yaml beside the saves folder.
 * Anything missing or unreadable falls back to its default.
 */
public final class PlayerSettings {
    static final Path FILE = Paths.get("settings.yaml");
    static final int DEFAULT_MUSIC_VOLUME = 50;
    private static final String MUSIC_VOLUME = "musicVolume";
    private static final String WINDOWS = "windows";
    private static final String GAME_WINDOW = "gameWindow";
    private static final String MAXIMIZED = "maximized";

    private final Path file;
    /** Percent, 0 to 100. Volatile because the music thread reads it. */
    private volatile int musicVolume = DEFAULT_MUSIC_VOLUME;
    /** Layouts of the windows the player has moved or resized, by window name. */
    private final Map<String, WindowRect> windows = new TreeMap<>();
    /** Null until the game's own window has been moved or resized. */
    private GameWindowPlacement gameWindow;

    private PlayerSettings(Path file) {
        this.file = file;
    }

    static PlayerSettings load(Path file) {
        PlayerSettings settings = new PlayerSettings(file);
        if (!Files.exists(file)) return settings;
        try (Reader in = Files.newBufferedReader(file)) {
            Object root = new Yaml(new SafeConstructor(new LoaderOptions())).load(in);
            if (root instanceof Map<?, ?> values) settings.read(values);
        } catch (IOException | YAMLException e) {
            System.err.println("Using default settings, could not read " + file + ": " + e.getMessage());
        }
        return settings;
    }

    private void read(Map<?, ?> values) {
        if (values.get(MUSIC_VOLUME) instanceof Number volume) setMusicVolume(volume.intValue());
        readGameWindow(values.get(GAME_WINDOW));
        if (!(values.get(WINDOWS) instanceof Map<?, ?> layouts)) return;
        layouts.forEach((name, layout) ->
            readRect(layout).ifPresent(rect -> windows.put(String.valueOf(name), rect)));
    }

    private void readGameWindow(Object entry) {
        if (!(entry instanceof Map<?, ?> m)) return;
        boolean maximized = Boolean.TRUE.equals(m.get(MAXIMIZED));
        readRect(m).ifPresent(bounds -> gameWindow = new GameWindowPlacement(bounds, maximized));
    }

    private static Optional<WindowRect> readRect(Object layout) {
        if (layout instanceof Map<?, ?> m
                && m.get("x") instanceof Number x && m.get("y") instanceof Number y
                && m.get("width") instanceof Number width && m.get("height") instanceof Number height) {
            return Optional.of(new WindowRect(x.floatValue(), y.floatValue(), width.floatValue(), height.floatValue()));
        }
        return Optional.empty();
    }

    void save() throws IOException {
        StringBuilder text = new StringBuilder("# SpaceINC player settings, written by the game.\n");
        text.append(MUSIC_VOLUME).append(": ").append(musicVolume).append('\n');
        if (gameWindow != null) {
            text.append(GAME_WINDOW).append(": {").append(describe(gameWindow.bounds()))
                .append(", ").append(MAXIMIZED).append(": ").append(gameWindow.maximized()).append("}\n");
        }
        if (!windows.isEmpty()) text.append(WINDOWS).append(":\n");
        windows.forEach((name, r) -> text.append("  ").append(name).append(": {").append(describe(r)).append("}\n"));
        Files.writeString(file, text);
    }

    private static String describe(WindowRect r) {
        return String.format("x: %d, y: %d, width: %d, height: %d",
            Math.round(r.x()), Math.round(r.y()), Math.round(r.width()), Math.round(r.height()));
    }

    int getMusicVolume() {
        return musicVolume;
    }

    void setMusicVolume(int percent) {
        musicVolume = Math.max(0, Math.min(100, percent));
    }

    /** Empty if the game's own window has never been moved or resized. */
    Optional<GameWindowPlacement> gameWindow() {
        return Optional.ofNullable(gameWindow);
    }

    void setGameWindow(GameWindowPlacement placement) {
        gameWindow = placement;
    }

    /** Empty if the player has never moved or resized that window. */
    Optional<WindowRect> windowLayout(String name) {
        return Optional.ofNullable(windows.get(name));
    }

    void setWindowLayout(String name, WindowRect layout) {
        windows.put(name, layout);
    }
}
