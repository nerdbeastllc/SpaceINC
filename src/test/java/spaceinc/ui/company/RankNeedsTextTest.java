package spaceinc.ui.company;

import spaceinc.company.Company;
import spaceinc.game.GameState;
import spaceinc.story.StandingBand;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rank card says what founding the settlement rank 4 needs is still waiting on. */
class RankNeedsTextTest {
    private static final String HOLDOUTS = "HOLDOUTS";

    private final GameState s = TestGames.sol();

    private void atRank3With(double holdouts) {
        s.company.restore(new Company.Saved(3, "", Company.NO_LIVERY, false, 0, 1, List.of()));
        s.story.reputation.adjust(HOLDOUTS, holdouts - s.story.reputation.of(HOLDOUTS));
    }

    @Test
    void showsTheHoldoutStandingStillNeeded() {
        atRank3With(14.0);
        int friendly = (int) Math.ceil(s.story.reputation.floor(StandingBand.FRIENDLY));

        assertTrue(RankText.next(s).endsWith("SETTLEMENTS 0 / 1 · NEEDS: FRIENDLY WITH THE HOLDOUTS (14 / " + friendly + ")"),
            RankText.next(s));
    }

    @Test
    void saysNothingMoreOnceFriendly() {
        atRank3With(30.0);

        assertFalse(RankText.next(s).contains("NEEDS:"), RankText.next(s));
    }
}
