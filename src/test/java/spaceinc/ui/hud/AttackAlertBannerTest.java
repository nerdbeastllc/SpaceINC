package spaceinc.ui.hud;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class AttackAlertBannerTest {
    @Test
    void theBannerSitsBelowTheStatusBannerAndClearOfTheTargetCard() {
        GameState s = TestGames.sol();

        assertTrue(AttackAlertBanner.TOP >= 160f);
        assertTrue(AttackAlertBanner.LEFT + AttackAlertBanner.WIDTH < s.winWidth - 590f - 18f);
    }
}
