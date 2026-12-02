package spaceinc.save;

import spaceinc.game.GameState;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

/**
 * The autosave files. A game's newest autosave is "name-autosave" and its earlier ones
 * are "name-autosave-2" and up. Only the newest few are kept, counting every game's
 * together. The player's own saves are never moved or deleted.
 */
public final class AutosaveFiles {
    static final int KEPT = 5;
    private static final String SUFFIX = "-autosave";
    private static final String NEW_NAME = "SAVE_";
    /** Where an autosave is written before it takes its place. Not listed as a save. */
    private static final String UNFINISHED = "autosave.tmp";
    /** A file this class writes. Names typed by the player are in capitals, so never match. */
    private static final Pattern WRITTEN = Pattern.compile("[A-Za-z0-9_-]+" + SUFFIX + "(?:-(\\d))?");
    /** Any name ending the way an autosave's does, in capitals or not. */
    private static final Pattern RESERVED =
        Pattern.compile("(.+?)(?:" + SUFFIX + "(?:-\\d+)?)+", Pattern.CASE_INSENSITIVE);

    /** An autosave on disk; slot 1 is its game's newest. */
    private record Saved(Path file, FileTime written, int slot) {}

    private AutosaveFiles() {}

    static String name(String gameName, int slot) {
        return gameName + SUFFIX + (slot == 1 ? "" : "-" + slot);
    }

    public static boolean isAutosave(String saveName) {
        return WRITTEN.matcher(saveName).matches();
    }

    /** The name of the game a save belongs to: an autosave belongs to the game it was made from. */
    public static String gameNameOf(String saveName) {
        Matcher autosave = RESERVED.matcher(saveName);
        return autosave.matches() ? autosave.group(1) : saveName;
    }

    /** A name for a new game that no earlier save or autosave is using. */
    public static String unusedGameName() {
        int number = 1;
        while (isUsed(NEW_NAME + number)) number++;
        return NEW_NAME + number;
    }

    private static boolean isUsed(String gameName) {
        if (SaveManager.exists(gameName)) return true;
        for (int slot = 1; slot <= KEPT; slot++) {
            if (SaveManager.exists(name(gameName, slot))) return true;
        }
        return false;
    }

    /**
     * Writes the running game as its newest autosave and drops the oldest ones. If the
     * game cannot be written, the earlier autosaves are left as they were.
     *
     * @return the name it was saved under
     */
    static String write(GameState s) throws IOException {
        String newest = SaveManager.sanitizeFileName(name(s.gameName, 1));
        Path target = SaveManager.path(newest);
        Path unfinished = target.resolveSibling(UNFINISHED);
        SaveManager.write(unfinished, s);
        makeRoom(s.gameName);
        Files.move(unfinished, target, REPLACE_EXISTING);
        prune();
        return newest;
    }

    /** Moves each of this game's autosaves one place older. */
    private static void makeRoom(String gameName) throws IOException {
        for (int slot = KEPT - 1; slot >= 1; slot--) {
            Path from = SaveManager.path(name(gameName, slot));
            if (Files.exists(from)) {
                Files.move(from, SaveManager.path(name(gameName, slot + 1)), REPLACE_EXISTING);
            }
        }
    }

    private static void prune() throws IOException {
        List<Saved> autosaves = new ArrayList<>();
        for (String saveName : SaveManager.listSaveNames()) {
            Matcher autosave = WRITTEN.matcher(saveName);
            if (autosave.matches()) autosaves.add(saved(saveName, autosave.group(1)));
        }
        autosaves.sort(Comparator.comparing(Saved::written).reversed().thenComparingInt(Saved::slot));
        for (int i = KEPT; i < autosaves.size(); i++) {
            Files.delete(autosaves.get(i).file());
        }
    }

    private static Saved saved(String saveName, String slot) throws IOException {
        Path file = SaveManager.path(saveName);
        return new Saved(file, Files.getLastModifiedTime(file), slot == null ? 1 : Integer.parseInt(slot));
    }
}
