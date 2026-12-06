package spaceinc.ui.company;

import spaceinc.company.Company;
import spaceinc.game.GameMode;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The next rank's line: FREE PLAY tops out at Frontier Power, since the last rank needs an ending. */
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
}
