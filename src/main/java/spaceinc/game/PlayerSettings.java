package spaceinc.game;

import spaceinc.ui.GameWindowPlacement;
import spaceinc.ui.WindowRect;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * The player's chosen settings, kept in settings.yaml beside the saves folder.
 * Anything missing or unreadable falls back to its default.
 */
public final class PlayerSettings {
    public static final Path FILE = DataFolder.resolve("settings.yaml");
    public static final int DEFAULT_MUSIC_VOLUME = 50;
    static final int DEFAULT_SFX_VOLUME = 70;
    private static final String MUSIC_VOLUME = "musicVolume";
    private static final String SFX_VOLUME = "sfxVolume";
    private static final String SYSTEM_SCALE = "systemScale";
    private static final String WINDOWS = "windows";
    private static final String GAME_WINDOW = "gameWindow";
    private static final String MAXIMIZED = "maximized";
    private static final String ACCEPTED_AGREEMENT = "acceptedAgreement";
    private static final String DIFFICULTY = "difficulty";
    private static final String LEDGER_TIPS = "ledgerTips";

    private final Path file;
    /** Percent, 0 to 100. Volatile because the music thread reads it. */
    private volatile int musicVolume = DEFAULT_MUSIC_VOLUME;
    /** Percent, 0 to 100, for the sound effects. Volatile because the mixing thread reads it. */
    private volatile int sfxVolume = DEFAULT_SFX_VOLUME;
    /** Percent of the usual size of the solar systems; the game reads it once, when it starts. */
    private int systemScale = SystemScale.DEFAULT_PERCENT;
    /** Layouts of the windows the player has moved or resized, by window name. */
    private final Map<String, WindowRect> windows = new TreeMap<>();
    /** Null until the game's own window has been moved or resized. */
    private GameWindowPlacement gameWindow;
    /** The version of the license agreement the player accepted, 0 if none. */
    private int acceptedAgreement;
    /** How hard the hostiles push. */
    private Difficulty difficulty = Difficulty.STANDARD;
    /** Whether LEDGER gives tips: advice said once a game. Alerts about danger come either way. */
    private boolean ledgerTips = true;

    private PlayerSettings(Path file) {
        this.file = file;
    }

    public static PlayerSettings load(Path file) {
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
        readNumbers(values);
        if (values.get(DIFFICULTY) instanceof String name) readDifficulty(name);
        if (values.get(LEDGER_TIPS) instanceof Boolean tips) ledgerTips = tips;
        readGameWindow(values.get(GAME_WINDOW));
        if (!(values.get(WINDOWS) instanceof Map<?, ?> layouts)) return;
        layouts.forEach((name, layout) ->
            readRect(layout).ifPresent(rect -> windows.put(String.valueOf(name), rect)));
    }

    private void readNumbers(Map<?, ?> values) {
        if (values.get(MUSIC_VOLUME) instanceof Number volume) setMusicVolume(volume.intValue());
        if (values.get(SFX_VOLUME) instanceof Number volume) setSfxVolume(volume.intValue());
        if (values.get(SYSTEM_SCALE) instanceof Number scale) setSystemScale(scale.intValue());
        if (values.get(ACCEPTED_AGREEMENT) instanceof Number version) setAcceptedAgreement(version.intValue());
    }

    /** An unknown difficulty, as from a newer or hand-edited file, is left at the default. */
    private void readDifficulty(String name) {
        for (Difficulty d : Difficulty.values()) {
            if (d.name().equalsIgnoreCase(name.trim())) difficulty = d;
        }
    }

    private void readGameWindow(Object entry) {
        if (!(entry instanceof Map<?, ?> m)) return;
        boolean maximized = Boolean.TRUE.equals(m.get(MAXIMIZED));
        readRect(m).ifPresent(bounds -> gameWindow = new GameWindowPlacement(bounds, maximized));
    }

    private static Optional<WindowRect> readRect(Object layout) {
        if (!(layout instanceof Map<?, ?> m)) return Optional.empty();
        Float x = number(m, "x"), y = number(m, "y"), width = number(m, "width"), height = number(m, "height");
        if (x == null || y == null || width == null || height == null) return Optional.empty();
        return Optional.of(new WindowRect(x, y, width, height));
    }

    /** The value under the key as a number, or null if it is not one. */
    private static Float number(Map<?, ?> m, String key) {
        return m.get(key) instanceof Number n ? n.floatValue() : null;
    }

    public void save() throws IOException {
        StringBuilder text = new StringBuilder("# SpaceINC player settings, written by the game.\n");
        text.append(MUSIC_VOLUME).append(": ").append(musicVolume).append('\n');
        appendChanged(text, SFX_VOLUME, sfxVolume, DEFAULT_SFX_VOLUME);
        appendChanged(text, SYSTEM_SCALE, systemScale, SystemScale.DEFAULT_PERCENT);
        appendChanged(text, DIFFICULTY, difficulty, Difficulty.STANDARD);
        appendChanged(text, LEDGER_TIPS, ledgerTips, true);
        appendChanged(text, ACCEPTED_AGREEMENT, acceptedAgreement, 0);
        appendWindows(text);
        // The player's data folder does not exist until something is first written there.
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    /** A setting is written only when it is not its default. */
    private static void appendChanged(StringBuilder text, String key, Object value, Object fallback) {
        if (!value.equals(fallback)) text.append(key).append(": ").append(value).append('\n');
    }

    private void appendWindows(StringBuilder text) {
        if (gameWindow != null) {
            text.append(GAME_WINDOW).append(": {").append(describe(gameWindow.bounds()))
                .append(", ").append(MAXIMIZED).append(": ").append(gameWindow.maximized()).append("}\n");
        }
        if (!windows.isEmpty()) text.append(WINDOWS).append(":\n");
        windows.forEach((name, r) -> text.append("  ").append(name).append(": {").append(describe(r)).append("}\n"));
    }

    private static String describe(WindowRect r) {
        return String.format(java.util.Locale.ROOT, "x: %d, y: %d, width: %d, height: %d",
            Math.round(r.x()), Math.round(r.y()), Math.round(r.width()), Math.round(r.height()));
    }

    public int acceptedAgreement() {
        return acceptedAgreement;
    }

    public void setAcceptedAgreement(int version) {
        acceptedAgreement = version;
    }

    public boolean ledgerTips() {
        return ledgerTips;
    }

    public void setLedgerTips(boolean on) {
        ledgerTips = on;
    }

    public Difficulty difficulty() {
        return difficulty;
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty;
    }

    public int getMusicVolume() {
        return musicVolume;
    }

    public int getSfxVolume() {
        return sfxVolume;
    }

    public void setSfxVolume(int percent) {
        sfxVolume = Math.max(0, Math.min(100, percent));
    }

    public void setMusicVolume(int percent) {
        musicVolume = Math.max(0, Math.min(100, percent));
    }

    public int getSystemScale() {
        return systemScale;
    }

    /** Snaps to a step between the smallest and largest size. */
    public void setSystemScale(int percent) {
        systemScale = SystemScale.snap(percent);
    }

    /** Empty if the game's own window has never been moved or resized. */
    public Optional<GameWindowPlacement> gameWindow() {
        return Optional.ofNullable(gameWindow);
    }

    public void setGameWindow(GameWindowPlacement placement) {
        gameWindow = placement;
    }

    /** Empty if the player has never moved or resized that window. */
    public Optional<WindowRect> windowLayout(String name) {
        return Optional.ofNullable(windows.get(name));
    }

    public void setWindowLayout(String name, WindowRect layout) {
        windows.put(name, layout);
    }
}
