package spaceinc.combat.weapons;

import spaceinc.config.ItemCatalog;
import spaceinc.items.ShipInventory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MagazineTest {
    private static final String ROUND = "EL_O";
    private final ShipInventory store = new ShipInventory(1000.0, 1000.0, false);

    private int rounds() {
        return store.items.stream().filter(i -> i.id.equals(ROUND)).mapToInt(i -> i.count).sum();
    }

    @Test
    void withAmmunitionSwitchedOffEveryGunFiresFreely() {
        assertSame(Magazine.FREE, Magazine.of(store));
        assertTrue(Magazine.FREE.load(ItemCatalog.get().weapons.values().iterator().next()));
    }

    @Test
    void aShotSpendsOneRound() {
        store.addOrStack(ItemCatalog.get().items.get(ROUND), 2);

        assertTrue(Magazine.spend(store, ROUND));

        assertEquals(1, rounds());
    }

    @Test
    void noRoundsLeftHoldsFire() {
        assertFalse(Magazine.spend(store, ROUND));
    }

    @Test
    void aWeaponWithNoRoundNeedsNone() {
        assertTrue(Magazine.spend(store, null));
    }
}
