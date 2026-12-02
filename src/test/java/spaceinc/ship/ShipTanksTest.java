package spaceinc.ship;

import spaceinc.items.EconomyItems;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipTanksTest {
    private ShipTanks tanks;
    private ShipInventory cargo;

    @BeforeEach
    void fullTanksAndAnEmptyHold() {
        tanks = new ShipTanks();
        cargo = EconomyItems.emptyHold();
    }

    @ParameterizedTest
    @EnumSource(ShipTanks.Tank.class)
    void everyTankStartsFull(ShipTanks.Tank tank) {
        assertEquals(1.0, tanks.level(tank));
        assertTrue(tanks.isFull(tank) && !tanks.isEmpty(tank));
    }

    @ParameterizedTest
    @CsvSource({"0.5, 0.5, false, false", "2.0, 1.0, false, true", "-1.0, 0.0, true, false",
        "1e-12, 0.0, true, false", "1e-6, 0.000001, false, false"})
    void aLevelIsKeptBetweenEmptyAndFull(double set, double level, boolean empty, boolean full) {
        tanks.setLevel(ShipTanks.Tank.OXYGEN, set);

        assertEquals(level, tanks.level(ShipTanks.Tank.OXYGEN));
        assertEquals(empty, tanks.isEmpty(ShipTanks.Tank.OXYGEN));
        assertEquals(full, tanks.isFull(ShipTanks.Tank.OXYGEN));
    }

    @Test
    void drainingUsesUpOnlyThatTank() {
        tanks.drain(ShipTanks.Tank.HYDROGEN, 0.25);

        assertEquals(0.75, tanks.level(ShipTanks.Tank.HYDROGEN), 1e-12);
        assertEquals(1.0, tanks.level(ShipTanks.Tank.OXYGEN));
    }

    @Test
    void manySmallDrainsLeaveNoTraceOfFuel() {
        for (int i = 0; i < 10; i++) tanks.drain(ShipTanks.Tank.XENON, 0.1);

        assertTrue(tanks.isEmpty(ShipTanks.Tank.XENON));
    }

    @Test
    void copyingTakesTheOtherLevelsWithoutLinkingThem() {
        ShipTanks saved = new ShipTanks();
        saved.setLevel(ShipTanks.Tank.OXYGEN, 0.2);

        tanks.copyFrom(saved);
        saved.setLevel(ShipTanks.Tank.OXYGEN, 0.9);

        assertEquals(0.2, tanks.level(ShipTanks.Tank.OXYGEN));
    }

    @ParameterizedTest
    @CsvSource({"OXYGEN, EL_O", "HYDROGEN, EL_H", "XENON, EL_XE"})
    void anEmptyTankIsFilledFromOneUnitOfItsElement(ShipTanks.Tank tank, String element) {
        EconomyItems.put(cargo, "EL_FE", 5, 0, 0);
        EconomyItems.put(cargo, element, 3, 1, 0);
        tanks.setLevel(tank, 0.0);

        tanks.refillIfEmpty(tank, cargo);

        assertTrue(tanks.isFull(tank));
        assertEquals(List.of("EL_FE x5 @0,0", element + " x2 @1,0"), EconomyItems.layout(cargo));
    }

    @Test
    void aTankWithAnythingLeftIsNotRefilled() {
        EconomyItems.put(cargo, "EL_O", 3, 0, 0);
        tanks.setLevel(ShipTanks.Tank.OXYGEN, 0.01);

        tanks.refillIfEmpty(ShipTanks.Tank.OXYGEN, cargo);

        assertEquals(0.01, tanks.level(ShipTanks.Tank.OXYGEN));
        assertEquals(3, TestGames.count(cargo, "EL_O"));
    }

    @Test
    void withoutTheElementTheTankStaysEmpty() {
        EconomyItems.put(cargo, "EL_H", 3, 0, 0);
        EconomyItems.put(cargo, "EL_O", 0, 1, 0);
        tanks.setLevel(ShipTanks.Tank.OXYGEN, 0.0);

        tanks.refillIfEmpty(ShipTanks.Tank.OXYGEN, cargo);

        assertTrue(tanks.isEmpty(ShipTanks.Tank.OXYGEN));
        assertEquals(3, TestGames.count(cargo, "EL_H"));
    }

    @Test
    void spareUnitsCountEveryStackOfTheElement() {
        EconomyItems.put(cargo, "EL_O", 3, 0, 0);
        EconomyItems.put(cargo, "EL_O", 4, 1, 0);
        EconomyItems.put(cargo, "EL_H", 9, 2, 0);

        assertEquals(7, ShipTanks.spareUnits(ShipTanks.Tank.OXYGEN, cargo));
        assertEquals(0, ShipTanks.spareUnits(ShipTanks.Tank.XENON, cargo));
    }
}
