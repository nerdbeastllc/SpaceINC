package spaceinc.game;

import java.nio.file.Path;
import java.util.Locale;
import java.util.function.UnaryOperator;

/**
 * Where the game keeps what it writes: saved games and settings. A packaged copy uses
 * the player's own application data folder, because it may be installed or opened
 * somewhere it cannot write. Run from the source, it uses the working folder.
 */
public final class DataFolder {
    /** Set by the packaging task on the packaged game. */
    static final String PACKAGED_PROPERTY = "spaceinc.packaged";
    private static final String NAME = "SpaceINC";

    private DataFolder() {}

    public static Path resolve(String name) {
        Path folder = Boolean.getBoolean(PACKAGED_PROPERTY)
            ? ofPlayer(System.getProperty("os.name"), System::getenv, Path.of(System.getProperty("user.home")))
            : Path.of("");
        return folder.resolve(name);
    }

    /**
     * The player's folder for this game, where each system expects it.
     *
     * @param environment looks up an environment variable, giving null if it is not set
     */
    static Path ofPlayer(String osName, UnaryOperator<String> environment, Path home) {
        String os = osName.toLowerCase(Locale.ROOT);
        if (os.startsWith("mac")) return home.resolve("Library").resolve("Application Support").resolve(NAME);
        if (os.startsWith("windows")) {
            return named(environment.apply("APPDATA"), home.resolve("AppData").resolve("Roaming"));
        }
        return named(environment.apply("XDG_DATA_HOME"), home.resolve(".local").resolve("share"));
    }

    /** This game's folder inside the system's choice, if that is a full path, or else the usual one. */
    private static Path named(String chosen, Path usual) {
        boolean usable = chosen != null && Path.of(chosen).isAbsolute();
        return (usable ? Path.of(chosen) : usual).resolve(NAME);
    }
}
