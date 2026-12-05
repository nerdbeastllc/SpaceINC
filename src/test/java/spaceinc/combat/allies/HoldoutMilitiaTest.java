package spaceinc.combat.allies;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.config.AllyRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Holdouts' militia turning out against raiders at Tau Ceti for their friends. */
class HoldoutMilitiaTest {
    private final AllyRules.Militia rules = AllyRules.get().militia();
    private final GameState s = TestGames.in(rules.systemId());
    private final HoldoutMilitia militia = s.combat.allies.militia;

    @BeforeEach
    void begin() {
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
    }

    private void standing(double value) {
        s.story.reputation.adjust(rules.faction(), value - s.story.reputation.of(rules.faction()));
    }

    private void raider() {
        Hostile h = HostileBrainTest.hostile(s, 2, Hostile.Mode.RAID, new Vector3f(s.ship.position).add(40f, 0f, 0f));
        h.doing = Hostile.Doing.CHASE;
    }

    private void runFor(double seconds) {
        for (double t = 0.0; t < seconds; t += 0.1) militia.update(s, 0.1f);
    }

    @Test
    void strangersGetNoMilitia() {
        standing(0.0);
        raider();

        runFor(rules.seconds() + 1.0);

        assertFalse(HoldoutMilitia.defends(s));
        assertTrue(militia.ships().isEmpty());
    }

    @Test
    void friendsSeeTheMilitiaLaunchFromTheStation() {
        standing(30.0);
        raider();

        militia.update(s, 0.1f);
        assertEquals(rules.seconds(), militia.launchesIn(), 1e-9);
        assertTrue(s.statusMsg.startsWith("HOLDOUT MILITIA RESPONDING"), s.statusMsg);

        runFor(rules.seconds() + 0.5);
        assertEquals(rules.ships(), militia.ships().size());
        assertEquals(AlliedShip.Role.MILITIA, militia.ships().get(0).role);
    }

    @Test
    void alliesAreAnsweredFaster() {
        standing(70.0);

        assertEquals(rules.alliedSeconds(), HoldoutMilitia.responseSeconds(s), 1e-9);
    }

    @Test
    void theMilitiaStaysHome() {
        GameState sol = TestGames.sol();
        sol.story.reputation.adjust(rules.faction(), 70.0);

        assertFalse(HoldoutMilitia.defends(sol));
    }

    @Test
    void withTheRaidersGoneTheBoatsGoHome() {
        standing(30.0);
        raider();
        runFor(rules.seconds() + 0.5);
        s.combat.hostiles.clear();

        runFor(60.0);

        assertTrue(militia.ships().isEmpty());
    }
}
