package spaceinc.combat.hostiles;

import spaceinc.combat.Wreck;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.CombatKeys;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HostileLootTest {
    private final MineralRegistry.OreType hematite = MineralRegistry.requireOre("HEMATITE");

    private static Hostile hostile(GameState s) {
        return HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, new Vector3f(s.ship.position).add(20f, 0f, 0f));
    }

    private static void destroy(Hostile h) {
        h.hitpoints.restore(h.capacity().shield(), h.capacity().hull());
    }

    @Test
    void aKillInTheCoreLeavesAWreckAndPaysABounty() {
        GameState s = TestGames.sol();
        int credits = s.credits;
        Hostile h = hostile(s);
        destroy(h);

        s.combat.hostiles.update(s, 0.01f);

        assertTrue(s.combat.hostiles.isEmpty());
        assertEquals(credits + h.hull.loot().bounty(), s.credits);
        Wreck wreck = s.combat.wrecks.inSystem("SOL").get(0);
        assertEquals(h.hull.loot().salvage(), wreck.salvage());
        assertTrue(s.statusMsg.startsWith(h.name() + " DESTROYED +"), s.statusMsg);
    }

    @Test
    void theFrontierPaysNoBounty() {
        GameState s = TestGames.in("RIGEL");

        assertEquals(0, HostileLoot.bounty(s, hostile(s)));
    }

    @Test
    void stolenOreComesBackToTheHold() {
        GameState s = TestGames.sol();
        Hostile h = hostile(s);
        h.loot.put(hematite, 4);
        int before = TestGames.count(s.ship.inventory, hematite.item.id);

        assertEquals(4, HostileLoot.returnLoot(s, h));

        assertEquals(before + 4, TestGames.count(s.ship.inventory, hematite.item.id));
        assertTrue(h.loot.isEmpty());
    }

    @Test
    void theMessageSaysWhatWasWon() {
        GameState s = TestGames.sol();
        Hostile h = hostile(s);

        assertEquals(h.name() + " DESTROYED +400 CR BOUNTY, 3 STOLEN UNITS RECOVERED", HostileLoot.destroyedMessage(h, 400, 3));
        assertEquals(h.name() + " DESTROYED", HostileLoot.destroyedMessage(h, 0, 0));
    }

    @Test
    void aShipThatRunsIsForgotten() {
        GameState s = TestGames.sol();
        Hostile h = hostile(s);
        CombatKeys.lockOn(s, h);
        h.loot.put(hematite, 2);
        h.departed = true;

        s.combat.hostiles.update(s, 0.01f);

        assertNull(s.combat.lock.target());
        assertNull(s.selectedTarget);
        assertEquals(h.name() + " LEFT THE SYSTEM WITH 2 STOLEN UNITS", s.statusMsg);
    }

    @Test
    void aDestroyedLockedShipLeavesItsWreckSelected() {
        GameState s = TestGames.sol();
        Hostile h = hostile(s);
        CombatKeys.lockOn(s, h);
        destroy(h);

        s.combat.hostiles.update(s, 0.01f);

        assertNull(s.combat.lock.target());
        assertTrue(s.selectedTarget.name.startsWith(Wreck.NAME_PREFIX));
    }

    @Test
    void theFleetHoldsOnlySoMany() {
        GameState s = TestGames.sol();
        for (int i = 0; i < HostileFleet.MAX_HOSTILES; i++) hostile(s);

        assertNull(hostile(s));
    }
}
