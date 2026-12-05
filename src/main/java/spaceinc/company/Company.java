package spaceinc.company;

import spaceinc.config.CompanyRules;
import spaceinc.game.GameState;

import java.util.List;
import java.util.Random;

/**
 * The player's company: its name, livery, rank and contracts. Rank is earned once and never
 * lost; a loaded game is ranked by what it already has, without a fuss.
 */
public final class Company {
    /** No livery chosen: drones and structures keep their own colours. */
    public static final int NO_LIVERY = -1;

    public final CompanyRules rules;
    public final Contracts contracts;
    public final Campaigns campaigns;
    public final CompanyRank ranking;
    private String name;
    private int livery = NO_LIVERY;
    /** The rank at which the name and livery were offered, so they are offered once. */
    private boolean liveryOffered;

    public Company() {
        this(CompanyRules.get(), new Random());
    }

    public Company(CompanyRules rules, Random random) {
        this.rules = rules;
        this.contracts = new Contracts(rules.contracts(), random);
        this.campaigns = new Campaigns(spaceinc.config.CampaignRules.get());
        this.ranking = new CompanyRank(rules.ranks());
        this.name = rules.livery().defaultName();
    }

    /**
     * What a save keeps of the company.
     *
     * @param rank 1 for the first rank; 0 in an older save, which is ranked on load
     */
    public record Saved(int rank, String name, int livery, boolean liveryOffered, int completed, int nextId,
                        List<Contract> contracts) {
        public static final Saved NONE = new Saved(0, "", NO_LIVERY, false, 0, 1, List.of());
    }

    public Saved saved() {
        return new Saved(ranking.rank(), name, livery, liveryOffered, contracts.completed(), contracts.nextId(),
            List.copyOf(contracts.held()));
    }

    public void restore(Saved saved) {
        ranking.restore(Math.max(1, saved.rank()));
        name = saved.name().isBlank() ? rules.livery().defaultName() : saved.name();
        livery = saved.livery() >= 0 && saved.livery() < rules.livery().liveries().size() ? saved.livery() : NO_LIVERY;
        liveryOffered = saved.liveryOffered();
        contracts.restore(saved.contracts(), saved.completed(), saved.nextId());
    }

    /** A contract restored from a save. */
    public static Contract contract(ContractTerms terms, double deadline, int progress, boolean warned) {
        return new Contract(terms, deadline, progress, warned);
    }

    public int rank() {
        return ranking.rank();
    }

    public String rankName() {
        return ranking.name(ranking.rank());
    }

    public String name() {
        return name;
    }

    /** Sets the company's name, trimmed, its spaces single, and cut to the longest allowed; a blank name keeps the old one. */
    public void rename(String newName) {
        String trimmed = newName.trim().replaceAll("\\s+", " ").toUpperCase(java.util.Locale.ROOT);
        if (trimmed.isEmpty()) return;
        int most = rules.livery().nameLength();
        name = trimmed.length() > most ? trimmed.substring(0, most) : trimmed;
    }

    public int livery() {
        return livery;
    }

    /** The chosen livery's colours, or null if none is chosen. */
    public CompanyRules.Colours colours() {
        return livery == NO_LIVERY ? null : rules.livery().liveries().get(livery);
    }

    public void chooseLivery(int index) {
        if (index >= 0 && index < rules.livery().liveries().size()) livery = index;
    }

    /** True if the name and livery can be chosen: the company has reached the livery rank. */
    public boolean canChooseLivery() {
        return rank() >= rules.livery().liveryRank();
    }

    /** True the first time the company may choose its livery; after that, false. */
    public boolean offerLivery() {
        if (liveryOffered || !canChooseLivery()) return false;
        liveryOffered = true;
        return true;
    }

    /** The share of a xenon tank the jump drive uses at the company's rank. */
    public double jumpTankShare() {
        return ranking.jumpTankShare();
    }

    /** The game has begun: an older save is ranked by what it already has, without a rank-up. */
    public void settle(GameState s) {
        ranking.settle(s, contracts.completed());
        if (canChooseLivery() && livery != NO_LIVERY) liveryOffered = true;
    }

    /** Once a second or so: contracts run out, campaigns move on, and the company may rank up. */
    public void update(GameState s) {
        contracts.update(s);
        campaigns.update(s);
        ranking.update(s, contracts.completed());
        if (offerLivery()) {
            s.storyWindows.companyCardOpen = true;
            s.storyWindows.nameInput = name;
        }
    }
}
