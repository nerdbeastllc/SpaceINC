package spaceinc.config;

import java.util.List;
import java.util.Map;

/**
 * The company, as config/company.yaml sets it out: the contracts posted on station boards,
 * the company's ranks and its liveries.
 */
public record CompanyRules(Contracts contracts, List<Rank> ranks, Livery livery) {
    private static final CompanyRules INSTANCE = CompanyConfigLoader.load("/config/company.yaml");

    public static CompanyRules get() {
        return INSTANCE;
    }

    /** What a contract asks for. */
    public enum Type {
        DELIVERY, CONSTRUCTION, BOUNTY, OUTPOST, SURVEY, SALVAGE, ESCORT;

        /** True if goods are handed in at a station to meet it: a delivery, or data cores for a salvage. */
        public boolean handsIn() {
            return this == DELIVERY || this == SALVAGE;
        }
    }

    /** Small contracts are open to everyone; large ones need a higher rank and pay more. */
    public enum Size { SMALL, LARGE }

    /**
     * The contract boards.
     *
     * @param boardSize      the fewest and most offers on a board
     * @param refreshMinutes how often one offer on a board is replaced
     * @param tracked        the most contracts the company can hold at once
     * @param warnMinutes    LEDGER warns when a contract has this long left
     * @param failStanding   standing lost with the poster for a failed or abandoned contract
     */
    public record Contracts(int[] boardSize, double refreshMinutes, int tracked, double warnMinutes,
                            double failStanding, Map<String, Poster> posters, List<Template> templates) {
        public Poster poster(String key) {
            return posters.get(key);
        }
    }

    /**
     * Who posts contracts.
     *
     * @param core     true if it posts at Federation core stations, false at frontier ones
     * @param faction  whose standing its contracts move, or null for none
     * @param payShare its pay, as a share of the usual
     * @param standing standing its contracts give, by size
     */
    public record Poster(String key, String name, boolean core, String faction, double payShare,
                         Map<Size, Double> standing) {
        public double standingFor(Size size) {
            return standing.getOrDefault(size, 0.0);
        }
    }

    /**
     * What one kind of contract asks and pays.
     *
     * @param rank    the least company rank that is offered it
     * @param minutes the shortest and longest time limit
     * @param picks   items for a delivery, structure types for a construction
     * @param amount  the lowest and highest goods value for a delivery, kills for a bounty, signals for a
     *                survey or data cores for a salvage
     * @param markup  pay as a share of the goods' or parts' market value
     * @param perKill pay for each kill in a bounty, or each signal in a survey
     * @param fee     paid on top of the rest
     * @param briefs  what the poster writes, one picked at random
     */
    public record Template(String id, String poster, Type type, Size size, int rank, double[] minutes,
                           List<String> picks, double[] amount, double markup, double perKill, double fee,
                           List<String> briefs) {}

    /**
     * One company rank.
     *
     * @param needs         any one of these earns it; none means it cannot be earned yet
     * @param jumpTankShare the share of a xenon tank the jump drive uses from this rank, or 0 to keep the last
     */
    public record Rank(String name, List<Need> needs, double jumpTankShare) {
        public boolean earnable() {
            return !needs.isEmpty();
        }
    }

    /**
     * What earns a rank: every part at once.
     *
     * @param mission in STORY, a story mission that must be done too, or null; FREE PLAY ignores it
     * @param ready   what the factions window says once the rest is met and the mission is not yet done
     */
    public record Need(int contracts, int structures, double netWorth, int settlements, int campaigns,
                       String mission, String ready) {
        public Need(int contracts, int structures, double netWorth, int settlements, int campaigns) {
            this(contracts, structures, netWorth, settlements, campaigns, null, null);
        }

        /** True if it asks for nothing at all. */
        public boolean isEmpty() {
            boolean counts = contracts <= 0 && structures <= 0 && settlements <= 0 && campaigns <= 0;
            return counts && netWorth <= 0 && mission == null;
        }
    }

    /**
     * The company's name and colours.
     *
     * @param liveryRank the rank at which the name and livery are chosen
     */
    public record Livery(String defaultName, int nameLength, int liveryRank, List<Colours> liveries) {}

    /** A livery: hull colour and trim, red, green and blue. */
    public record Colours(String name, float[] primary, float[] trim) {}
}
