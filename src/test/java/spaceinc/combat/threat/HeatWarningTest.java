package spaceinc.combat.threat;

import spaceinc.game.Difficulty;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class HeatWarningTest {
    private final GameState s = TestGames.sol();
    private final HeatWarning warning = new HeatWarning();

    private void heat(double amount) {
        s.combat.heat.add("SOL", amount);
    }

    @Test
    void aCoolSystemGetsNoWarning() {
        heat(50.0);

        warning.update(s);

        assertEquals("", s.statusMsg);
    }

    @Test
    void aHotSystemIsWarnedAbout() {
        heat(70.0);

        warning.update(s);

        assertEquals(HeatWarning.TEXT, s.statusMsg);
    }

    @Test
    void theWarningIsNotRepeatedWithinTheHour() {
        heat(70.0);
        warning.update(s);
        s.statusMsg = "";

        s.playClock.restore(59.0 * 60.0);
        warning.update(s);

        assertEquals("", s.statusMsg);
    }

    @Test
    void theWarningComesAgainAfterTheHour() {
        heat(70.0);
        warning.update(s);
        s.statusMsg = "";

        s.playClock.restore(61.0 * 60.0);
        warning.update(s);

        assertEquals(HeatWarning.TEXT, s.statusMsg);
    }

    @Test
    void thePeacefulSettingIsNeverWarned() {
        s.settings.setDifficulty(Difficulty.PEACEFUL);
        heat(90.0);

        s.combat.threat.update(s, 0.1);

        assertNotEquals(HeatWarning.TEXT, s.statusMsg);
    }
}
