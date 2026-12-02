package spaceinc.ship;

import spaceinc.config.ItemCatalog;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipFittingTest {
    private ShipFitting fitting;

    @BeforeEach
    void aHullWithEmptySlots() {
        fitting = new ShipFitting(3, 2, 1, 0);
    }

    private static ModSpec mod(String key) {
        ModSpec mod = ItemCatalog.get().mods.get("MOD_" + key);
        if (mod == null) throw new AssertionError("No mod " + key);
        return mod;
    }

    @ParameterizedTest
    @CsvSource({"WEAPON, 3", "SHIELD, 2", "PROPULSION, 1", "UTILITY, 0"})
    void eachHullHasItsOwnNumberOfSlots(ModSlotType type, int slots) {
        assertEquals(slots, fitting.slotCount(type));
        assertEquals(0, fitting.fittedCount(type));
    }

    @Test
    void weaponDpsAddsUpEveryFittedWeapon() {
        assertEquals(0.0, fitting.weaponDps(), 1e-9);

        fitting.fit(ModSlotType.WEAPON, 0, mod("PULSE_LASER"));
        fitting.fit(ModSlotType.WEAPON, 2, mod("AUTOCANNON"));
        fitting.fit(ModSlotType.SHIELD, 0, mod("SHIELD_GEN_1"));

        assertEquals(24 * 2.2 + 18 * 3.8, fitting.weaponDps(), 1e-9);
    }

    @Test
    void fittingFillsTheSlotAndHandsBackWhatWasThere() {
        assertNull(fitting.fit(ModSlotType.WEAPON, 1, mod("PULSE_LASER")));

        ModSpec previous = fitting.fit(ModSlotType.WEAPON, 1, mod("RAILGUN"));

        assertSame(mod("PULSE_LASER"), previous);
        assertSame(mod("RAILGUN"), fitting.get(ModSlotType.WEAPON, 1));
        assertEquals(1, fitting.fittedCount(ModSlotType.WEAPON));
    }

    @Test
    void aModOnlyGoesIntoASlotOfItsOwnKind() {
        assertFalse(fitting.canFit(ModSlotType.SHIELD, 0, mod("RAILGUN")));
        assertNull(fitting.fit(ModSlotType.SHIELD, 0, mod("RAILGUN")));

        assertNull(fitting.get(ModSlotType.SHIELD, 0));
    }

    @ParameterizedTest
    @CsvSource({"-1", "3", "99"})
    void slotsThatDoNotExistHoldNothing(int index) {
        assertFalse(fitting.canFit(ModSlotType.WEAPON, index, mod("RAILGUN")));
        assertNull(fitting.fit(ModSlotType.WEAPON, index, mod("RAILGUN")));
        assertNull(fitting.get(ModSlotType.WEAPON, index));
        assertNull(fitting.unfit(ModSlotType.WEAPON, index));
    }

    @Test
    void nothingCannotBeFitted() {
        fitting.fit(ModSlotType.WEAPON, 0, mod("RAILGUN"));

        assertFalse(fitting.canFit(ModSlotType.WEAPON, 0, null));
        assertNull(fitting.fit(ModSlotType.WEAPON, 0, null));
        assertSame(mod("RAILGUN"), fitting.get(ModSlotType.WEAPON, 0));
    }

    @Test
    void anUnknownKindOfSlotIsTreatedAsHavingNone() {
        assertEquals(0, fitting.slotCount(null));
        assertEquals(0, fitting.fittedCount(null));
        assertEquals(-1, fitting.findEmptySlot(null));
        assertNull(fitting.get(null, 0));
        assertNull(fitting.unfit(null, 0));
    }

    @Test
    void unfittingEmptiesTheSlotAndHandsBackTheMod() {
        fitting.fit(ModSlotType.WEAPON, 2, mod("RAILGUN"));

        assertSame(mod("RAILGUN"), fitting.unfit(ModSlotType.WEAPON, 2));

        assertNull(fitting.get(ModSlotType.WEAPON, 2));
        assertNull(fitting.unfit(ModSlotType.WEAPON, 2));
    }

    @Test
    void theFirstEmptySlotIsOfferedUntilThereAreNone() {
        fitting.fit(ModSlotType.SHIELD, 0, mod("SHIELD_GEN_1"));
        assertEquals(1, fitting.findEmptySlot(ModSlotType.SHIELD));

        fitting.fit(ModSlotType.SHIELD, 1, mod("HULL_PLATING"));

        assertEquals(-1, fitting.findEmptySlot(ModSlotType.SHIELD));
        assertEquals(-1, fitting.findEmptySlot(ModSlotType.UTILITY));
    }

    @Test
    void statsAddUpOverEveryFittedMod() {
        fitting.fit(ModSlotType.SHIELD, 0, mod("SHIELD_GEN_1"));
        fitting.fit(ModSlotType.SHIELD, 1, mod("SHIELD_GEN_2"));
        fitting.fit(ModSlotType.PROPULSION, 0, mod("AFTERBURNER"));

        assertEquals(800.0, fitting.sumStat("shieldHp"));
        assertEquals(14.0, fitting.sumStat("accel"));
        assertEquals(0.0, fitting.sumStat("cargoMass"));
    }

    @ParameterizedTest
    @CsvSource({"SHIELD_GEN_1, true", "SHIELD_GEN_2, true", "SHIELD_BOOSTER, false", "HULL_PLATING, false"})
    void onlyAModThatProjectsAShieldCountsAsAGenerator(String key, boolean generator) {
        fitting.fit(ModSlotType.SHIELD, 1, mod(key));

        assertEquals(generator, fitting.hasShieldGenerator());
    }

    @Test
    void aHullWithoutShieldSlotsHasNoGenerator() {
        assertFalse(new ShipFitting(1, 0, 0, 0).hasShieldGenerator());
        assertFalse(fitting.hasShieldGenerator());
    }

    @ParameterizedTest
    @EnumSource(value = ModSlotType.class, names = {"WEAPON", "SHIELD", "PROPULSION"})
    void clearingEmptiesEverySlot(ModSlotType type) {
        ModSpec any = ItemCatalog.get().mods.values().stream().filter(m -> m.slotType() == type)
            .findFirst().orElseThrow();
        fitting.fit(type, 0, any);

        fitting.clear();

        assertEquals(0, Arrays.stream(ModSlotType.values()).mapToInt(fitting::fittedCount).sum());
    }

    @Test
    void theShipsCargoRoomFollowsItsCargoPods() {
        Ship ship = TestGames.sol().ship;
        ship.fitting.fit(ModSlotType.UTILITY, 0, mod("CARGO_EXPANDER"));
        ship.fitting.fit(ModSlotType.UTILITY, 1, mod("CARGO_EXPANDER"));

        ship.syncFittingStats();
        assertEquals(8500.0, ship.inventory.maxMassKg);
        assertEquals(3250.0, ship.inventory.maxVolumeM3);
        ship.fitting.clear();
        ship.syncFittingStats();

        assertTrue(ship.inventory.maxMassKg == 500.0 && ship.inventory.maxVolumeM3 == 250.0);
    }
}
