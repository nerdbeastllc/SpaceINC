package spaceinc.game;

/**
 * How a game is played, chosen on NEW GAME and kept for the save: STORY has the plot, FREE PLAY has
 * every game system and the induction, but no plot and no ending. See docs/lore-features-roadmap.md,
 * "Game modes in detail".
 */
public enum GameMode {
    STORY("STORY"),
    FREE_PLAY("FREE PLAY");

    public final String label;

    GameMode(String label) {
        this.label = label;
    }

    /** True if the plot runs: story missions, FOREMAN, the relay and the endings, the Archive. */
    public boolean hasStory() {
        return this == STORY;
    }

    /** The mode a save names; a save made before modes, which names none, is STORY. */
    public static GameMode named(String name) {
        for (GameMode mode : values()) {
            if (mode.name().equals(name)) return mode;
        }
        return STORY;
    }
}
