package spaceinc.directive;

import spaceinc.choir.ChoirCreature;
import spaceinc.choir.Herd;
import spaceinc.combat.Wreck;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.config.DirectiveRules;
import spaceinc.config.DirectiveRules.Ending;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What each ending does to the frontier afterwards: standing, outposts, works, raids and the Choir. */
class PostGameTest {
    private static final String VOID_CORE = "VOID_CORE";

    /** A game in a system with this ending just chosen. */
    private static GameState after(String systemId, Ending ending) {
        GameState s = TestGames.in(systemId);
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.directive.choose(s, ending);
        return s;
    }

    private static DirectiveRules.PostGame rules(Ending ending) {
        return DirectiveRules.get().postGame(ending);
    }

    private static List<Wreck> darkWrecks(GameState s) {
        return s.combat.wrecks.inSystem(s.currentSystemId).stream().filter(w -> w.what().contains("DARK OUTPOST")).toList();
    }

    private static boolean voidThreatHere(GameState s) {
        return s.combat.hostiles.all().stream().anyMatch(h -> h.isThreat() && h.faction.key().equals(Directive.VOID));
    }

    @Test
    void beforeAnEndingThereIsNoPostGame() {
        GameState s = TestGames.in("RIGEL");

        assertNull(PostGame.rules(s));
        assertNull(PostGame.takenOutpost(s, Directive.VOID));
        assertNotNull(s.combat.outposts.here(s));
    }

    @Test
    void shutDownMovesStandingOnce() {
        GameState before = TestGames.in("SOL");
        double kv = before.story.reputation.of("KESSLER_VANCE");
        double holdouts = before.story.reputation.of(PostGame.HOLDOUTS);

        GameState s = after("SOL", Ending.SHUT_DOWN);

        assertEquals(kv + rules(Ending.SHUT_DOWN).standing().get("KESSLER_VANCE"), s.story.reputation.of("KESSLER_VANCE"), 1e-9);
        assertEquals(holdouts + rules(Ending.SHUT_DOWN).standing().get(PostGame.HOLDOUTS), s.story.reputation.of(PostGame.HOLDOUTS), 1e-9);
    }

    @Test
    void afterTakeCommandTheHoldoutsNeverWarmAgain() {
        GameState s = after("SOL", Ending.TAKE_COMMAND);
        s.story.reputation.adjust(PostGame.HOLDOUTS, 80);

        s.directive.update(s, 0.1);

        assertEquals(rules(Ending.TAKE_COMMAND).holdoutsAtMost(), s.story.reputation.of(PostGame.HOLDOUTS), 1e-9);
    }

    @Test
    void shutDownLeavesAVoidOutpostDarkAndAGreatWreck() {
        GameState s = after("RIGEL", Ending.SHUT_DOWN);

        assertNull(s.combat.outposts.here(s));

        List<Wreck> dark = darkWrecks(s);
        assertEquals(1, dark.size());
        assertTrue(dark.get(0).salvage() > 1);
        assertNull(s.combat.outposts.here(s), "a dark outpost is never rebuilt");
        assertEquals(1, darkWrecks(s).size(), "it goes dark only once");
        assertEquals(Directive.VOID, s.combat.outposts.heldBy(s), "the Void held it until it went dark");
        assertNotNull(s.combat.outposts.darkHere(s), "it is still there to find once it has gone dark");
    }

    @Test
    void anOutpostACampaignDestroyedDoesNotGoDark() {
        GameState s = after("RIGEL", Ending.SHUT_DOWN);
        s.combat.outposts.neverRebuild("RIGEL");

        assertNull(s.combat.outposts.here(s));
        assertNull(s.combat.outposts.darkHere(s));
        assertTrue(darkWrecks(s).isEmpty());
    }

    @Test
    void underTakeCommandAVoidOutpostIsNoLongerARaidersBase() {
        GameState s = after("RIGEL", Ending.TAKE_COMMAND);

        assertNull(s.combat.outposts.here(s));
        assertEquals(Directive.VOID, s.combat.outposts.heldBy(s));
        assertTrue(darkWrecks(s).isEmpty());
    }

    @Test
    void theSyndicatesOutpostsStillStand() {
        GameState s = after("ALDEBARAN", Ending.SHUT_DOWN);

        assertNotNull(s.combat.outposts.here(s));
        assertEquals("SYNDICATE", s.combat.outposts.heldBy(s));
    }

