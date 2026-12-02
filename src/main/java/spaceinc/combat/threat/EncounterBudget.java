package spaceinc.combat.threat;

import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.config.CombatRules;
import spaceinc.config.HostileRules;
import spaceinc.config.ThreatRules;
import spaceinc.game.Difficulty;
import spaceinc.game.GameState;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * How big an encounter is: a budget in points that grows slowly with play time, with how
 * busy the player has been in the system and with their wealth, capped for the tier; and
 * the squad that budget buys.
 */
public final class EncounterBudget {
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
        return budget(s, s.currentSystemId);
    }

    /** The budget of an encounter in any system, by its tier and heat. */
    static double budget(GameState s, String systemId) {
        int tier = CombatRules.get().tierOf(s.galaxyMap.findById(systemId));
        double calm = HostileRules.get().timing().calm().calmMinutes() * s.settings.difficulty().calm;
        double ramp = ramp(s.playClock.minutes(), calm, ThreatRules.get().pacing().rampHours());
        Pressure pressure = new Pressure(ramp, s.combat.heat.of(systemId), NetWorth.factor(s));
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
     * The scavengers' hulls a budget buys: skiffs, and raiders where the tier allows. A squad
     * is never smaller than the tier's least, so even a small budget brings someone.
     */
    public static List<String> squad(double budget, HostileRules.Squad size, Random random) {
        List<String> hulls = new ArrayList<>(List.of(HostileSpawner.SKIFF));
        if (HostileRules.get().hulls().containsKey(HostileSpawner.RAIDER)) hulls.add(HostileSpawner.RAIDER);
        return buy(budget, size, hulls, random);
    }

    /** The hulls a budget buys from a faction's, as {@link #squad(double, HostileRules.Squad, Random)}. */
    public static List<String> squad(double budget, HostileRules.Squad size, HostileRules.Faction faction, Random random) {
        List<String> bought = faction.hulls().stream()
            .filter(key -> HostileRules.get().hull(key).role().isBought()).toList();
        return buy(budget, size, bought, random);
    }

    /**
     * Buys as many ships as the budget pays for within the squad size: the cheapest hull,
     * or now and then (up to the tier's limit) one of the bigger ones it can afford.
     */
    static List<String> buy(double budget, HostileRules.Squad size, List<String> hulls, Random random) {
        ThreatRules rules = ThreatRules.get();
        String cheapest = hulls.stream().min(java.util.Comparator.comparingInt(h -> rules.hull(h).cost())).orElseThrow();
        int cheap = rules.hull(cheapest).cost();
        int biggerLeft = size.raiders();
        double left = budget;
        List<String> bought = new ArrayList<>();
        while (bought.size() < size.max() && left >= cheap) {
            String bigger = bigger(hulls, cheapest, left, random);
            boolean takeBigger = biggerLeft > 0 && bigger != null && random.nextBoolean();
            String hull = takeBigger ? bigger : cheapest;
            bought.add(hull);
            left -= rules.hull(hull).cost();
            if (takeBigger) biggerLeft--;
        }
        while (bought.size() < Math.max(1, size.min())) bought.add(cheapest);
        return bought;
    }

    /** One of the hulls dearer than the cheapest that the budget left affords, or null; a pick only when there are several. */
    private static String bigger(List<String> hulls, String cheapest, double left, Random random) {
        ThreatRules rules = ThreatRules.get();
        List<String> affordable = hulls.stream()
            .filter(h -> !h.equals(cheapest) && rules.hull(h).cost() <= left).toList();
        if (affordable.isEmpty()) return null;
        return affordable.size() == 1 ? affordable.get(0) : affordable.get(random.nextInt(affordable.size()));
    }
}
