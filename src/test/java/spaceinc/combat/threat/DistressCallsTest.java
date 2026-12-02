package spaceinc.combat.threat;

import spaceinc.config.DefenceRules;
import spaceinc.config.HostileRules;
import spaceinc.config.ItemCatalog;
import spaceinc.config.StructureCombatRules;
import spaceinc.game.GameState;
import spaceinc.items.ModSlotType;
import spaceinc.items.ShipInventory;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DistressCallsTest {
    private static final String ELSEWHERE = "VEGA";
    private final GameState s = TestGames.sol();

    private PlayerStructure builtIn(String systemId, StructureType type) {
        PlayerStructure ps = new PlayerStructure("PSTRUCT_" + s.nextStructureId++, systemId, type, new Vector3f(100f, 0f, 0f));
        ps.proto = false;
        s.playerStructures.add(ps);
        return ps;
    }

    private void contactMade() {
        s.combat.threat.firstContactDone = true;
        s.playClock.restore(5000.0);
        s.combat.threat.nextDistressAt = 4000.0;
    }

    private static int count(ShipInventory store) {
        return store.items.stream().mapToInt(i -> i.count).sum();
    }

    @Test
    void noCallsBeforeFirstContact() {
        builtIn(ELSEWHERE, StructureType.STORAGE_DEPOT);

        DistressCalls.update(s, 1.0);

        assertNull(s.combat.threat.distress);
    }

    @Test
    void structuresElsewhereCallForHelp() {
        builtIn(ELSEWHERE, StructureType.STORAGE_DEPOT);
        contactMade();

        DistressCalls.update(s, 1.0);

        DistressCall call = s.combat.threat.distress;
        assertEquals(ELSEWHERE, call.systemId);
        assertEquals(DefenceRules.get().distress().answerMinutes() * 60.0, call.secondsLeft);
        assertTrue(s.statusMsg.startsWith("DISTRESS: VEGA STRUCTURES UNDER ATTACK 3:00"), s.statusMsg);
        assertEquals(s.playClock.seconds() + DefenceRules.get().distress().everyMinutes() * 60.0, s.combat.threat.nextDistressAt);
    }

    @Test
    void theFirstCallComesOneIntervalAfterFirstContact() {
        builtIn(ELSEWHERE, StructureType.STORAGE_DEPOT);
        s.combat.threat.firstContactDone = true;

        DistressCalls.update(s, 1.0);

        assertNull(s.combat.threat.distress);
        assertEquals(s.playClock.seconds() + DefenceRules.get().distress().everyMinutes() * 60.0, s.combat.threat.nextDistressAt);
    }

    @Test
    void structuresWhereThePlayerIsDoNotCall() {
        builtIn(s.currentSystemId, StructureType.STORAGE_DEPOT);
        contactMade();

        DistressCalls.update(s, 1.0);

        assertNull(s.combat.threat.distress);
    }

    @Test
    void aSystemLeftAloneAfterATowDoesNotCall() {
        builtIn(ELSEWHERE, StructureType.STORAGE_DEPOT);
        s.combat.threat.graceUntil.put(ELSEWHERE, s.playClock.seconds() + 600.0);

        assertEquals(java.util.List.of(), DistressCalls.systemsAtRisk(s));
    }

    @Test
    void arrivingInTimeTurnsTheCallIntoARaid() {
        builtIn(ELSEWHERE, StructureType.STORAGE_DEPOT);
        s.combat.threat.distress = new DistressCall(ELSEWHERE, "SCAVENGERS", 80.0, 90.0);

        s.jumpToSystem(s.galaxyMap.findById(ELSEWHERE));

        PendingRaid raid = s.combat.threat.pending.get(ELSEWHERE);
        assertNotNull(raid);
        assertEquals(80.0, raid.budget);
        assertNull(s.combat.threat.distress);
        assertTrue(s.statusMsg.startsWith("YOU ANSWERED THE DISTRESS CALL"), s.statusMsg);
    }

    @Test
    void aCallLeftTooLongIsFoughtWithoutThePlayer() {
        builtIn(ELSEWHERE, StructureType.STORAGE_DEPOT);
        s.combat.threat.distress = new DistressCall(ELSEWHERE, HostileRules.get().firstFaction().key(), 80.0, 1.0);

        DistressCalls.update(s, 2.0);

        assertNull(s.combat.threat.distress);
        assertTrue(s.statusMsg.startsWith("DISTRESS: VEGA"), s.statusMsg);
    }

    @Test
    void batteriesThatKillTheRaidInTimeHold() {
        assertTrue(new PaperFight(ELSEWHERE, 100.0, 1000.0, 50.0, 6.0).held());
        assertFalse(new PaperFight(ELSEWHERE, 1.0, 1000.0, 50.0, 6.0).held());
        assertFalse(new PaperFight(ELSEWHERE, 0.0, 1000.0, 50.0, 6.0).held());
    }

    @Test
    void theFightLastsUntilTheRaidIsDeadOrTimeRunsOut() {
        double most = DefenceRules.get().distress().fightSeconds();

        assertEquals(10.0, new PaperFight(ELSEWHERE, 100.0, 1000.0, 50.0, 6.0).seconds());
        assertEquals(most, new PaperFight(ELSEWHERE, 0.0, 1000.0, 50.0, 6.0).seconds());
    }

    @Test
    void aLostFightKnocksStructuresOutAndTakesTheirGoods() {
        PlayerStructure depot = builtIn(ELSEWHERE, StructureType.STORAGE_DEPOT);
        depot.inventory.addOrStack(ItemCatalog.get().items.get("EL_O"), 100);
        int stolen = (int) Math.floor(100 * StructureCombatRules.get().losses().stolenShare());

        PaperFight.Losses losses = new PaperFight(ELSEWHERE, 0.0, 1000.0, 1.0e9, 0.0).inflict(s);

        assertEquals(new PaperFight.Losses(1, stolen), losses);
        assertTrue(depot.offline);
        assertEquals(100 - stolen, count(depot.inventory));
    }

    @Test
    void onlyWeaponBatteriesDefend() {
        builtIn(ELSEWHERE, StructureType.STORAGE_DEPOT);
        PlayerStructure battery = builtIn(ELSEWHERE, StructureType.WEAPON_BATTERY);
        battery.guns.fit(ModSlotType.WEAPON, 0, ItemCatalog.get().mods.get("MOD_AUTOCANNON"));

        double expected = battery.guns.weaponDps() * StructureCombatRules.get().battery().accuracy();

        assertTrue(expected > 0.0);
        assertEquals(expected, PaperFight.defenceDps(s, ELSEWHERE), 1e-9);
    }
}