    @Test
    void aVoidWorksHandsOverWhatItMadeWhileTheShipWasAway() {
        GameState s = TestGames.in("RIGEL");
        s.directive.restore(new Directive.Saved("TAKE_COMMAND", 0.0));
        DirectiveRules.Works works = rules(Ending.TAKE_COMMAND).works();
        s.playClock.restore(works.everyHours() * 3600.0 * 2.5);

        s.directive.update(s, 0.01);

        assertEquals(2, TestGames.count(s.ship.inventory, VOID_CORE));
        assertTrue(s.statusMsg.startsWith("VOID WORKS: +2"), s.statusMsg);
    }

    @Test
    void aVoidWorksMakesNoMoreThanItsMost() {
        GameState s = TestGames.in("RIGEL");
        s.directive.restore(new Directive.Saved("TAKE_COMMAND", 0.0));
        DirectiveRules.Works works = rules(Ending.TAKE_COMMAND).works();
        s.playClock.restore(works.everyHours() * 3600.0 * (works.most() + 10));

        s.directive.update(s, 0.01);
        s.directive.update(s, 0.01);

        assertEquals(works.most(), TestGames.count(s.ship.inventory, VOID_CORE));
    }

    @Test
    void whatAWorksHandedOverIsSaved() {
        GameState s = TestGames.in("RIGEL");
        s.directive.restore(new Directive.Saved("TAKE_COMMAND", 0.0));
        s.playClock.restore(rules(Ending.TAKE_COMMAND).works().everyHours() * 3600.0 * 3);
        s.directive.update(s, 0.01);

        Directive other = new Directive();
        other.restore(s.directive.saved());

        assertEquals(s.directive.saved(), other.saved());
        assertEquals(s.playClock.seconds(), other.saved().worksCollected().get("RIGEL"), 1e-9);
    }

    @Test
    void afterShutDownTheSyndicateRaidsTheFrontierMost() {
        GameState s = after("ALDEBARAN", Ending.SHUT_DOWN);
        List<HostileRules.Faction> here = HostileRules.get().factionsIn(4);
        int favoured = 0;

        for (int i = 0; i < 400; i++) {
            HostileRules.Faction f = PostGame.favoured(s, here);
            if (f != null) {
                assertEquals("SYNDICATE", f.key());
                favoured++;
            }
        }

        assertEquals(rules(Ending.SHUT_DOWN).favouredShare(), favoured / 400.0, 0.1);
        assertNull(PostGame.favoured(after("SOL", Ending.SHUT_DOWN), here), "the core is left as it was");
    }

    @Test
    void afterRewriteHerdsGrazeEvenWhereAGateStands() {
        GameState s = after("RIGEL", Ending.REWRITE);
        s.playerStructures.add(new PlayerStructure("PSTRUCT_9", "RIGEL", StructureType.JUMP_GATE, new Vector3f()));

        s.choir.update(s, 0.01f);

        assertNotNull(s.choir.herd());
        assertNotEquals(Herd.Mood.FLEEING, s.choir.herd().mood());
        assertTrue(PostGame.choirEverywhere(s));
        assertFalse(PostGame.choirEverywhere(after("SOL", Ending.REWRITE)));
        assertFalse(PostGame.choirEverywhere(after("RIGEL", Ending.TAKE_COMMAND)));
    }

    @Test
    void afterRewriteKillingADrifterBringsTheVoid() {
        GameState s = after("RIGEL", Ending.REWRITE);
        s.choir.update(s, 0.01f);
        ChoirCreature drifter = s.choir.herd().drifters().get(0);

        drifter.hitpoints().restore(0.0, drifter.capacity().hull());
        s.choir.update(s, 0.01f);

        assertTrue(voidThreatHere(s));
        assertTrue(s.statusMsg.contains("INBOUND"), s.statusMsg);
    }

    @Test
    void underOtherEndingsTheVoidDoesNotAvengeTheChoir() {
        GameState s = after("RIGEL", Ending.SHUT_DOWN);
        s.choir.update(s, 0.01f);
        ChoirCreature drifter = s.choir.herd().drifters().get(0);

        drifter.hitpoints().restore(0.0, drifter.capacity().hull());
        s.choir.update(s, 0.01f);

        assertFalse(voidThreatHere(s));
    }

    @Test
    void theVoidComesOnlyOnceWhileItIsStillHere() {
        GameState s = after("RIGEL", Ending.REWRITE);
        PostGame.choirHarmed(s);
        long first = s.combat.hostiles.all().stream().filter(Hostile::isThreat).count();

        PostGame.choirHarmed(s);

        assertEquals(first, s.combat.hostiles.all().stream().filter(Hostile::isThreat).count());
    }
}
