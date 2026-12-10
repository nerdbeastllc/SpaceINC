package spaceinc.items;

import spaceinc.config.DepositRules;

import java.util.List;
import java.util.Locale;

/**
 * How purity speeds mining: ore of purity p comes out at (base + p / 100) times the usual rate, as
 * config/deposits.yaml sets base. A body's rate is its ores' rates, weighted by their shares.
 */
public final class OrePurity {
    private OrePurity() {}

    public static double yieldFactor(int purityPercent) {
        return DepositRules.get().yieldBase() + purityPercent / 100.0;
    }

    /** The mix's rate, weighted by share; 1 for no ores. */
    public static double yieldFactor(List<MineralRegistry.OreDeposit> deposits) {
        if (deposits == null || deposits.isEmpty()) return 1.0;
        double weighted = 0.0;
        int shares = 0;
        for (MineralRegistry.OreDeposit d : deposits) {
            int share = Math.max(1, d.percent);
            weighted += share * yieldFactor(d.purityPercent);
            shares += share;
        }
        return weighted / shares;
    }

    /** "YIELD x1.3", as the target card shows it. */
    public static String yieldText(List<MineralRegistry.OreDeposit> deposits) {
        return String.format(Locale.ROOT, "YIELD x%.1f", yieldFactor(deposits));
    }
}
