package spaceinc.combat.hostiles;

import spaceinc.combat.allies.AlliedShip;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Raiders going for allied ships near them, and only while those ships are still here. */
class AllyPreyTest {
    private final GameState s = TestGames.sol();

    private AlliedShip hireEscorts() {
        s.credits = 100_000;
        s.story.reputation.adjust("FEDERATION", 30.0);
        s.combat.allies.escorts.hire(s, "FEDERATION");
        return s.combat.allies.escorts.ships().get(0);
    }

    @Test
    void aRaiderGoesForANearbyAlly() {
        AlliedShip escort = hireEscorts();
        Hostile h = HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, new Vector3f(escort.position).add(5f, 0f, 0f));

        Prey prey = HostileBrain.nearestAsset(s, h);

        AllyPrey ally = assertInstanceOf(AllyPrey.class, prey);
        assertTrue(s.combat.allies.escorts.ships().contains(ally.ship()));
        assertFalse(ally.isGone(s));
    }

    @Test
    void aSightingLeavesAlliesAlone() {
        AlliedShip escort = hireEscorts();
        Hostile h = HostileBrainTest.hostile(s, 1, Hostile.Mode.SIGHTING, new Vector3f(escort.position).add(5f, 0f, 0f));

        assertFalse(HostileBrain.nearestAsset(s, h) instanceof AllyPrey);
    }

    @Test
    void anAllyThatHasLeftTheSystemIsGone() {
        AlliedShip escort = hireEscorts();
        AllyPrey prey = new AllyPrey(escort);

        s.combat.allies.leaveSystem();

        assertTrue(prey.isGone(s));
    }
}
