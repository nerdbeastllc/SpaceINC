package spaceinc.wells;

import spaceinc.config.WellRules;
import spaceinc.game.GameState;

/**
 * The wells stir, once the eldest has decided they will: the empty wells wake and the Choir grazes
 * there, the Choir no longer minds gates, and well-glass grows back fuller and faster. If the wells
 * stay closed, nothing here changes.
 */
public final class Stir {
    /** Times faster well-glass grows back once the wells stir. */
    static final double REGROW_FASTER = 2.0;

    private Stir() {}

    /** True once the eldest has decided the wells stir. */
    public static boolean isOn(GameState s) {
        return s.directive.eldest.wellsStir();
    }

    /** True if the Choir uses this well: a living one, or an empty one woken by the stir. */
    public static boolean isLiving(GameState s, WellRules.Well well) {
        return well.isLiving() || well.kind() == WellRules.Kind.EMPTY && isOn(s);
    }

    /** True if a gate between these wells costs standing and choir harm: one is living, and the wells have not stirred. */
    public static boolean gateCosts(GameState s, WellRules.Well from, WellRules.Well to) {
        return !isOn(s) && (from.isLiving() || to.isLiving());
    }

    /** Seconds for a field to grow back one unit. */
    static double regrowSeconds(GameState s, WellRules.Glass glass) {
        return isOn(s) ? glass.regrowSeconds() / REGROW_FASTER : glass.regrowSeconds();
    }
}
