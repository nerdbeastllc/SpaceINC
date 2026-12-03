package spaceinc.combat.hostiles;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HostileInboundTest {
    private final GameState s = TestGames.sol();

    private Hostile inbound(float km) {
        Hostile h = HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, new Vector3f(s.ship.position).add(km, 0f, 0f));
        h.doing = Hostile.Doing.INBOUND;
        h.inboundTo = new Vector3f(s.ship.position);
        h.prey = null;
        return h;
    }

    @Test
    void anInboundHostileWarpsTowardItsTarget() {
        Hostile h = inbound(5000f);

        HostileInbound.fly(s, h, 1f);

        assertEquals(5000f - HostileInbound.WARP_SPEED, h.position.distance(s.ship.position), 1f);
        assertEquals(Hostile.Doing.INBOUND, h.doing);
    }

    @Test
    void itDropsOutOfWarpALittleWayOffReadyToFight() {
        Hostile h = inbound(HostileInbound.DROP_OUT_KM + 50f);

        HostileInbound.fly(s, h, 1f);

        assertEquals(HostileInbound.DROP_OUT_KM, h.position.distance(s.ship.position), 1f);
        assertEquals(Hostile.Doing.CHASE, h.doing);
        assertNull(h.inboundTo);
        assertTrue(h.velocity.length() <= h.hull.build().speed() + 1e-3f);
    }
}
