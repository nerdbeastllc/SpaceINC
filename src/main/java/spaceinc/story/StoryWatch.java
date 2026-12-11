package spaceinc.story;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.config.CombatRules;
import spaceinc.config.DefenceRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.ui.inventory.StorageWindow;
import spaceinc.world.GalaxyMap;
import spaceinc.world.StarSystem;

/**
 * Notices changes that have no single place in the code to raise an event from: first
 * contact, the end of a fight, the Void adapting to the player's escapes, and the ship
 * finding a fabrication yard.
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
        noticeAdapting(s);
        noticeFactories(s);
    }

    /**
     * The Void adapting is remarked on only where the Void flies: an escape into safer space is
     * kept until the ship is back among them, and forgotten if the Void forgets it first.
     */
    private void noticeAdapting(GameState s) {
        if (!adaptingFactionFliesHere(s)) return;
        int extra = voidExtra(s);
        if (extra > voidExtra) StoryEvents.raise(s, StoryEvent.VOID_ADAPTING, adaptiveFaction());
        voidExtra = extra;
    }

    private static boolean adaptingFactionFliesHere(GameState s) {
        String faction = adaptiveFaction();
        GalaxyMap.SystemNode here = s.galaxyMap.findById(s.currentSystemId);
        if (faction.isEmpty() || here == null) return false;
        return HostileRules.get().faction(faction).flies(CombatRules.get().tierOf(here));
    }

    /** A fabrication yard is found once it is selected, or the ship comes close enough to trade with it. */
    private static void noticeFactories(GameState s) {
        for (StarSystem.MarketStation st : s.starSystem.marketStations) {
            if (st.isFactory && isFound(s, st)) s.story.found.add(st.id);
        }
    }

    private static boolean isFound(GameState s, StarSystem.MarketStation st) {
        boolean selected = s.selectedTarget != null && s.selectedTarget.marketStation == st;
        return selected || s.ship.position.distance(st.position) <= StorageWindow.TRANSFER_RANGE;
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
