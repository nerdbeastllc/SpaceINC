package spaceinc.items;

import spaceinc.config.DepositRules;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Draws a body's ores from a pool, by a seed, so the same body always holds the same ores. Rare ores
 * are kept less often in the core, and are at most a small share of a core body's mix.
 */
final class SeededDeposits {
    private SeededDeposits() {}

    static List<MineralRegistry.OreDeposit> draw(long seed, DepositRules.Draw draw, boolean isCoreFederation) {
        DepositRules rules = DepositRules.get();
        Random rng = new Random(seed);
        List<String> chosen = choose(rng, rules.pools().get(draw.pool()), draw.ores(),
            rules.rare().keepChance(isCoreFederation));
        int[] percents = shares(rng, chosen.size());
        if (isCoreFederation) capRare(chosen, percents, rules.rare().coreMaxPercent());
        DepositRules.Range purity = rules.purity().of(isCoreFederation);
        List<MineralRegistry.OreDeposit> result = new ArrayList<>();
        for (int i = 0; i < chosen.size(); i++) {
            int pure = purity.min() + rng.nextInt(purity.max() - purity.min() + 1);
            result.add(new MineralRegistry.OreDeposit(MineralRegistry.requireOre(chosen.get(i)), percents[i], pure));
        }
        return result;
    }

    /** Different ores from the pool; a rare one is kept only by chance, and drawn again otherwise. */
    private static List<String> choose(Random rng, List<String> pool, int count, double rareKeep) {
        List<String> chosen = new ArrayList<>();
        while (chosen.size() < count && chosen.size() < pool.size()) {
            String candidate = pool.get(rng.nextInt(pool.size()));
            if (!chosen.contains(candidate) && isKept(rng, candidate, rareKeep)) chosen.add(candidate);
        }
        return chosen;
    }

    private static boolean isKept(Random rng, String ore, double rareKeep) {
        if (rareKeep >= 1.0 || !isRare(ore)) return true;
        return rng.nextDouble() < rareKeep;
    }

    private static boolean isRare(String ore) {
        return DepositRules.get().rare().ores().contains(ore);
    }

    /** Shares that add up to 100, each at least 5 but the last. */
    private static int[] shares(Random rng, int count) {
        int[] weights = new int[count];
        int sum = 0;
        for (int i = 0; i < count; i++) {
            weights[i] = 15 + rng.nextInt(45);
            sum += weights[i];
        }
        int[] percents = new int[count];
        int assigned = 0;
        for (int i = 0; i < count; i++) {
            percents[i] = (i == count - 1) ? (100 - assigned) : Math.max(5, (weights[i] * 100) / sum);
            assigned += percents[i];
        }
        return percents;
    }

    /** Holds each rare ore to the cap; what is over goes to the biggest common ore. */
    private static void capRare(List<String> chosen, int[] percents, int cap) {
        int biggestCommon = -1;
        for (int i = 0; i < chosen.size(); i++) {
            if (!isRare(chosen.get(i)) && (biggestCommon < 0 || percents[i] > percents[biggestCommon])) biggestCommon = i;
        }
        if (biggestCommon < 0) return;
        for (int i = 0; i < chosen.size(); i++) {
            if (isRare(chosen.get(i)) && percents[i] > cap) {
                percents[biggestCommon] += percents[i] - cap;
                percents[i] = cap;
            }
        }
    }
}
