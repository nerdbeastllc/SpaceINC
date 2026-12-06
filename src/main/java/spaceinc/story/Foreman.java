package spaceinc.story;

import spaceinc.audio.SoundCue;
import spaceinc.config.CombatRules;
import spaceinc.config.CommsRules;
import spaceinc.game.GameState;
import spaceinc.world.GalaxyMap;

/**
 * FOREMAN, the Halcyon seed fleet's intelligence. It says nothing until Act 3 (company rank 4); from
 * then on it asks for the company's registration whenever the ship comes into a tier 5 system, and
 * notes each escape from the Void as something to optimise against. Its lines start with a data burst.
 */
public final class Foreman {
    /** The company rank of Act 3, from which FOREMAN speaks. */
    public static final int FROM_RANK = 4;
    /** Systems of this tier are where FOREMAN listens. */
    static final int LISTENING_TIER = 5;
    /** The mission after which registering is put as an offer, and the subjects for each. */
    static final String CODES = "THE_CODES";
    static final String ASK = "ASK";
    static final String OFFER = "OFFER";

    private Foreman() {}

    /** True once the company is big enough for FOREMAN to take notice, until the directive is settled; never in FREE PLAY. */
    public static boolean speaks(GameState s) {
        return s.mode.hasStory() && s.company.rank() >= FROM_RANK && !s.directive.isSettled();
    }

    /**
     * Coming into a tier 5 system from Act 3, FOREMAN asks for the company's registration; once the
     * company has read its codes (THE CODES mission), it offers command for it instead.
     */
    static void arrive(GameState s, GalaxyMap.SystemNode node) {
        if (speaks(s) && CombatRules.get().tierOf(node) >= LISTENING_TIER) {
            StoryEvents.raise(s, StoryEvent.FOREMAN_REGISTRATION, registration(s));
        }
    }

    /** OFFER once THE CODES is done, else ASK. */
    static String registration(GameState s) {
        return s.story.missions.isDone(CODES) ? OFFER : ASK;
    }

    /** The ship got away from the Void. */
    public static void escaped(GameState s) {
        if (speaks(s)) StoryEvents.raise(s, StoryEvent.FOREMAN_ADAPTING, null);
    }

    /** A data burst as a line from a speaker who starts with one comes up on the comms card. */
    static void burst(GameState s, CommsMessage before, CommsMessage now) {
        if (now == null || now == before) return;
        CommsRules.Speaker speaker = s.story.comms.speaker(now.speaker());
        if (speaker != null && speaker.burst()) s.combat.fx.cue(SoundCue.DATA_BURST, s.ship.position);
    }
}
