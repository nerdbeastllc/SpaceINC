package spaceinc.combat.hostiles;

import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.world.BodyClearance;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HostileSpawnerTest {
    @Test
    void theyArriveOutOfReachOfWhatTheyComeFor() {
        GameState s = TestGames.sol();
        Vector3f target = new Vector3f(s.ship.position);

        List<Hostile> came = HostileSpawner.arrive(s, List.of("SKIFF", "SKIFF", "RAIDER"), Hostile.Mode.RAID, target);

        assertEquals(3, came.size());
        for (Hostile h : came) {
            assertTrue(h.position.distance(target) > h.reach(), "arrived at " + h.position);
            assertTrue(BodyClearance.isClear(s.starSystem, h.position, 2f));
        }
        assertEquals("RAIDER", came.get(2).hull.key());
    }

    @Test
    void theyFightByTheTierOfTheSystem() {
        GameState s = TestGames.in("RIGEL");

        Hostile h = HostileSpawner.arrive(s, List.of("SKIFF"), Hostile.Mode.RAID, s.ship.position).get(0);

        assertEquals(HostileRules.get().profile(4), h.profile);
    }
}
