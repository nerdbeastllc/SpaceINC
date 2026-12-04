package spaceinc.story;

import spaceinc.config.InductionRules;
import spaceinc.config.ItemCatalog;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.ModSlotType;
import spaceinc.items.ShipInventory;
import spaceinc.structures.FactoryController;
import spaceinc.structures.FactoryGraph;
import spaceinc.structures.FactoryNode;
import spaceinc.structures.FactoryNodeKind;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The goals combat training and the fabrication course check. */
class TourGoalsTest {
    private final GameState s = TestGames.sol();

    private boolean met(GoalKind kind, String target, double amount) {
        InductionRules.Goal g = new InductionRules.Goal(kind, target, amount);
        return kind.met(s, g, StepStart.of(s, g));
    }

    private boolean met(GoalKind kind, String target) {
        return met(kind, target, 1.0);
    }

    private StarSystem.MarketStation yard() {
        return s.starSystem.marketStations.stream().filter(st -> st.isFactory).findFirst().orElseThrow();
    }

    @Test
    void theTargetsAreChecked() {
        assertNull(GoalKind.WEAPONS.problemWith("HOLD"));
        assertNotNull(GoalKind.WEAPONS.problemWith(null));
        assertNull(GoalKind.TARGET_LOCKED.problemWith(null));
        assertNull(GoalKind.TARGET_LOCKED.problemWith("HULK"));
        assertNotNull(GoalKind.TARGET_LOCKED.problemWith("STATION"));
        assertNull(GoalKind.IN_TRADE_RANGE.problemWith("FACTORY"));
        assertNull(GoalKind.DRONE_DEPLOYED.problemWith("BUILDER"));
        assertNull(GoalKind.TARGET_SELECTED.problemWith("HULK"));
        assertNull(GoalKind.WINDOW_OPEN.problemWith("MATERIALS"));
    }

    @Test
    void aWeaponAndAShieldCountOnceFitted() {
        assertFalse(met(GoalKind.WEAPON_FITTED, null));
        assertFalse(met(GoalKind.SHIELD_FITTED, null));

        s.ship.fitting.fit(ModSlotType.WEAPON, 0, ItemCatalog.get().mods.get("MOD_AUTOCANNON"));
        s.ship.fitting.fit(ModSlotType.SHIELD, 0, ItemCatalog.get().mods.get("MOD_SHIELD_GEN_1"));

        assertTrue(met(GoalKind.WEAPON_FITTED, null));
        assertTrue(met(GoalKind.SHIELD_FITTED, null));
    }

    @Test
    void theWeaponsAreFreeUntilPutOnHold() {
        assertTrue(met(GoalKind.WEAPONS, "FREE"));
        s.combat.weaponsFree = false;
        assertTrue(met(GoalKind.WEAPONS, "HOLD"));
        assertFalse(met(GoalKind.WEAPONS, "FREE"));
    }

    @Test
    void theHulkCanBeSelectedLockedReachedAndDestroyed() {
        s.selectedTarget = TargetInfo.forCombatTarget(s.combat.hulk);
        assertTrue(met(GoalKind.TARGET_SELECTED, "HULK"));
        assertFalse(met(GoalKind.TARGET_LOCKED, "HULK"));

        s.combat.lock.lock(s.combat.hulk);
        s.combat.lock.update(5.0);
        assertTrue(met(GoalKind.TARGET_LOCKED, "HULK"));

        s.ship.fitting.fit(ModSlotType.WEAPON, 0, ItemCatalog.get().mods.get("MOD_AUTOCANNON"));
        s.combat.weapons.sync(s.ship.fitting);
        s.ship.position.set(s.combat.hulk.position()).add(500f, 0f, 0f);
        assertFalse(met(GoalKind.IN_WEAPON_RANGE, null));
        s.ship.position.set(s.combat.hulk.position()).add(10f, 0f, 0f);
        assertTrue(met(GoalKind.IN_WEAPON_RANGE, null));

        assertFalse(met(GoalKind.HULK_DESTROYED, null));
        s.combat.hulk.hitpoints().restore(300.0, 1200.0);
        assertTrue(met(GoalKind.HULK_DESTROYED, null));
    }

    @Test
    void theYardIsATargetAndAPlaceToBe() {
        StarSystem.MarketStation yard = yard();
        s.selectedTarget = new TargetInfo(yard.name, "STATION", List.of(), null, 1f, null, yard, () -> yard.position);
        assertTrue(met(GoalKind.TARGET_SELECTED, "FACTORY"));
        assertFalse(met(GoalKind.TARGET_SELECTED, "TRADE_EXCHANGE"));

        s.ship.position.set(yard.position).add(1f, 0f, 0f);
        assertTrue(met(GoalKind.IN_TRADE_RANGE, "FACTORY"));
    }

