package spaceinc.story;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.config.DefenceRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;

/**
 * Notices changes that have no single place in the code to raise an event from: first
 * contact, the end of a fight, and the Void adapting to the player's escapes.
 */
final class StoryWatch {
    private boolean firstContact;
    private boolean fighting;
    private String foe;
    private int voidExtra;

    /** Takes the game as it is now as the starting point, so a loaded game raises nothing. */
    void settle(GameState s) {
        firstContact = s.combat.threat.firstContactDone;
        fighting = !s.combat.hostiles.isEmpty();
        foe = foe(s);
        voidExtra = voidExtra(s);
    }

    void notice(GameState s) {
        if (!firstContact && s.combat.threat.firstContactDone) {
            firstContact = true;
            StoryEvents.raise(s, StoryEvent.FIRST_CONTACT);
        }
        noticeFightEnding(s);
        int extra = voidExtra(s);
        if (extra > voidExtra) StoryEvents.raise(s, StoryEvent.VOID_ADAPTING, adaptiveFaction());
        voidExtra = extra;
    }

    private void noticeFightEnding(GameState s) {
        boolean now = !s.combat.hostiles.isEmpty();
        if (now) foe = foe(s);
        else if (fighting && foe != null) StoryEvents.raise(s, StoryEvent.ENCOUNTER_ENDED, foe);
        fighting = now;
    }

    private static String foe(GameState s) {
        for (Hostile h : s.combat.hostiles.all()) return h.faction.key();
        return null;
    }

    private static int voidExtra(GameState s) {
        String faction = adaptiveFaction();
        if (faction.isEmpty()) return 0;
        return s.combat.threat.extraInterceptors(HostileRules.get().faction(faction));
    }

    private static String adaptiveFaction() {
        return DefenceRules.get().adaptive().faction();
    }
}
