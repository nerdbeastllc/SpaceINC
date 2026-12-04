package spaceinc.company;

import spaceinc.config.CompanyRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The company's rank, name and livery. */
class CompanyTest {
    private final GameState s = TestGames.sol();
    private final Company company = s.company;

    private void runFor(double seconds) {
        for (double t = 0.0; t < seconds; t += 1.0) {
            s.playClock.restore(s.playClock.seconds() + 1.0);
            company.update(s);
        }
    }

    @Test
    void aNewGameIsASoleTrader() {
        StoryEvents.begin(s, StoryEvent.NEW_GAME);

        assertEquals(1, company.rank());
        assertEquals("SOLE TRADER", company.rankName());
        assertEquals(1.0, company.jumpTankShare());
        assertFalse(company.canChooseLivery());
    }

    @Test
    void netWorthEarnsALicenceWithABannerAndTheCompanyCard() {
        StoryEvents.begin(s, StoryEvent.NEW_GAME);
        s.credits += 600_000;

        runFor(3.0);

        assertEquals(2, company.rank());
        assertTrue(company.ranking.bannerShowing(s));
        assertTrue(s.storyWindows.companyCardOpen);
        assertEquals(company.name(), s.storyWindows.nameInput);
        runFor(CompanyRank.BANNER_SECONDS + 1.0);
        assertFalse(company.ranking.bannerShowing(s));
    }

    @Test
    void aRichLoadedGameIsRankedQuietly() {
        s.credits += 600_000;

        StoryEvents.begin(s, StoryEvent.LOAD_GAME);

        assertEquals(2, company.rank());
        assertFalse(company.ranking.bannerShowing(s));
    }

    @Test
    void rankIsNeverLost() {
        s.credits += 600_000;
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.credits = 0;

        runFor(5.0);

        assertEquals(2, company.rank());
    }

    @Test
    void aCharterLeavesAQuarterTankAfterAJump() {
        company.restore(new Company.Saved(3, "", Company.NO_LIVERY, false, 10, 1, List.of()));

        assertEquals(0.75, company.jumpTankShare(), 1e-9);
        assertEquals("CHARTER COMPANY", company.rankName());
    }

    @Test
    void aNameIsUpperCasedTrimmedAndCut() {
        company.rename("   ");
        assertEquals("SPACEINC", company.name());

        company.rename("  acme   haulage and sons of the outer belt  ");
        assertEquals(s.company.rules.livery().nameLength(), company.name().length());
        assertTrue(company.name().startsWith("ACME HAULAGE"));
    }

    @Test
    void theLiveryIsOfferedOnceAndKeptThroughASave() {
        company.restore(new Company.Saved(2, "", Company.NO_LIVERY, false, 0, 1, List.of()));
        assertTrue(company.offerLivery());
        assertFalse(company.offerLivery());

        company.chooseLivery(3);
        company.chooseLivery(99);
        CompanyRules.Colours colours = company.colours();
        Company loaded = new Company();
        loaded.restore(company.saved());

        assertEquals(3, loaded.livery());
        assertEquals(colours.name(), loaded.colours().name());
        assertFalse(loaded.offerLivery());
    }

    @Test
    void anOldSaveIsASoleTraderNamedSpaceinc() {
        company.restore(Company.Saved.NONE);

        assertEquals(1, company.rank());
        assertEquals("SPACEINC", company.name());
        assertEquals(Company.NO_LIVERY, company.livery());
    }
}
