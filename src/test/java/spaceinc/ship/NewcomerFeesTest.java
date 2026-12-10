package spaceinc.ship;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Before rank 2 a disabled ship's tow costs at most 5,000 CR, and hull repairs 2 CR a point. */
class NewcomerFeesTest {
    private GameState game;

    @BeforeEach
    void aRichNewCompany() {
        game = TestGames.sol();
        game.credits = 100_000;
        game.ship.hitpoints.restore(0.0, 100.0);
    }

    @Test
    void aNewCompanyPaysAtMostFiveThousandForATow() {
        assertTrue(NewcomerFees.applies(game));
        assertEquals(5_000, DisabledShip.towFee(game));
    }

    @Test
    void aPoorNewCompanyStillPaysOnlyAQuarter() {
        game.credits = 8_000;

        assertEquals(2_000, DisabledShip.towFee(game));
    }

    @Test
    void aNewCompanyPaysTwoCreditsAHullPoint() {
        assertEquals(200, StationRepair.fullCost(game));
    }

    @Test
    void atRankTwoTheUsualFeesApply() {
        game.company.ranking.reach(game, 2);

        assertFalse(NewcomerFees.applies(game));
        assertEquals(25_000, DisabledShip.towFee(game));
        assertEquals(500, StationRepair.fullCost(game));
    }
}
