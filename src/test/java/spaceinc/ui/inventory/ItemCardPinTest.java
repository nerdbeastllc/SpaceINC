package spaceinc.ui.inventory;

import spaceinc.game.TargetInfo;
import spaceinc.items.ShipInventory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;

/** Clicking cargo opens the item's own card and leaves the world target selected. */
class ItemCardPinTest {
    private final EconomyCargoScene scene = EconomyCargoScene.docked();
    private final ShipInventory.CargoItem iron = scene.inShip("EL_FE", 10, 1, 0);

    @Test
    void clickingCargoKeepsTheSelectedTarget() {
        TargetInfo station = scene.game.starSystem.describe(scene.station);
        scene.game.selectedTarget = station;

        scene.pressWith(scene.shipCell(1, 0), 0);

        assertSame(station, scene.game.selectedTarget);
        assertSame(iron, scene.game.itemCard.cargoItem);
    }
}
