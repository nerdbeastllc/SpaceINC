package spaceinc.ui.hud;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** The shield and hull gauges' layout and colors; their drawing is checked by eye. */
class HullGaugesTest {
    @Test
    void theGaugesSitJustAboveTheTankGauges() {
        GameState game = TestGames.sol();
        game.winHeight = TestGames.HEIGHT;

        float tankTop = TestGames.HEIGHT - 100f - 92f;
        assertEquals(tankTop - 8f, HullGauges.top(game) + HullGauges.HEIGHT, 1e-3f);
    }

    @ParameterizedTest
    @ValueSource(doubles = {1.0, 0.75, 0.5})
    void aSoundHullIsGreen(double fraction) {
        assertEquals(HullGauges.hullColor(1.0), HullGauges.hullColor(fraction));
    }

    @Test
    void theHullTurnsOrangeOnceHalfIsGoneAndRedUnderAQuarter() {
        HudOverlay.Rgba sound = HullGauges.hullColor(1.0);
        HudOverlay.Rgba worn = HullGauges.hullColor(0.49);
        HudOverlay.Rgba critical = HullGauges.hullColor(0.24);

        assertNotEquals(sound, worn);
        assertNotEquals(worn, critical);
        assertEquals(worn, HullGauges.hullColor(0.25));
        assertEquals(critical, HullGauges.hullColor(0.0));
    }
}
