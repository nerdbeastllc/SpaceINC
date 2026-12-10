package spaceinc.story;

import spaceinc.combat.Hitpoints;
import spaceinc.config.ItemCatalog;
import spaceinc.config.SurvivalRules;
import spaceinc.game.GameState;
import spaceinc.ship.ShipTanks;

/**
 * Notices the oxygen, hydrogen and xenon in the hold running low, and the hull, so LEDGER can say
 * so: once each time one falls under a mark, and again only after it has been brought back up past
 * it. Xenon only counts in a system with no jump gate, where the drive is the only way out.
 */
final class SupplyWatch {
    /** How bad a supply is, from fine to the worst mark it is under. */
    private int oxygen;
    private int hydrogen;
    private boolean xenonLow;
    private boolean hullLow;

    /**
     * A game begins with every supply counted as fine, so a game loaded with little left is
     * warned straight away.
     */
    void settle() {
        oxygen = 0;
        hydrogen = 0;
        xenonLow = false;
        hullLow = false;
    }

    void notice(GameState s) {
        SurvivalRules.Warnings marks = ItemCatalog.get().survival.warnings();
        int oxygenUnits = ShipTanks.spareUnits(ShipTanks.Tank.OXYGEN, s.ship.inventory);
        int hydrogenUnits = ShipTanks.spareUnits(ShipTanks.Tank.HYDROGEN, s.ship.inventory);
        int oxygenNow = level(oxygenUnits, marks.lowOxygenUnits(), marks.criticalOxygenUnits());
        int hydrogenNow = level(hydrogenUnits, marks.lowHydrogenUnits(), 0);
        if (oxygenNow > oxygen) StoryEvents.raise(s, oxygenNow == 2 ? StoryEvent.OXYGEN_CRITICAL : StoryEvent.OXYGEN_LOW);
        if (hydrogenNow > hydrogen) StoryEvents.raise(s, StoryEvent.HYDROGEN_LOW);
        oxygen = oxygenNow;
        hydrogen = hydrogenNow;
        noticeXenon(s, marks);
        noticeHull(s, marks);
    }

    private void noticeXenon(GameState s, SurvivalRules.Warnings marks) {
        boolean low = s.starSystem.jumpGates.isEmpty()
            && ShipTanks.spareUnits(ShipTanks.Tank.XENON, s.ship.inventory) < marks.lowXenonUnits();
        if (low && !xenonLow) StoryEvents.raise(s, StoryEvent.XENON_LOW);
        xenonLow = low;
    }

    private void noticeHull(GameState s, SurvivalRules.Warnings marks) {
        Hitpoints.Capacity max = s.ship.capacity();
        boolean low = s.ship.hitpoints.hull(max) < max.hull() * marks.lowHullShare();
        if (low && !hullLow) StoryEvents.raise(s, StoryEvent.HULL_LOW);
        hullLow = low;
    }

    /** 0 at or above the low mark, 1 under it, 2 under the critical mark. */
    private static int level(int units, int low, int critical) {
        if (units < critical) return 2;
        return units < low ? 1 : 0;
    }
}
