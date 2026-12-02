package spaceinc;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * How big an encounter is: a budget in points that grows slowly with play time, with how
 * busy the player has been in the system and with their wealth, capped for the tier; and
 * the squad that budget buys.
 */
final class EncounterBudget {
    /** At the start of the ramp a budget is this share of the tier's base. */
    static final double RAMP_START = 0.6;
    /** Harassment comes with this share of the full budget. */
    static final double HARASSMENT_SHARE = 0.5;

    private EncounterBudget() {}

    /** What pressure play time has built, from 0 when the calm ends to 1 after the ramp, eased at both ends. */
    static double ramp(double playMinutes, double calmMinutes, double rampHours) {
        double x = Math.max(0.0, Math.min(1.0, (playMinutes - calmMinutes) / (60.0 * rampHours)));
        return x * x * (3.0 - 2.0 * x);
    }

    /** The budget of a full encounter in the current system now. */
    static double budget(GameState s) {
        int tier = HostileSpawner.tier(s);
        double calm = HostileRules.get().timing().calm().calmMinutes() * s.settings.difficulty().calm;
        double ramp = ramp(s.playClock.minutes(), calm, ThreatRules.get().pacing().rampHours());
        Pressure pressure = new Pressure(ramp, s.combat.heat.of(s.currentSystemId), NetWorth.factor(s));
        return budget(ThreatRules.get().tier(tier), pressure, s.settings.difficulty());
    }

    /** What makes an encounter bigger: play time, the system's heat and the player's wealth. */
    record Pressure(double ramp, double heat, double wealthFactor) {}

    static double budget(ThreatRules.TierThreat tier, Pressure p, Difficulty difficulty) {
        double budget = tier.base() * (RAMP_START + (1.0 - RAMP_START) * p.ramp()) * (1.0 + p.heat() / SystemHeat.MAX)
            * p.wealthFactor() * difficulty.budget;
        return Math.min(tier.cap(), budget);
    }

    /**
     * The hulls a budget buys: as many ships as it pays for within the tier's squad size,
     * some of them raiders where the tier allows. A squad is never smaller than the tier's
     * least, so even a small budget brings someone.
     */
    static List<String> squad(double budget, HostileRules.Squad size, Random random) {
        ThreatRules rules = ThreatRules.get();
        int skiff = rules.hull(HostileSpawner.SKIFF).cost();
        int raider = rules.hull(HostileSpawner.RAIDER).cost();
        boolean raidersFlown = HostileRules.get().hulls().containsKey(HostileSpawner.RAIDER);
        int raidersLeft = raidersFlown ? size.raiders() : 0;
        double left = budget;
        List<String> hulls = new ArrayList<>();
        while (hulls.size() < size.max() && left >= skiff) {
            boolean takeRaider = raidersLeft > 0 && left >= raider && random.nextBoolean();
            hulls.add(takeRaider ? HostileSpawner.RAIDER : HostileSpawner.SKIFF);
            left -= takeRaider ? raider : skiff;
            if (takeRaider) raidersLeft--;
        }
        while (hulls.size() < Math.max(1, size.min())) hulls.add(HostileSpawner.SKIFF);
        return hulls;
    }
}
