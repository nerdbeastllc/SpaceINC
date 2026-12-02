package spaceinc.items;

import spaceinc.config.ItemCatalog;
import spaceinc.ui.hud.HudOverlay;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModSpecTest {
    private static ModSpec mod(ModSlotType type, Map<String, Double> stats) {
        return new ModSpec(EconomyItems.custom("MOD_TEST", "MOD_" + type.name(), true), type, "TEST", stats);
    }

    @Test
    void aStatTheModDoesNotListIsZero() {
        ModSpec laser = mod(ModSlotType.WEAPON, Map.of("damage", 24.0));

        assertEquals(24.0, laser.stat("damage"));
        assertEquals(0.0, laser.stat("shieldHp"));
    }

    @ParameterizedTest
    @CsvSource({"SHIELD, 250, true", "SHIELD, 0, false", "UTILITY, 250, false"})
    void aShieldGeneratorIsAShieldModThatGivesShieldPoints(ModSlotType type, double shieldHp, boolean generator) {
        assertEquals(generator, mod(type, Map.of("shieldHp", shieldHp)).isShieldGenerator());
    }

    @ParameterizedTest
    @CsvSource({"WEAPON, WEAPON, WEAPONS", "SHIELD, SHIELD, SHIELDS",
        "PROPULSION, PROPULSION, PROPULSION", "UTILITY, UTILITY, UTILITY"})
    void eachSlotKindHasItsLabels(ModSlotType type, String label, String groupTitle) {
        assertEquals(label, type.label);
        assertEquals(groupTitle, type.groupTitle);
    }

    @ParameterizedTest
    @EnumSource(ModSlotType.class)
    void theAccentIsTheSlotKindsOwnSolidColour(ModSlotType type) {
        HudOverlay.Rgba accent = type.accent();

        assertEquals(Arrays.asList(type.r, type.g, type.b, 1.0f),
            Arrays.asList(accent.r, accent.g, accent.b, accent.a));
    }

    @ParameterizedTest
    @EnumSource(ModSlotType.class)
    void cargoTilesUseTheSameColourAsTheSlotTheModFits(ModSlotType type) {
        float[] tile = ItemCatalog.get().tileColor("MOD_" + type.name());

        assertEquals(Arrays.asList(type.r, type.g, type.b), Arrays.asList(tile[0], tile[1], tile[2]));
    }
}
