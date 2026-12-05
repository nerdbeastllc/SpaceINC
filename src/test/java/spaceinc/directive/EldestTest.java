package spaceinc.directive;

import spaceinc.config.DirectiveRules;
import spaceinc.config.DirectiveRules.Ending;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The eldest at WR-104: there only after an ending, listening to a ship that stays, then deciding. */
class EldestTest {
    private final DirectiveRules.Eldest rules = DirectiveRules.get().eldest();

    /** A game at WR-104 with this ending chosen (or none), the ship beside the eldest. */
    private static GameState atEldest(Ending ending) {
        GameState s = TestGames.in("WR104");
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        if (ending != null) s.directive.restore(new Directive.Saved(ending.name(), 0.0));
        s.ship.position.set(s.directive.eldest.position()).add(40f, 0f, 0f);
        return s;
    }

    private void listenFully(GameState s) {
        s.directive.update(s, rules.listenSeconds() + 1.0);
    }

    @Test
    void beforeAnEndingItIsNotThere() {
        GameState s = atEldest(null);

        assertNull(s.directive.eldest.target(s));
        s.directive.update(s, 10.0);
        assertEquals(0.0, s.directive.eldest.listenedShare());
    }

    @Test
    void afterAnEndingItLiesBeyondTheWellAndCannotBeShot() {
        GameState s = atEldest(Ending.SHUT_DOWN);

        TargetInfo target = s.directive.eldest.target(s);
        assertNotNull(target);
        assertTrue(target.eldest);
        assertEquals(Eldest.NAME, target.name);
        assertNull(target.combatTarget);
        assertNull(atEldest(Ending.SHUT_DOWN).directive.eldest.target(TestGames.in("SOL")));
    }

    @Test
    void aRayThroughItPicksIt() {
        GameState s = atEldest(Ending.SHUT_DOWN);
        Vector3f above = new Vector3f(s.directive.eldest.position()).add(0f, 500f, 0f);

        assertNotNull(s.directive.eldest.pick(s, above, new Vector3f(0f, -1f, 0f)));
        assertNull(s.directive.eldest.pick(s, above, new Vector3f(0f, 1f, 0f)));
    }

    @Test
    void stayingNearItListens() {
        GameState s = atEldest(Ending.TAKE_COMMAND);

        s.directive.update(s, rules.listenSeconds() / 2.0);

        assertEquals(0.5, s.directive.eldest.listenedShare(), 1e-6);
        assertFalse(s.directive.eldest.hasDecided());
    }

    @Test
    void farAwayItDoesNotListen() {
        GameState s = atEldest(Ending.TAKE_COMMAND);
        s.ship.position.set(s.directive.eldest.position()).add((float) rules.near() * 3f, 0f, 0f);

        listenFully(s);

        assertEquals(0.0, s.directive.eldest.listenedShare());
    }

    @Test
    void afterRewriteTheWellsStirWhateverTheHarm() {
        GameState s = atEldest(Ending.REWRITE);
        s.wells.harm(rules.harmAtMost() + 50);

        listenFully(s);

        assertTrue(s.directive.eldest.hasDecided());
        assertTrue(s.directive.eldest.wellsStir());
        assertTrue(s.statusMsg.contains("THE WELLS STIR"), s.statusMsg);
    }

    @Test
    void aChoirLittleHarmedStirsTheWellsAfterAnyEnding() {
        GameState s = atEldest(Ending.TAKE_COMMAND);

        listenFully(s);

        assertTrue(s.directive.eldest.wellsStir());
    }

    @Test
    void aChoirMuchHarmedKeepsTheWellsClosed() {
        GameState s = atEldest(Ending.SHUT_DOWN);
        s.wells.harm(rules.harmAtMost() + 1);

        listenFully(s);

        assertTrue(s.directive.eldest.hasDecided());
        assertFalse(s.directive.eldest.wellsStir());
        assertTrue(s.statusMsg.contains("STAY CLOSED"), s.statusMsg);
    }

    @Test
    void itsDecisionIsKept() {
        GameState s = atEldest(Ending.SHUT_DOWN);
        listenFully(s);
        s.wells.harm(rules.harmAtMost() + 1);

        listenFully(s);

        assertTrue(s.directive.eldest.wellsStir());
    }

    @Test
    void whatItDecidedComesBackFromASave() {
        GameState s = atEldest(Ending.REWRITE);
        listenFully(s);

        Directive other = new Directive();
        other.restore(s.directive.saved());

        assertEquals(s.directive.saved(), other.saved());
        assertTrue(other.eldest.wellsStir());
    }

    @Test
    void withNoEndingASavedDecisionIsIgnored() {
        Directive d = new Directive();
        d.restore(new Directive.Saved("", 0.0, Map.of(), new Eldest.Saved(200.0, true, true)));

        assertFalse(d.eldest.wellsStir());
        assertEquals(Directive.Saved.NONE, d.saved());
    }

    /** Every line the comms play over the next while. */
    private static java.util.Set<String> heard(GameState s) {
        java.util.Set<String> heard = new java.util.HashSet<>();
        for (int i = 0; i < 300; i++) {
            s.story.comms.update(1.0, i);
            if (s.story.comms.showing() != null) heard.add(s.story.comms.showing().resource());
        }
        return heard;
    }

    private static boolean anyEndsWith(java.util.Set<String> heard, String file) {
        return heard.stream().anyMatch(r -> r.endsWith(file + ".mp3"));
    }

    @Test
    void ledgerRemarksAThirdAndTwoThirdsOfTheWayThrough() {
        GameState s = atEldest(Ending.SHUT_DOWN);

        s.directive.update(s, rules.listenSeconds() * 0.4);
        assertTrue(anyEndsWith(heard(s), "vo_ledger_eldest_third_01"));
        s.directive.update(s, rules.listenSeconds() * 0.3);

        assertTrue(anyEndsWith(heard(s), "vo_ledger_eldest_two_thirds_01"));
    }

    @Test
    void itsDecisionDecryptsWhatTheWellsAre() {
        GameState stirred = atEldest(Ending.REWRITE);
        GameState closed = atEldest(Ending.SHUT_DOWN);
        closed.wells.harm(rules.harmAtMost() + 1);

        listenFully(stirred);
        listenFully(closed);

        assertTrue(stirred.discoveries.archive.isUnlocked(rules.stirEntry()));
        assertFalse(stirred.discoveries.archive.isUnlocked(rules.closedEntry()));
        assertTrue(closed.discoveries.archive.isUnlocked(rules.closedEntry()));
    }

    @Test
    void thoseWhoMatteredInTheEndingHaveALastWord() {
        GameState s = atEldest(Ending.SHUT_DOWN);
        s.directive.update(s, rules.listenSeconds() * 0.9);
        heard(s);

        s.directive.update(s, rules.listenSeconds() * 0.2);

        java.util.Set<String> heard = heard(s);
        assertTrue(anyEndsWith(heard, "vo_vance_eldest_farewell_01") || anyEndsWith(heard, "vo_okafor_eldest_farewell_01"), heard.toString());
    }
}
