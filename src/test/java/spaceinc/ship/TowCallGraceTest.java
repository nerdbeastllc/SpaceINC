package spaceinc.ship;

import spaceinc.combat.threat.PendingRaid;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Calling a tow leaves the system alone for a while, as a tow after the hull is lost does. */
class TowCallGraceTest {
    @Test
    void aCalledTowLeavesTheSystemAloneAndCallsOffItsRaid() {
        GameState s = TestGames.sol();
        s.credits = 8_000;
        s.ship.position.set(5_000f, 0f, 5_000f);
        String here = s.currentSystemId;
        s.combat.threat.pending.put(here, new PendingRaid(20.0, 100.0, 0.0));

        TowCall.ask(s);
        TowCall.ask(s);

        assertTrue(s.combat.threat.graceUntil.getOrDefault(here, 0.0) > s.playClock.seconds());
        assertFalse(s.combat.threat.pending.containsKey(here));
    }
}
