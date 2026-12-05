package spaceinc.wells;

import spaceinc.config.WellRules;
import spaceinc.directive.Directive;
import spaceinc.directive.Eldest;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The wells once the eldest has decided: stirred, the empty wells wake; kept closed, nothing changes. */
class StirTest {
    private final WellRules rules = WellRules.get();

    /** A game in a system after Rewrite, with the eldest decided this way, or not yet decided if null. */
    private static GameState game(String systemId, Boolean stir) {
        GameState s = TestGames.in(systemId);
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        Eldest.Saved eldest = stir == null ? Eldest.Saved.NONE : new Eldest.Saved(1000.0, true, stir);
        s.directive.restore(new Directive.Saved("REWRITE", 0.0, Map.of(), eldest));
        return s;
    }

    @Test
    void anEmptyWellWakesOnlyOnceTheWellsStir() {
        WellRules.Well proxima = rules.in("PROXIMA");

        assertFalse(Stir.isLiving(game("PROXIMA", null), proxima));
        assertFalse(Stir.isLiving(game("PROXIMA", false), proxima));
        assertTrue(Stir.isLiving(game("PROXIMA", true), proxima));
        assertTrue(Stir.isLiving(game("PROXIMA", false), rules.in("RIGEL")));
        assertFalse(Stir.isLiving(game("SOL", true), rules.in("SOL")));
    }

    @Test
    void aGateToALivingWellIsFreeOnceTheWellsStir() {
        WellRules.Well rigel = rules.in("RIGEL");
        WellRules.Well proxima = rules.in("PROXIMA");

        assertTrue(Stir.gateCosts(game("SOL", false), proxima, rigel));
        assertFalse(Stir.gateCosts(game("SOL", true), proxima, rigel));
        assertFalse(Stir.gateCosts(game("SOL", false), proxima, rules.in("ALDEBARAN")));
    }

    @Test
    void wellGlassGrowsBackTwiceAsFast() {
        WellRules.Glass glass = rules.glass();

        assertEquals(glass.regrowSeconds(), Stir.regrowSeconds(game("SOL", false), glass));
        assertEquals(glass.regrowSeconds() / Stir.REGROW_FASTER, Stir.regrowSeconds(game("SOL", true), glass));
    }

    @Test
    void anEmptyWellsFieldGrowsAsFullAsALivingOne() {
        GameState s = game("PROXIMA", true);
        GlassField field = s.wells.field("PROXIMA");
        assertEquals(rules.glass().units().get(WellRules.Kind.EMPTY), field.most());

        s.wells.update(s, rules.glass().regrowSeconds() * 200);

        assertEquals(rules.glass().units().get(WellRules.Kind.LIVING), field.most());
        assertEquals(field.most(), field.units());
    }

    @Test
    void closedWellsKeepTheirFields() {
        GameState s = game("PROXIMA", false);

        s.wells.update(s, 10.0);

        assertEquals(rules.glass().units().get(WellRules.Kind.EMPTY), s.wells.field("PROXIMA").most());
    }
}
