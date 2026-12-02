package spaceinc.combat.hostiles;

import spaceinc.combat.threat.ThreatEvents;
import spaceinc.config.DefenceRules;
import spaceinc.config.HostileRules;
import spaceinc.game.Difficulty;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.hud.ThreatLine;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdaptiveVoidTest {
    private final GameState s = TestGames.in("RIGEL");
    private final HostileRules.Faction voidCollective = HostileRules.get().faction("VOID");

    private Hostile chaser(HostileRules.Faction faction) {
        Hostile h = HostileBrainTest.hostile(s, 4, Hostile.Mode.RAID, new Vector3f(200f, 0f, 0f));
        h.faction = faction;
        return h;
    }

    @Test
    void jumpingAwayFromTheVoidCountsAnEscape() {
        chaser(voidCollective);

        s.combat.threat.noteDeparture(s);

        assertEquals(1.0, s.combat.threat.escapes);
    }

    @Test
    void jumpingAwayFromAnyoneElseDoesNot() {
        chaser(HostileRules.get().firstFaction());

        s.combat.threat.noteDeparture(s);

        assertEquals(0.0, s.combat.threat.escapes);
    }

    @Test
    void escapesBringExtraInterceptorsToTheVoidOnly() {
        s.combat.threat.escapes = 4.0;

        assertEquals(2, s.combat.threat.extraInterceptors(voidCollective));
        assertEquals(0, s.combat.threat.extraInterceptors(HostileRules.get().firstFaction()));
    }

    @Test
    void theVoidSquadBringsTheInterceptors() {
        s.combat.threat.escapes = 100.0;
        int most = DefenceRules.get().adaptive().most();

        List<String> hulls = ThreatEvents.squad(s, 0.0, voidCollective);

        long tacklers = hulls.stream().filter(k -> HostileRules.get().hull(k).role() == HostileRules.Role.TACKLER).count();
        assertTrue(tacklers >= most, hulls.toString());
    }

    @Test
    void theThreatLineSaysTheVoidIsAdapting() {
        s.combat.threat.escapes = 4.0;

        assertEquals(" // VOID COLLECTIVE ADAPTING: +2 INTERCEPTORS", ThreatLine.adapting(s));
    }

    @Test
    void theVoidForgetsOverTime() {
        s.combat.threat.escapes = 2.0;
        s.settings.setDifficulty(Difficulty.PEACEFUL);

        s.combat.threat.update(s, 3600.0);

        assertEquals(2.0 - DefenceRules.get().adaptive().decayPerHour(), s.combat.threat.escapes, 1e-9);
    }
}
