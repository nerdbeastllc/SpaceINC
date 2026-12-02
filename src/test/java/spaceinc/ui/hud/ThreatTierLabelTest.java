package spaceinc.ui.hud;

import spaceinc.world.GalaxyMap;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ThreatTierLabelTest {
    private final GalaxyMap map = new GalaxyMap();

    @Test
    void aSystemIsNamedByItsTierNumberAndLabel() {
        assertEquals("TIER 1 SECURE", ThreatTierLabel.text(map.findById("SOL")));
        assertEquals("TIER 2 LOW RISK", ThreatTierLabel.text(map.findById("VEGA")));
        assertEquals("TIER 5 LAWLESS", ThreatTierLabel.text(map.findById("CRAB")));
    }

    @Test
    void eachTierHasItsOwnColor() {
        assertNotEquals(ThreatTierLabel.color(1), ThreatTierLabel.color(5));
    }

    @Test
    void tiersOutOfRangeTakeTheNearestColor() {
        assertEquals(ThreatTierLabel.color(1), ThreatTierLabel.color(0));
        assertEquals(ThreatTierLabel.color(5), ThreatTierLabel.color(8));
    }
}
