package spaceinc;

import org.joml.Vector3f;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HostileSpawnerTest {
    private final Random random = new Random(5);

    @RepeatedTest(20)
    void aSquadIsTheTiersSizeWithNoMoreRaidersThanAllowed() {
        HostileRules rules = HostileRules.get();
        HostileRules.AiProfile profile = rules.profile(3);

        List<String> hulls = HostileSpawner.squad(rules, profile, random);

        assertTrue(hulls.size() >= profile.squad().min() && hulls.size() <= profile.squad().max(), hulls.toString());
        long raiders = hulls.stream().filter(HostileSpawner.RAIDER::equals).count();
        assertTrue(raiders <= profile.squad().raiders());
    }

    @Test
    void tierOneSendsOnlySkiffs() {
        HostileRules rules = HostileRules.get();
        for (int i = 0; i < 20; i++) {
            assertTrue(HostileSpawner.squad(rules, rules.profile(1), random).stream().allMatch(HostileSpawner.SKIFF::equals));
        }
    }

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
