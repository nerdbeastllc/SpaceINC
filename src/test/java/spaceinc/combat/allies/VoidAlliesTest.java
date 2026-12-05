package spaceinc.combat.allies;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.config.DirectiveRules;
import spaceinc.config.HostileRules;
import spaceinc.directive.Directive;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Void on the company's side after the Directive: a wing under Take command, patrols under Rewrite. */
class VoidAlliesTest {
    private static GameState after(String systemId, DirectiveRules.Ending ending) {
        GameState s = TestGames.in(systemId);
        if (ending != null) s.directive.restore(new Directive.Saved(ending.name(), 0.0));
        return s;
    }

    private static Hostile raider(GameState s, String faction) {
        Hostile h = HostileBrainTest.hostile(s, 2, Hostile.Mode.RAID, new Vector3f(s.ship.position).add(40f, 0f, 0f));
        h.faction = HostileRules.get().faction(faction);
        h.doing = Hostile.Doing.CHASE;
        return h;
    }

    private static void runFor(GameState s, double seconds) {
        for (double t = 0.0; t < seconds; t += 0.1) s.combat.allies.voids.update(s, 0.1f);
    }

    private static DirectiveRules.VoidAllies rules(DirectiveRules.Ending ending) {
        return DirectiveRules.get().postGame(ending).voidAllies();
    }

    @Test
    void underTakeCommandAWingComesInCloseAgainstRaiders() {
        GameState s = after("VEGA", DirectiveRules.Ending.TAKE_COMMAND);
        raider(s, "SYNDICATE");
        DirectiveRules.VoidAllies wing = rules(DirectiveRules.Ending.TAKE_COMMAND);

        runFor(s, wing.seconds() + 0.5);

        assertEquals(wing.ships(), s.combat.allies.voids.ships().size());
        AlliedShip first = s.combat.allies.voids.ships().get(0);
        assertEquals(AlliedShip.Role.VOID_WING, first.role);
        assertTrue(first.position.distance(s.ship.position) < VoidAllies.WING_KM * 3f);
        assertTrue(Allies.all(s).contains(first));
    }

    @Test
    void underRewriteAPatrolAnswersRaiders() {
        GameState s = after("VEGA", DirectiveRules.Ending.REWRITE);
        raider(s, "SYNDICATE");
        DirectiveRules.VoidAllies patrol = rules(DirectiveRules.Ending.REWRITE);

        runFor(s, patrol.seconds() + 0.5);

        assertEquals(patrol.ships(), s.combat.allies.voids.ships().size());
        assertEquals(AlliedShip.Role.VOID_PATROL, s.combat.allies.voids.ships().get(0).role);
    }

    @Test
    void theVoidIsNeverCalledAgainstTheVoid() {
        GameState s = after("VEGA", DirectiveRules.Ending.REWRITE);
        raider(s, "VOID");

        runFor(s, rules(DirectiveRules.Ending.REWRITE).seconds() + 1.0);

        assertTrue(s.combat.allies.voids.ships().isEmpty());
    }

    @Test
    void noneComeInTheCoreOrBeforeAnEndingOrAfterShutDown() {
        GameState core = after("SOL", DirectiveRules.Ending.TAKE_COMMAND);
        raider(core, "SYNDICATE");
        GameState before = after("VEGA", null);
        raider(before, "SYNDICATE");
        GameState shut = after("VEGA", DirectiveRules.Ending.SHUT_DOWN);
        raider(shut, "SYNDICATE");

        for (GameState s : new GameState[] {core, before, shut}) {
            runFor(s, 60.0);
            assertTrue(s.combat.allies.voids.ships().isEmpty());
        }
    }
}
