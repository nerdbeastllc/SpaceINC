package spaceinc.directive;

import spaceinc.game.GameState;

/**
 * What the choices of the threads after the Directive leave behind, read from the choices themselves
 * (config/missions.yaml) so nothing more needs saving: who holds the salvage rights to the dark
 * outposts, how fast the works make cores, whether the Holdouts were handed the Rigel works, and
 * whether Mother Sorensen still answers.
 */
public final class Aftermath {
    /** CLAIMS: who the salvage rights went to; its options are the factions. */
    static final String CLAIMS = "CLAIMS";
    static final String RIGHTS = "rights";
    public static final String KESSLER_VANCE = "KESSLER_VANCE";
    public static final String HOLDOUTS = "HOLDOUTS";
    /** WORKS ORDER: the production schedule. */
    static final String WORKS_ORDER = "WORKS_ORDER";
    static final String QUOTAS = "quotas";
    static final String HIGH = "HIGH";
    /** THE HOLDOUT QUESTION: the blockade of the Rigel works. */
    static final String HOLDOUT_QUESTION = "HOLDOUT_QUESTION";
    static final String BLOCKADE = "blockade";
    static final String HAND_OVER = "HAND_OVER";
    static final String BREAK = "BREAK";
    /** The works handed to the Holdouts, and the most their standing may reach once it is. */
    static final String HANDED_WORKS = "RIGEL";
    static final double HANDED_HOLDOUTS_AT_MOST = 59.0;
    /** Times faster the works make cores with quotas high. */
    static final double HIGH_QUOTAS = 2.0;
    static final String SORENSEN = "SORENSEN";

    private Aftermath() {}

    /** Who holds the salvage rights to the dark outposts: KESSLER_VANCE, HOLDOUTS, or null before CLAIMS settles it. */
    public static String salvageRights(GameState s) {
        return chose(s, CLAIMS, RIGHTS);
    }

    /** Times faster than the ending's rate the works make their goods. */
    static double worksRate(GameState s) {
        return HIGH.equals(chose(s, WORKS_ORDER, QUOTAS)) ? HIGH_QUOTAS : 1.0;
    }

    /** True if the works in this system were handed to the Holdouts, and make nothing for the company. */
    static boolean handedOver(GameState s, String systemId) {
        return HANDED_WORKS.equals(systemId) && HAND_OVER.equals(chose(s, HOLDOUT_QUESTION, BLOCKADE));
    }

    /** The most Holdout standing may reach: the ending's cap, or higher once the Rigel works is theirs. */
    static double holdoutsAtMost(GameState s, double endingCap) {
        return HAND_OVER.equals(chose(s, HOLDOUT_QUESTION, BLOCKADE)) ? Math.max(endingCap, HANDED_HOLDOUTS_AT_MOST) : endingCap;
    }

    /** True once the blockade was broken: Mother Sorensen has left the comms for good. */
    static boolean sorensenGone(GameState s) {
        return BREAK.equals(chose(s, HOLDOUT_QUESTION, BLOCKADE));
    }

    /** Every frame after an ending: one who has left the comms says nothing more. */
    static void update(GameState s) {
        if (sorensenGone(s)) s.story.comms.silence(SORENSEN);
    }

    private static String chose(GameState s, String mission, String step) {
        return s.story.missions.choice(mission, step);
    }
}
