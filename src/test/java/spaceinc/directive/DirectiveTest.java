package spaceinc.directive;

import spaceinc.choir.Choir;
import spaceinc.combat.threat.ThreatDirector;
import spaceinc.company.Campaigns;
import spaceinc.company.Company;
import spaceinc.config.DirectiveRules.Ending;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.story.Foreman;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The relay at the Crab Pulsar, the DIRECTIVE it opens once the Foundry falls, and the three endings. */
class DirectiveTest {
    /** A rank 5 company at the relay, with the Foundry won (and THE CODES done) or not. */
    private static GameState atRelay(boolean foundryWon) {
        GameState s = TestGames.in("CRAB");
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.company.restore(new Company.Saved(5, "", Company.NO_LIVERY, false, 0, 1, List.of()));
        List<String> won = foundryWon ? List.of("RIGEL_LINE", "FOUNDRY") : List.of("RIGEL_LINE");
        s.company.campaigns.restore(new Campaigns.Saved("", 0, 0, "", won, List.of(), -1.0));
        if (foundryWon) s.story.missions.settle("THE_CODES");
        s.ship.position.set(Relay.position());
        return s;
    }

    /** Holdouts friendly, the Choir unharmed, a leviathan seen and resin gathered gently. */
    private static void meetTheChoir(GameState s) {
        s.story.reputation.adjust("HOLDOUTS", 60);
        s.choir.restore(new Choir.Saved(Map.of(), Map.of(), true, 2));
    }

    private static boolean withdrawn(GameState s, String systemId) {
        Double until = s.combat.threat.tributeUntil.get(ThreatDirector.tributeKey(systemId, "VOID"));
        return until != null && until.isInfinite();
    }

    @Test
    void theRelayIsOnlyInTheCrabSystem() {
        assertNotNull(Relay.target(atRelay(false)));
        assertNull(Relay.target(TestGames.in("SOL")));
        assertTrue(Relay.target(atRelay(false)).relay);
    }

    @Test
    void aRayThroughTheDishPicksIt() {
        GameState s = atRelay(false);
        Vector3f above = new Vector3f(Relay.position()).add(0f, 50f, 0f);

        TargetInfo picked = Relay.pick(s, above, new Vector3f(0f, -1f, 0f));

        assertNotNull(picked);
        assertEquals(Relay.NAME, picked.name);
        assertNull(Relay.pick(s, above, new Vector3f(1f, 0f, 0f)));
    }

    @Test
    void theRelayIsHailedFromCloseBy() {
        GameState s = atRelay(true);
        s.ship.position.set(Relay.position()).add(500f, 0f, 0f);

        assertTrue(s.directive.hail(s).startsWith("COME WITHIN"));
        assertFalse(s.storyWindows.directiveOpen);
    }

    @Test
    void beforeTheFoundryFallsAccessIsDenied() {
        GameState s = atRelay(false);

        assertEquals("ACCESS DENIED: UNSANCTIONED PERSONNEL", s.directive.hail(s));
        assertFalse(s.storyWindows.directiveOpen);
    }

    @Test
    void afterTheFoundryHailingOpensTheDirective() {
        GameState s = atRelay(true);

        s.directive.hail(s);

        assertTrue(s.storyWindows.directiveOpen);
    }

    @Test
    void anEndingIsArmedByOneClickAndChosenByTheSecond() {
        GameState s = atRelay(true);
        s.directive.hail(s);

        s.directive.press(s, Ending.SHUT_DOWN);
        assertFalse(s.directive.isSettled());
        assertEquals("SHUT_DOWN", s.storyWindows.directiveArmed);

        s.directive.press(s, Ending.SHUT_DOWN);
        assertEquals(Ending.SHUT_DOWN, s.directive.ending());
        assertFalse(s.storyWindows.directiveOpen);
        assertEquals(0, s.storyWindows.epilogueCard);
    }

    @Test
    void armingAnotherEndingDoesNotChooseTheFirst() {
        GameState s = atRelay(true);
        s.directive.hail(s);

        s.directive.press(s, Ending.SHUT_DOWN);
        s.directive.press(s, Ending.TAKE_COMMAND);

        assertFalse(s.directive.isSettled());
        assertEquals("TAKE_COMMAND", s.storyWindows.directiveArmed);
    }

    @Test
    void everyEndingStopsVoidRaidsEverywhere() {
        GameState s = atRelay(true);
        s.directive.hail(s);

        s.directive.press(s, Ending.TAKE_COMMAND);
        s.directive.press(s, Ending.TAKE_COMMAND);

        assertTrue(withdrawn(s, "ZETA_PUPPIS"));
        assertTrue(withdrawn(s, "WR104"));
    }

    @Test
    void rewriteWaitsForEveryCondition() {
        GameState s = atRelay(true);
        s.directive.hail(s);

        assertFalse(s.directive.canRewrite(s));
        assertEquals("REWRITE NEEDS EVERY CONDITION MET", s.directive.press(s, Ending.REWRITE));
        assertNull(s.storyWindows.directiveArmed);

        meetTheChoir(s);
        assertTrue(s.directive.canRewrite(s));
        s.directive.press(s, Ending.REWRITE);
        s.directive.press(s, Ending.REWRITE);
        assertEquals(Ending.REWRITE, s.directive.ending());
    }

    @Test
    void tooMuchHarmToTheChoirRulesOutRewrite() {
        GameState s = atRelay(true);
        meetTheChoir(s);

        s.wells.harm(s.directive.rules.rewrite().harmAtMost() + 1);

        assertFalse(s.directive.canRewrite(s));
        assertEquals(1, RewriteConditions.of(s, s.directive.rules.rewrite()).stream().filter(c -> !c.met()).count());
    }

    @Test
    void theEndingIsFinal() {
        GameState s = atRelay(true);
        s.directive.hail(s);
        s.directive.press(s, Ending.SHUT_DOWN);
        s.directive.press(s, Ending.SHUT_DOWN);

        assertEquals("THE DIRECTIVE IS SETTLED", s.directive.press(s, Ending.TAKE_COMMAND));
        assertTrue(s.directive.hail(s).startsWith("THE DIRECTIVE IS SETTLED"));
        assertEquals(Ending.SHUT_DOWN, s.directive.ending());
        assertFalse(Foreman.speaks(s), "FOREMAN says no more after the directive is settled");
    }

    @Test
    void aSavedEndingComesBack() {
        GameState s = atRelay(true);
        s.directive.hail(s);
        s.directive.press(s, Ending.TAKE_COMMAND);
        s.directive.press(s, Ending.TAKE_COMMAND);

        Directive other = new Directive();
        other.restore(s.directive.saved());

        assertEquals(s.directive.saved(), other.saved());
        assertEquals(Ending.TAKE_COMMAND, other.ending());
    }

    @Test
    void anUnknownSavedEndingIsNone() {
        Directive d = new Directive();
        d.restore(new Directive.Saved("SURRENDER", 10.0));

        assertFalse(d.isSettled());
        assertEquals(Directive.Saved.NONE, d.saved());
    }

    @Test
    void theDishTurnsOnceAPulsarBeat() {
        double turn = new Directive().rules.relay().turnSeconds();

        assertEquals(0f, Relay.dishAngle(0.0), 1e-6f);
        assertEquals(Math.PI, Relay.dishAngle(turn / 2.0), 1e-4);
        assertEquals(Relay.dishAngle(10.0), Relay.dishAngle(10.0 + turn), 1e-4);
    }
}
