package spaceinc.config;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Which ores bodies hold and how pure they are, as config/deposits.yaml sets them out. Ores are
 * named by their config keys; the loader checks every one is an ore.
 */
public record DepositRules(Purity purity, double yieldBase, Rare rare, Map<String, List<String>> pools,
                           Star stars, Map<String, List<Fixed>> named, Giants giants, Draw planets,
                           Draw moonDefault, Map<Integer, Draw> moonTypes, Map<String, Draw> asteroids) {
    private static final class Holder {
        private static final DepositRules INSTANCE = DepositConfigLoader.load("/config/deposits.yaml");
    }

    public static DepositRules get() {
        return Holder.INSTANCE;
    }

    /** The purity range drawn ores get in each region. */
    public record Purity(Range core, Range frontier) {
        public Range of(boolean isCoreFederation) {
            return isCoreFederation ? core : frontier;
        }
    }

    public record Range(int min, int max) {}

    /**
     * @param coreKeep     the chance a rare ore drawn for a core body is kept
     * @param frontierKeep the same on the frontier
     */
    public record Rare(Set<String> ores, double coreKeep, double frontierKeep, int coreMaxPercent) {
        public double keepChance(boolean isCoreFederation) {
            return isCoreFederation ? coreKeep : frontierKeep;
        }
    }

    /** A star's ores, all at the region's purity. */
    public record Star(int corePurity, int frontierPurity, List<Share> ores) {}

    public record Share(String ore, int percent) {}

    /** A named body's ore, at its own purity. */
    public record Fixed(String ore, int percent, int purity) {}

    /** Gas and ice giants: their ores at the region's purity plus each ore's bonus. */
    public record Giants(Set<Integer> types, int corePurity, int frontierPurity, List<Bonus> ores) {}

    public record Bonus(String ore, int percent, int bonus) {}

    /** How many ores a body draws, and from which pool. */
    public record Draw(String pool, int ores) {}

    public Draw moonDraw(int planetType) {
        return moonTypes.getOrDefault(planetType, moonDefault);
    }
}
