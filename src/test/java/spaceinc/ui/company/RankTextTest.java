package spaceinc.ui.company;

import spaceinc.company.Company;
import spaceinc.game.GameMode;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The next rank's line: FREE PLAY tops out at Frontier Power, since the last rank needs an ending; in
 * STORY, Charter Company waits for Okafor's charter once the numbers are met.
 */
class RankTextTest {
    private static GameState frontierPower(GameMode mode) {
        GameState s = TestGames.sol();
        s.mode = mode;
        s.company.restore(new Company.Saved(RankText.FREE_PLAY_TOP, "", Company.NO_LIVERY, false, 0, 1, List.of()));
        return s;
    }

    @Test
    void inStoryTheLastRankIsStillAhead() {
        assertTrue(RankText.next(frontierPower(GameMode.STORY)).startsWith("NEXT: SOVEREIGN CHARTER"));
    }

    @Test
    void inFreePlayFrontierPowerIsTheTop() {
        assertEquals("THE HIGHEST RANK. THERE IS NOWHERE LEFT TO CLIMB.", RankText.next(frontierPower(GameMode.FREE_PLAY)));
    }

    private static GameState licensed(GameMode mode, int contracts, int credits) {
        GameState s = TestGames.sol();
        s.mode = mode;
        s.company.restore(new Company.Saved(2, "", Company.NO_LIVERY, false, contracts, 1, List.of()));
        s.credits = credits;
        return s;
    }

    @Test
    void inStoryTheMetNumbersWaitForTheCharter() {
        assertEquals("NEXT: CHARTER COMPANY · OKAFOR HAS A CHARTER FOR YOU", RankText.next(licensed(GameMode.STORY, 10, 2_500_000)));
    }

    @Test
    void beforeTheNumbersAreMetTheyAreShown() {
        assertTrue(RankText.next(licensed(GameMode.STORY, 3, 0)).contains("CONTRACTS 3 / 10"));
    }
}
