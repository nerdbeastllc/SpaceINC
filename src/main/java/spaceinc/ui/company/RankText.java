package spaceinc.ui.company;

import spaceinc.company.CompanyRank;
import spaceinc.config.CompanyRules;
import spaceinc.game.GameState;
import spaceinc.structures.Settlements;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** What the next rank needs, and how far the company has got: "NEXT: CHARTER COMPANY · CONTRACTS 3 / 10 · ...". */
final class RankText {
    /** FREE PLAY's top rank: the last, Sovereign Charter, needs an ending. */
    static final int FREE_PLAY_TOP = 5;

    private RankText() {}

    static String next(GameState s) {
        CompanyRank ranking = s.company.ranking;
        int next = ranking.rank() + 1;
        int top = s.mode.hasStory() ? ranking.ranks().size() : FREE_PLAY_TOP;
        if (next > top) return "THE HIGHEST RANK. THERE IS NOWHERE LEFT TO CLIMB.";
        CompanyRules.Rank rank = ranking.ranks().get(next - 1);
        if (!rank.earnable()) return "NEXT: " + rank.name() + " · " + unearnable(s, next);
        CompanyRank.Progress now = CompanyRank.Progress.of(s, s.company.contracts.completed());
        List<String> ways = new ArrayList<>();
        for (CompanyRules.Need need : rank.needs()) {
            ways.add(waiting(s, need, now) ? need.ready() : need(need, now) + founding(s, need, now));
        }
        return "NEXT: " + rank.name() + " · " + String.join(" · OR ", ways);
    }

    /** What a rank with no needs waits for: the story's top rank comes with the directive's ending. */
    static String unearnable(GameState s, int rank) {
        return s.mode.hasStory() && rank == s.company.ranking.ranks().size() ? "CHOOSE THE DIRECTIVE'S ENDING" : "NOT OPEN YET";
    }

    /** True once a need is met but for its story mission, which says something of its own while it waits. */
    static boolean waiting(GameState s, CompanyRules.Need need, CompanyRank.Progress now) {
        return need.ready() != null && now.meets(need) && !CompanyRank.missionDone(s, need);
    }

    /** What founding a settlement still waits on, when a need asks for one: " · NEEDS: FRIENDLY WITH THE HOLDOUTS (14 / 20)". */
    static String founding(GameState s, CompanyRules.Need need, CompanyRank.Progress now) {
        if (need.settlements() <= now.settlements()) return "";
        String standing = Settlements.standingNeeded(s);
        return standing == null ? "" : " · NEEDS: " + standing;
    }

    static String need(CompanyRules.Need need, CompanyRank.Progress now) {
        List<String> parts = new ArrayList<>();
        if (need.contracts() > 0) parts.add("CONTRACTS " + Math.min(now.contracts(), need.contracts()) + " / " + need.contracts());
        if (need.structures() > 0) parts.add("STRUCTURES " + Math.min(now.structures(), need.structures()) + " / " + need.structures());
        if (need.netWorth() > 0) parts.add("NET WORTH " + money(Math.min(now.netWorth(), need.netWorth())) + " / " + money(need.netWorth()));
        if (need.settlements() > 0) {
            parts.add("SETTLEMENTS " + Math.min(now.settlements(), need.settlements()) + " / " + need.settlements());
        }
        if (need.campaigns() > 0) parts.add("CAMPAIGNS " + Math.min(now.campaigns(), need.campaigns()) + " / " + need.campaigns());
        return String.join(", ", parts);
    }

    /** "850K CR", "1.2M CR". */
    static String money(double credits) {
        if (credits >= 1_000_000) return String.format(Locale.ROOT, "%.1fM CR", credits / 1_000_000);
        if (credits >= 1_000) return String.format(Locale.ROOT, "%.0fK CR", credits / 1_000);
        return String.format(Locale.ROOT, "%.0f CR", credits);
    }
}
