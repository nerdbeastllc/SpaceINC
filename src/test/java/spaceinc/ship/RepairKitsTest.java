package spaceinc.ship;

import spaceinc.combat.allies.DroneDamageTest;
import spaceinc.config.ItemCatalog;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.CombatKeys;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepairKitsTest {
    private static final String KIT = "SUB_REPAIR_KIT";
    private final GameState s = TestGames.sol();

    @BeforeEach
    void emptyTheHoldOfKits() {
        s.ship.inventory.items.removeIf(item -> item.id.equals(KIT));
    }

    private void carryKits(int count) {
        s.ship.inventory.addOrStack(ItemCatalog.get().items.get(KIT), count);
    }

    private int kits() {
        return s.ship.inventory.items.stream().filter(i -> i.id.equals(KIT)).mapToInt(i -> i.count).sum();
    }

    @Test
    void aKitIsUsedUpAndMendsTheHullOverItsTime() {
        carryKits(2);
        s.ship.hitpoints.restore(0.0, 300.0);

        RepairKits.use(s);
        RepairKits.update(s, 4.0);

        assertEquals(1, kits());
        assertEquals(240.0, s.ship.hitpoints.hullDamage(), 1e-9);
        assertEquals(90.0, s.combat.kitHullLeft, 1e-9);
    }

    @Test
    void aKitMendsNoMoreThanItsHull() {
        carryKits(1);
        s.ship.hitpoints.restore(0.0, 300.0);

        RepairKits.use(s);
        for (int i = 0; i < 30; i++) RepairKits.update(s, 1.0);

        assertEquals(150.0, s.ship.hitpoints.hullDamage(), 1e-9);
        assertEquals(0.0, s.combat.kitHullLeft, 1e-9);
    }

    @Test
    void onlyOneKitWorksAtATime() {
        carryKits(2);
        s.ship.hitpoints.restore(0.0, 300.0);
        RepairKits.use(s);

        RepairKits.use(s);

        assertEquals(1, kits());
        assertEquals("A REPAIR KIT IS ALREADY AT WORK", s.statusMsg);
    }

    @Test
    void aWholeShipKeepsItsKits() {
        carryKits(1);

        RepairKits.use(s);

        assertEquals(1, kits());
        assertTrue(s.statusMsg.startsWith("NOTHING TO REPAIR"), s.statusMsg);
    }

    @Test
    void withNoKitsTheStatusSaysWhereToGetOne() {
        s.ship.hitpoints.restore(0.0, 50.0);

        RepairKits.use(s);

        assertEquals("NO REPAIR KITS IN CARGO - BUY OR BUILD HULL REPAIR KIT", s.statusMsg);
    }

    @Test
    void whatTheShipDoesNotNeedGoesToADroneInTow() {
        carryKits(1);
        s.ship.hitpoints.restore(0.0, 15.0);
        Drone towed = DroneDamageTest.deploy(s, "DRONE_MINING", new Vector3f(2f, 0f, 0f));
        towed.state = Drone.State.IN_TOW;
        towed.hitpoints.restore(0.0, 100.0);

        RepairKits.use(s);
        RepairKits.update(s, 2.0);

        assertEquals(0.0, s.ship.hitpoints.hullDamage(), 1e-9);
        assertEquals(85.0, towed.hitpoints.hullDamage(), 1e-9);
    }

    @Test
    void theRKeyUsesAKit() {
        carryKits(1);
        s.ship.hitpoints.restore(0.0, 50.0);

        assertTrue(CombatKeys.press(s, org.lwjgl.glfw.GLFW.GLFW_KEY_R));

        assertEquals(0, kits());
    }
}