    @Test
    void theYardIsFoundOnceSelectedAndStaysFound() {
        assertFalse(met(GoalKind.FACTORY_FOUND, null));
        StarSystem.MarketStation yard = yard();
        s.selectedTarget = new TargetInfo(yard.name, "STATION", List.of(), null, 1f, null, yard, () -> yard.position);
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        StoryEvents.update(s, 0.1f, false);
        s.selectedTarget = null;

        assertTrue(met(GoalKind.FACTORY_FOUND, null));
        assertTrue(s.story.saved().found().contains(yard.id));
    }

    @Test
    void creditsAndTimeAreCounted() {
        s.credits = 999;
        assertFalse(met(GoalKind.CREDITS, null, 1000));
        s.credits = 1000;
        assertTrue(met(GoalKind.CREDITS, null, 1000));

        InductionRules.Goal tenMinutes = new InductionRules.Goal(GoalKind.MINUTES_PASSED, null, 10);
        StepStart start = StepStart.of(s, tenMinutes);
        AutomationKit.fly(s, 1.0);
        assertFalse(GoalKind.MINUTES_PASSED.met(s, tenMinutes, start));
        StepStart earlier = new StepStart(start.shipAt(), start.yaw(), start.zoom(), 0, start.at() - 601.0, start.heard());
        assertTrue(GoalKind.MINUTES_PASSED.met(s, tenMinutes, earlier));
    }

    @Test
    void aBlueprintCountsInTheHoldOrAHangar() {
        assertFalse(met(GoalKind.BLUEPRINT_OWNED, null));
        TestGames.give(s.getHangarFor(yard()), "BP_WIRE_HARNESS", 1);
        assertTrue(met(GoalKind.BLUEPRINT_OWNED, null));
    }

    @Test
    void theFactoryIsSetAndCountsTheJobsItFinishes() {
        StarSystem.MarketStation yard = yard();
        FactoryGraph graph = s.getFactoryFor(yard.id);
        assertFalse(met(GoalKind.ASSEMBLER_SET, null));
        FactoryNode assembler = graph.nodes.stream().filter(n -> n.kind == FactoryNodeKind.ASSEMBLER).findFirst().orElseThrow();
        assembler.blueprintId = "BP_WIRE_HARNESS";
        assertTrue(met(GoalKind.ASSEMBLER_SET, null));

        InductionRules.Goal made = new InductionRules.Goal(GoalKind.FACTORY_MADE, null, 1.0);
        StepStart start = StepStart.of(s, made);
        ShipInventory hangar = s.getHangarFor(yard);
        TestGames.give(hangar, "EL_CU", 6);
        TestGames.give(hangar, "EL_C", 3);
        for (int i = 0; i < 200; i++) FactoryController.updateFactories(s, 0.1f);

        assertTrue(GoalKind.FACTORY_MADE.met(s, made, start));
    }

    @Test
    void aProtoStructureAndItsBuildersAreSeen() {
        assertFalse(met(GoalKind.PROTO_PLACED, null));
        PlayerStructure proto = new PlayerStructure("PS_1", s.currentSystemId, StructureType.STORAGE_DEPOT, new Vector3f());
        s.playerStructures.add(proto);
        assertTrue(met(GoalKind.PROTO_PLACED, null));

        s.credits = 0;
        assertFalse(met(GoalKind.BUILDER_AFFORDABLE, null, 128000));
        assertFalse(met(GoalKind.DRONE_DEPLOYED, "BUILDER"));
        Drone builder = AutomationKit.drone(s, "BUILDER");
        assertTrue(met(GoalKind.BUILDER_OWNED, null));
        assertTrue(met(GoalKind.BUILDER_AFFORDABLE, null, 128000));
        assertTrue(met(GoalKind.DRONE_DEPLOYED, "BUILDER"));
        assertFalse(met(GoalKind.BUILDERS_ASSIGNED, null));

        builder.buildStructureId = proto.id;
        assertTrue(met(GoalKind.BUILDERS_ASSIGNED, null));
    }

    @Test
    void aBuilderCanBeAffordedWithEnoughCredits() {
        s.credits = 128000;
        assertTrue(met(GoalKind.BUILDER_AFFORDABLE, null, 128000));
        assertFalse(met(GoalKind.BUILDER_OWNED, null));
    }

    @Test
    void salvagingIsAMinerSentToTheWrecks() {
        Drone miner = AutomationKit.drone(s, "MINING");
        assertFalse(met(GoalKind.SALVAGING, null));
        miner.salvaging = true;
        assertTrue(met(GoalKind.SALVAGING, null));
    }

    @Test
    void theShipIsEngagedOnceItHoldsRangeOnATarget() {
        assertFalse(met(GoalKind.ENGAGED, null));
        s.ship.autopilot.engageAtRange(TargetInfo.forCombatTarget(s.combat.hulk), 30f,
            spaceinc.ship.Autopilot.RangeMode.ORBIT);
        assertTrue(met(GoalKind.ENGAGED, null));
    }
}
