package spaceinc.ui.company;

import spaceinc.company.Company;
import spaceinc.game.GameMode;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TopRankTextTest {
    @Test
    void inStoryTheTopRankSaysItComesWithTheEnding() {
        GameState s = TestGames.sol();
        s.mode = GameMode.STORY;
        s.company.restore(new Company.Saved(5, "", Company.NO_LIVERY, false, 0, 1, List.of()));

        assertEquals("NEXT: SOVEREIGN CHARTER · CHOOSE THE DIRECTIVE'S ENDING", RankText.next(s));
    }
}
