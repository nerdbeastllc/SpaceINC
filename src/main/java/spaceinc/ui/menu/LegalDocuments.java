package spaceinc.ui.menu;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The license agreement and notices bundled under resources/legal.
 */
public final class LegalDocuments {
    static final String COPYRIGHT = "COPYRIGHT (C) 2026 NERDBEAST LLC. ALL RIGHTS RESERVED.";
    private static final String FOLDER = "/legal/";
    private static final Pattern VERSION = Pattern.compile("(?m)^Version (\\d+)\\b");
    private static final Map<String, String> READ = new HashMap<>();

    private LegalDocuments() {}

    static String text(LegalState.Page page) {
        return READ.computeIfAbsent(page.file, LegalDocuments::read);
    }

    private static String read(String file) {
        try (InputStream in = LegalDocuments.class.getResourceAsStream(FOLDER + file)) {
            if (in == null) throw new IOException("Missing from the game: " + FOLDER + file);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * The number on the agreement's "Version" line. Raising it asks players to accept the
     * agreement again.
     */
    static int agreementVersion() {
        Matcher version = VERSION.matcher(text(LegalState.Page.AGREEMENT));
        if (!version.find()) throw new IllegalStateException("The license agreement has no Version line");
        return Integer.parseInt(version.group(1));
    }

    /** The AI content notice's opening statement, the paragraph under its title. */
    static String aiSummary() {
        return text(LegalState.Page.AI_CONTENT).split("\\R\\s*\\R")[1].strip();
    }

    /** The text as lines of no more than this many characters, broken between words. */
    public static List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        text.lines().forEach(paragraph -> wrapParagraph(paragraph.strip(), width, lines));
        return lines;
    }

    private static void wrapParagraph(String paragraph, int width, List<String> lines) {
        String rest = paragraph;
        while (rest.length() > width) {
            int space = rest.lastIndexOf(' ', width);
            // A single word longer than a line has to be cut.
            int end = space > 0 ? space : width;
            lines.add(rest.substring(0, end));
            rest = rest.substring(end).stripLeading();
        }
        lines.add(rest);
    }
}
