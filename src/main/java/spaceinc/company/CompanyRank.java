package spaceinc.company;

import spaceinc.combat.threat.NetWorth;
import spaceinc.config.CompanyRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.Settlements;

import java.util.List;

/**
 * The company's rank, from 1 up: earned by contracts completed, structures built and net worth,
 * as config/company.yaml says, and never lost. A rank-up is announced with a banner and comms.
 */
public final class CompanyRank {
    /** How often, in seconds of play, the needs are looked at. */
    static final double CHECK_SECONDS = 2.0;
    /** How long the rank-up banner stays up. */
    public static final double BANNER_SECONDS = 8.0;
    /** What a rank-up's subject starts with; the rank number follows, as RANK_2. */
    public static final String SUBJECT = "RANK_";

    private final List<CompanyRules.Rank> ranks;
    private int rank = 1;
    private double nextCheck;
    private double bannerUntil = -1.0;

    CompanyRank(List<CompanyRules.Rank> ranks) {
        this.ranks = ranks;
    }

    public int rank() {
        return rank;
    }

    /** The name of a rank, counting from 1. */
    public String name(int number) {
        return ranks.get(Math.max(1, Math.min(number, ranks.size())) - 1).name();
    }

    /** The ranks, lowest first. */
    public List<CompanyRules.Rank> ranks() {
        return ranks;
    }

    void restore(int saved) {
        rank = Math.min(saved, ranks.size());
        nextCheck = 0.0;
        bannerUntil = -1.0;
    }

    /** True while the rank-up banner is up. */
    public boolean bannerShowing(GameState s) {
        return s.playClock.seconds() < bannerUntil;
    }

    /** The share of a xenon tank the jump drive uses: the last one set at or below the rank, else all of it. */
    double jumpTankShare() {
        double share = 1.0;
        for (int i = 0; i < rank; i++) {
            if (ranks.get(i).jumpTankShare() > 0.0) share = ranks.get(i).jumpTankShare();
        }
        return share;
    }

    /**
     * Ranks a game by what it has, quietly: for a loaded or new game. A save that already holds a rank
     * whose need names a story mission has that mission counted as done, as it was earned before the
     * mission was needed.
     */
    void settle(GameState s, int contracts) {
        for (int i = 0; i < rank; i++) {
            ranks.get(i).needs().stream().map(CompanyRules.Need::mission).filter(java.util.Objects::nonNull)
                .forEach(s.story.missions::settle);
        }
        rank = Math.max(rank, earned(s, contracts));
        nextCheck = s.playClock.seconds() + CHECK_SECONDS;
    }

    /** Looks at the needs every couple of seconds, and ranks up if the next rank is earned. */
    void update(GameState s, int contracts) {
        double now = s.playClock.seconds();
        if (now < nextCheck) return;
        nextCheck = now + CHECK_SECONDS;
        reach(s, earned(s, contracts));
    }

    /** The company is given a rank, as by a story mission, and it is announced; a lower one changes nothing. */
    public void reach(GameState s, int number) {
        if (number <= rank) return;
        rank = Math.min(number, ranks.size());
        bannerUntil = s.playClock.seconds() + BANNER_SECONDS;
        s.setStatus("COMPANY RANK " + rank + ": " + name(rank));
        StoryEvents.raise(s, StoryEvent.RANK_UP, SUBJECT + rank);
    }

    /**
     * The highest rank whose needs are met, climbing only while each rank in turn is earned; a rank
     * the company already holds counts as earned, as rank is never lost.
     */
    int earned(GameState s, int contracts) {
        Progress now = Progress.of(s, contracts);
        int reached = 1;
        for (int i = 1; i < ranks.size() && (i < rank || met(s, ranks.get(i), now)); i++) reached = i + 1;
        return reached;
    }

    private static boolean met(GameState s, CompanyRules.Rank rank, Progress now) {
        return rank.needs().stream().anyMatch(need -> now.meets(need) && missionDone(s, need));
    }

    /** True if the need names no mission, or the game has no story, or the mission is done. */
    public static boolean missionDone(GameState s, CompanyRules.Need need) {
        return need.mission() == null || !s.mode.hasStory() || s.story.missions.isDone(need.mission());
    }

    /** True if one of a rank's needs is met, apart from any mission it names. */
    public boolean ready(GameState s, int number) {
        if (number < 1 || number > ranks.size()) return false;
        Progress now = Progress.of(s, s.company.contracts.completed());
        return ranks.get(number - 1).needs().stream().anyMatch(now::meets);
    }

    /** What the company has done so far, as the ranks measure it. */
    public record Progress(int contracts, int structures, double netWorth, int settlements, int campaigns) {
        public static Progress of(GameState s, int contracts) {
            int built = 0;
            for (PlayerStructure ps : s.playerStructures) {
                if (!ps.proto) built++;
            }
            return new Progress(contracts, built, NetWorth.of(s), Settlements.all(s).size(), s.company.campaigns.won().size());
        }

        public boolean meets(CompanyRules.Need need) {
            boolean business = contracts >= need.contracts() && structures >= need.structures() && netWorth >= need.netWorth();
            return business && settlements >= need.settlements() && campaigns >= need.campaigns();
        }
    }
}
