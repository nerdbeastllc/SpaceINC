package spaceinc.story;

import spaceinc.config.ItemCatalog;
import spaceinc.config.SurvivalRules;
import spaceinc.game.GameState;
import spaceinc.ship.ShipTanks;

/**
 * Notices the oxygen and hydrogen in the hold running low, so LEDGER can say so: once each time
 * a supply falls under a mark, and again only after it has been brought back up past it.
 */
final class SupplyWatch {
    /** How bad a supply is, from fine to the worst mark it is under. */
    private int oxygen;
    private int hydrogen;

    /**
     * A game begins with every supply counted as fine, so a game loaded with little left is
     * warned straight away.
     */
    void settle() {
        oxygen = 0;
        hydrogen = 0;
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
    }

    /** 0 at or above the low mark, 1 under it, 2 under the critical mark. */
    private static int level(int units, int low, int critical) {
        if (units < critical) return 2;
        return units < low ? 1 : 0;
    }
}
