package spaceinc.ui.hud;

import spaceinc.combat.defence.StructureDamageTest;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.inventory.StorageWindow;
import spaceinc.combat.allies.DroneDamageTest;
import spaceinc.combat.defence.StructureRepairs;
import spaceinc.drones.Drone;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StructureCardTest {
    private final GameState s = TestGames.sol();
    private final PlayerStructure depot = StructureDamageTest.built(s, StructureType.STORAGE_DEPOT, new Vector3f());
    private final HudOverlay.Pos card = new HudOverlay.Pos(800f, 18f);

    @Test
    void aWorkingStructureIsOperational() {
        assertEquals("STATUS: OPERATIONAL // STATIC ANCHOR", StructureCard.status(depot));
        assertEquals("HULL 5000 / 5000", StructureCard.condition(s, depot));
    }

    @Test
    void anOfflineStructureSaysSo() {
        depot.offline = true;

        assertEquals("STATUS: OFFLINE - KNOCKED OUT BY RAIDERS", StructureCard.status(depot));
    }

    @Test
    void aRepairCountsThePartsLeft() {
        depot.hitpoints.restore(0.0, 1000.0);
        StructureRepairs.plan(depot);

        assertEquals("STATUS: UNDER REPAIR - 9 PARTS TO BRING", StructureCard.status(depot));
    }

    @Test
    void aShieldArrayShowsItsShieldAndReach() {
        PlayerStructure array = StructureDamageTest.built(s, StructureType.SHIELD_ARRAY, new Vector3f(10f, 0f, 0f));

        assertEquals("HULL 2000 / 2000   SHIELD 6000 / 6000   COVERS 60 KM", StructureCard.condition(s, array));
        assertEquals("HULL 5000 / 5000   SHIELDED BY AN ARRAY", StructureCard.condition(s, depot));
    }

    @Test
    void theRepairButtonSendsBuilders() {
        depot.hitpoints.restore(0.0, 1000.0);
        Drone builder = DroneDamageTest.deploy(s, "DRONE_BUILDER", new Vector3f(5f, 0f, 0f));

        assertTrue(StructureCard.click(s, card, depot, new HudOverlay.Pos(card.x + StructureCard.REPAIR_X + 5f,
            card.y + StructureCard.BUTTON_Y + 5f)));

        assertEquals(depot.id, builder.buildStructureId);
    }

    @Test
    void anUndamagedStructureHasNoRepairButton() {
        DroneDamageTest.deploy(s, "DRONE_BUILDER", new Vector3f(5f, 0f, 0f));

        assertFalse(StructureCard.click(s, card, depot, new HudOverlay.Pos(card.x + StructureCard.REPAIR_X + 5f,
            card.y + StructureCard.BUTTON_Y + 5f)));
    }

    @Test
    void theInventoryButtonOpensItsStorage() {
        StructureCard.click(s, card, depot, new HudOverlay.Pos(card.x + 20f, card.y + StructureCard.BUTTON_Y + 5f));

        assertTrue(StorageWindow.isOpen(s));
    }
}
