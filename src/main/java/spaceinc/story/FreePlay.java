package spaceinc.story;

import spaceinc.game.GameState;

import java.util.List;

/**
 * FREE PLAY keeps every game system but not the plot. Those who speak only for the plot say nothing:
 * FOREMAN, whose voice is the reveal, and Margit Vance and Mother Sorensen, who speak only in the story.
 */
public final class FreePlay {
    static final List<String> SILENT = List.of("FOREMAN", "VANCE", "SORENSEN");

    private FreePlay() {}

    /** Every frame: in FREE PLAY, the plot's speakers stay quiet. */
    static void quiet(GameState s) {
        if (!s.mode.hasStory()) SILENT.forEach(s.story.comms::silence);
    }
}
