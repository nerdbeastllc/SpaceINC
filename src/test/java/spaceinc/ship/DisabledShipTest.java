package spaceinc.ship;

import spaceinc.combat.CombatController;
import spaceinc.combat.Hitpoints;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.save.PersistenceSavedGame;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.objectlist.ObjectListTab;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DisabledShipTest {
    private final GameState s = TestGames.sol();

    private void wreckTheHull() {
        Hitpoints.Capacity max = s.ship.capacity();
        s.ship.hitpoints.restore(max.shield(), max.hull());
    }

    @Test
    void losingTheHullDisablesTheShipAndStopsTheGame() {
        wreckTheHull();

        CombatController.update(s, 0.05f);

        assertEquals(Peril.DISABLED, s.peril);
        assertTrue(s.isPaused());
    }

    @Test
    void aTowCostsAShareOfTheCredits() {
        s.credits = 10_000;

        assertEquals(2_500, DisabledShip.towFee(s));
    }

    @Test
    void aTowLeavesTheCargoInAWreckAndPatchesTheHull() {
        TestGames.give(s.ship.inventory, "ORE_HEMATITE", 5);
        int forfeit = s.ship.inventory.items.stream().filter(SurvivalController::isForfeit).mapToInt(i -> i.count).sum();
        Vector3f fellAt = new Vector3f(s.ship.position);
        s.credits = 10_000;
        HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, new Vector3f(fellAt).add(20f, 0f, 0f));
        wreckTheHull();
        DisabledShip.disable(s);

        DisabledShip.tow(s);

        assertEquals(Peril.NONE, s.peril);
        assertEquals(7_500, s.credits);
        assertEquals(0, TestGames.count(s.ship.inventory, "ORE_HEMATITE"));
        PlayerWreck wreck = s.combat.playerWrecks.all().get(0);
        assertEquals(forfeit, wreck.units());
        assertEquals(fellAt, wreck.position);
        double max = s.ship.capacity().hull();
        assertEquals(max * 0.25, s.ship.hitpoints.hull(s.ship.capacity()), 1e-6);
        assertTrue(s.combat.hostiles.isEmpty());
        assertTrue(s.combat.threat.graceUntil.get("SOL") > s.playClock.seconds());
        assertTrue(s.statusMsg.startsWith("TOWED TO"));
    }

    @Test
    void fuelIsNotLeftBehind() {
        int oxygen = TestGames.count(s.ship.inventory, ItemCatalog.get().survival.fuelItem(ShipTanks.Tank.OXYGEN));
        wreckTheHull();

        DisabledShip.tow(s);

        assertEquals(oxygen, TestGames.count(s.ship.inventory, ItemCatalog.get().survival.fuelItem(ShipTanks.Tank.OXYGEN)));
    }

    @Test
    void flyingBackToTheWreckRecoversTheCargo() {
        int before = TestGames.count(s.ship.inventory, "ORE_HEMATITE");
        PlayerWreck wreck = new PlayerWreck("SOL", new Vector3f(s.ship.position).add(10f, 0f, 0f),
            java.util.List.of(PersistenceSavedGame.stack("ORE_HEMATITE", 6, 0, 0)), 1e9);
        s.combat.playerWrecks.add(wreck);

        s.combat.playerWrecks.update(s);

        assertEquals(before + 6, TestGames.count(s.ship.inventory, "ORE_HEMATITE"));
        assertTrue(s.combat.playerWrecks.all().isEmpty());
        assertTrue(s.statusMsg.startsWith("RECOVERED 6 UNITS"));
    }

    @Test
    void aWreckOutOfReachKeepsItsCargoUntilItDriftsAway() {
        PlayerWreck wreck = new PlayerWreck("SOL", new Vector3f(s.ship.position).add(100f, 0f, 0f),
            java.util.List.of(PersistenceSavedGame.stack("ORE_HEMATITE", 6, 0, 0)), 500.0);
        s.combat.playerWrecks.add(wreck);

        s.combat.playerWrecks.update(s);
        assertEquals(1, s.combat.playerWrecks.all().size());

        s.playClock.restore(500.0);
        s.combat.playerWrecks.update(s);
        assertTrue(s.combat.playerWrecks.all().isEmpty());
    }

    @Test
    void theShipsTabListsTheWreck() {
        s.combat.playerWrecks.add(new PlayerWreck("SOL", new Vector3f(),
            java.util.List.of(PersistenceSavedGame.stack("ORE_HEMATITE", 6, 0, 0)), 1e9));

        assertTrue(ObjectListTab.SHIPS.rows(s).stream().anyMatch(r -> r.name().equals(PlayerWreck.NAME)));
        assertFalse(DisabledShip.isDisabled(s));
        assertNull(s.selectedTarget);
    }
}
