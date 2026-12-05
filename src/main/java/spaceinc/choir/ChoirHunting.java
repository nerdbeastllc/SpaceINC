package spaceinc.choir;

import spaceinc.config.ChoirRules;
import spaceinc.directive.PostGame;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import java.util.List;

/**
 * Shooting the Choir. A drifter hit scatters its herd; a drifter killed pays resin, costs standing
 * with the Holdouts and the Driftborn, adds to the choir harm tally and sends its herd fleeing. A
 * leviathan hurt sheds resin at a cost each time, and dives once its hull is low enough.
 */
final class ChoirHunting {
    private ChoirHunting() {}

    static void update(GameState s, Choir choir) {
        if (choir.herd != null) herd(s, choir);
        if (choir.leviathan != null && choir.leviathan.isUp()) leviathan(s, choir, choir.leviathan);
    }

    private static void herd(GameState s, Choir choir) {
        for (ChoirCreature d : List.copyOf(choir.herd.drifters)) {
            boolean hit = d.takeNewHits();
            if (d.isDestroyed()) killed(s, choir, d);
            else if (hit) choir.herd.scatter(choir.rules.drifters().motion());
        }
    }

    private static void killed(GameState s, Choir choir, ChoirCreature d) {
        ChoirRules.Drifters rules = choir.rules.drifters();
        choir.herd.remove(d);
        choir.herd.flee(rules.motion());
        choir.fled(s);
        s.combat.fx.explosion(d.position, 1.0f);
        forget(s, d);
        String found = ChoirHarvest.give(s, rules.kill().resin());
        charge(s, rules.kill(), 1);
        s.setStatus(d.name() + " KILLED" + found + ". THE HERD FLEES");
        StoryEvents.raise(s, StoryEvent.CHOIR_DRIFTER_KILLED, null);
        PostGame.choirHarmed(s);
    }

    /** Pays out resin for the damage done since the last shed, and dives once hurt enough. */
    private static void leviathan(GameState s, Choir choir, Leviathan l) {
        ChoirRules.Hurt hurt = choir.rules.leviathans().hurt();
        int sheds = (int) ((l.body.hitpoints().hullDamage() - l.damageShed) / hurt.damage());
        if (sheds > 0) {
            l.damageShed += sheds * hurt.damage();
            bleed(s, hurt.cost(), sheds);
        }
        if (!l.isDiving() && l.body.hullShare() < hurt.diveBelow()) dive(s, choir, l);
    }

    private static void bleed(GameState s, ChoirRules.Cost cost, int sheds) {
        String found = ChoirHarvest.give(s, cost.resin() * sheds);
        charge(s, cost, sheds);
        s.setStatus("THE LEVIATHAN BLEEDS RESIN" + found);
        StoryEvents.raise(s, StoryEvent.CHOIR_LEVIATHAN_HURT, null);
        PostGame.choirHarmed(s);
    }

    private static void dive(GameState s, Choir choir, Leviathan l) {
        l.dive(choir.rules.leviathans().cycle());
        choir.dived(s);
        forget(s, l.body);
        s.setStatus(l.body.name() + " DIVES. IT WILL NOT RISE AGAIN FOR HOURS");
        StoryEvents.raise(s, StoryEvent.CHOIR_LEVIATHAN_DIVED, null);
    }

    /** Takes what harming the Choir costs, this many times over: standing, and to the choir harm tally. */
    static void charge(GameState s, ChoirRules.Cost cost, int times) {
        cost.standing().forEach((faction, by) -> StoryEvents.standing(s, faction, by * times));
        s.wells.harm(cost.harm() * times);
    }

    /** Lets go of a creature that is dead or diving. */
    private static void forget(GameState s, ChoirCreature c) {
        if (s.combat.lock.isOn(c)) s.combat.lock.clear();
        if (s.selectedTarget != null && s.selectedTarget.combatTarget == c) s.selectedTarget = null;
    }
}
