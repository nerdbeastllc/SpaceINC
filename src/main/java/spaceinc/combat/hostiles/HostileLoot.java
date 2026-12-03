package spaceinc.combat.hostiles;

import spaceinc.combat.Wreck;
import spaceinc.config.ThreatRules;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import java.util.Map;

/**
 * What a hostile leaves: a wreck of salvage, the Federation's bounty in the core, what it
 * stole, returned to the ship or the structure it came from, and now and then a mod or
 * blueprint ({@link KillDrops}).
 */
final class HostileLoot {
    private HostileLoot() {}

    static void destroyed(GameState s, Hostile h) {
        s.combat.fx.explosion(h.position, 1.2f + h.signature() * 0.5f);
        Wreck.Site site = new Wreck.Site(s.currentSystemId, h.position, h.hull.key());
        Wreck wreck = s.combat.wrecks.leave(site, h.hull.loot().salvage(), s.playClock.seconds());
        forget(s, h, wreck.toTarget());
        s.combat.heat.cool(s, s.currentSystemId, ThreatRules.get().hull(h.hull.key()).heatDrop());
        int bounty = bounty(s, h);
        s.credits += bounty;
        int returned = returnLoot(s, h) + h.goods.giveBack(s);
        String found = KillDrops.give(s, KillDrops.roll(h, HostileSpawner.tier(s), s.combat.random));
        s.setStatus(destroyedMessage(h, bounty, returned) + found);
        StoryEvents.raise(s, StoryEvent.HOSTILE_KILLED, h.faction.key());
        if (bounty > 0) StoryEvents.raise(s, StoryEvent.BOUNTY_PAID);
    }

    /** A hostile that ran keeps what it stole. */
    static void departed(GameState s, Hostile h) {
        forget(s, h, null);
        int stolen = stolen(h) + h.goods.units();
        String what = stolen == 0 ? "" : " WITH " + stolen + " STOLEN UNITS";
        s.setStatus(h.name() + " LEFT THE SYSTEM" + what);
    }

    /** Lets go of a hostile that is no longer there, selecting its wreck if it was selected. */
    private static void forget(GameState s, Hostile h, TargetInfo replacement) {
        if (s.combat.lock.isOn(h)) s.combat.lock.clear();
        if (s.selectedTarget != null && s.selectedTarget.combatTarget == h) s.selectedTarget = replacement;
    }

    /** The Federation pays for kills in its own core systems only. */
    static int bounty(GameState s, Hostile h) {
        return s.starSystem.isCoreFederation ? h.hull.loot().bounty() : 0;
    }

    /** Puts the stolen ore back in the ship's hold, as much as fits. @return the units returned */
    static int returnLoot(GameState s, Hostile h) {
        int returned = 0;
        for (Map.Entry<MineralRegistry.OreType, Integer> entry : h.loot.entrySet()) {
            if (s.ship.inventory.addOrStack(entry.getKey().item, entry.getValue())) returned += entry.getValue();
        }
        h.loot.clear();
        return returned;
    }

    static String destroyedMessage(Hostile h, int bounty, int returned) {
        StringBuilder message = new StringBuilder(h.name()).append(" DESTROYED");
        if (bounty > 0) message.append(" +").append(bounty).append(" CR BOUNTY");
        if (returned > 0) message.append(", ").append(returned).append(" STOLEN UNITS RECOVERED");
        return message.toString();
    }

    private static int stolen(Hostile h) {
        return h.loot.values().stream().mapToInt(Integer::intValue).sum();
    }
}
