package spaceinc.combat.threat;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AdaptingNewsTest {
    private final GameState s = TestGames.in("RIGEL");

    private void chasedByTheVoid() {
        Hostile h = HostileBrainTest.hostile(s, 4, Hostile.Mode.RAID, new Vector3f(200f, 0f, 0f));
        h.faction = HostileRules.get().faction("VOID");
    }

    @Test
    void anEscapeThatEarnsAnInterceptorIsNewsOnArrival() {
        chasedByTheVoid();
        s.combat.threat.escapes = 1.0;

        s.combat.threat.noteDeparture(s);

        assertEquals("VOID COLLECTIVE ADAPTING: +1 INTERCEPTOR", s.combat.threat.takeArrivalNews());
    }

    @Test
    void anEscapeThatEarnsNothingIsNotNews() {
        chasedByTheVoid();

        s.combat.threat.noteDeparture(s);

        assertNull(s.combat.threat.takeArrivalNews());
    }

    @Test
    void moreThanOneInterceptorIsPlural() {
        assertEquals("VOID COLLECTIVE ADAPTING: +3 INTERCEPTORS", ThreatDirector.adaptingText("VOID", 3));
    }
}
