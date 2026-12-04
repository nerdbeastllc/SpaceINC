package spaceinc.story;

import spaceinc.config.InductionRules;
import spaceinc.combat.Wreck;
import spaceinc.config.ItemCatalog;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The goals LEDGER's tips and the two-drone lesson check. */
class TipGoalsTest {
    private static final String RECYCLER = "MOD_ATMOSPHERIC_RECYCLER";
    private final GameState s = TestGames.sol();

    private boolean met(GoalKind kind, String target, double amount) {
        InductionRules.Goal g = new InductionRules.Goal(kind, target, amount);
        return kind.met(s, g, StepStart.of(s, g));
    }

    @Test
    void anItemIsOwnedInTheHoldAHangarOrFitted() {
        s.ship.fitting.clear();
        assertFalse(met(GoalKind.ITEM_OWNED, RECYCLER, 1));
        TestGames.give(s.getHangarFor(s.starSystem.marketStations.getFirst()), RECYCLER, 1);
        assertTrue(met(GoalKind.ITEM_OWNED, RECYCLER, 1));

        GameState other = TestGames.sol();
        other.ship.fitting.clear();
        ModSpec mod = ItemCatalog.get().mods.values().stream().filter(m -> m.item().id.equals(RECYCLER)).findFirst().orElseThrow();
        other.ship.fitting.fit(ModSlotType.UTILITY, 0, mod);
        InductionRules.Goal g = new InductionRules.Goal(GoalKind.ITEM_OWNED, RECYCLER, 1);
        assertTrue(GoalKind.ITEM_OWNED.met(other, g, StepStart.of(other, g)));
    }

    @Test
    void dronesAreOwnedOutInSpaceInTheHoldOrInAHangar() {
        int start = GoalChecks.dronesOwned(s, "MINING");
        AutomationKit.drone(s, "MINING");
        TestGames.give(s.getHangarFor(s.starSystem.marketStations.getFirst()), "DRONE_MINING", 1);
        AutomationKit.drone(s, "BUILDER");
        assertTrue(met(GoalKind.DRONES_OWNED, "MINING", start + 2));
        assertFalse(met(GoalKind.DRONES_OWNED, "MINING", start + 3));
    }

    @Test
    void exactlyTheTickedDronesCount() {
        Drone a = AutomationKit.drone(s, "MINING");
        Drone b = AutomationKit.drone(s, "MINING");
        assertFalse(met(GoalKind.DRONES_SELECTED, null, 1));
        s.fleet.toggleSelected(a.id);
        assertTrue(met(GoalKind.DRONES_SELECTED, null, 1));
        s.fleet.toggleSelected(b.id);
        assertFalse(met(GoalKind.DRONES_SELECTED, null, 1));
    }

    @Test
    void minersAreSplitOnlyOnDifferentTargetsHere() {
        List<Drone> miners = List.of(AutomationKit.drone(s, "MINING"), AutomationKit.drone(s, "MINING"));
        assertTrue(met(GoalKind.DRONE_DEPLOYED, null, 2));
        assertFalse(met(GoalKind.DRONE_DEPLOYED, null, 3));
        miners.forEach(d -> d.targetName = "CERES");
        assertFalse(met(GoalKind.MINERS_SPLIT, null, 2));
        miners.getLast().targetName = "VESTA";
        assertTrue(met(GoalKind.MINERS_SPLIT, null, 2));
        s.deployedDrones.remove(miners.getLast());
        Drone away = new Drone(s.nextDroneId++, miners.getFirst().type, "ELSEWHERE", new Vector3f());
        away.targetName = "VESTA";
        s.deployedDrones.add(away);
        assertFalse(met(GoalKind.MINERS_SPLIT, null, 2));
        assertFalse(met(GoalKind.DRONE_DEPLOYED, null, 2));
    }

    @Test
    void theHoldIsMeasuredByMassOrVolumeWhicheverIsFuller() {
        TestGames.give(s.ship.inventory, "EL_CU", 10);
        s.ship.inventory.maxVolumeM3 = 1e9;
        s.ship.inventory.maxMassKg = s.ship.inventory.getUsedMassKg() / 0.905;
        assertTrue(met(GoalKind.HOLD_FULL, null, 90));
        assertFalse(met(GoalKind.HOLD_FULL, null, 95));
        s.ship.inventory.maxMassKg = 1e9;
        s.ship.inventory.maxVolumeM3 = s.ship.inventory.getUsedVolumeM3();
        assertTrue(met(GoalKind.HOLD_FULL, null, 95));
    }

    @Test
    void wrecksAreSeenOnlyInThisSystem() {
        assertFalse(met(GoalKind.WRECKS_HERE, null, 1));
        s.combat.wrecks.leave(new Wreck.Site("ELSEWHERE", new Vector3f(), "DRONE HULK"), 3, 0.0);
        assertFalse(met(GoalKind.WRECKS_HERE, null, 1));
        s.combat.wrecks.leave(new Wreck.Site(s.currentSystemId, new Vector3f(), "DRONE HULK"), 3, 0.0);
        assertTrue(met(GoalKind.WRECKS_HERE, null, 1));
    }

    @Test
    void aJumpGateCanBeTheSelectedTarget() {
        assertFalse(met(GoalKind.TARGET_SELECTED, "GATE", 1));
        s.selectedTarget = new TargetInfo("GATE", "JUMP GATE", List.of(), null, 1f, "ALPHA", Vector3f::new);
        assertTrue(met(GoalKind.TARGET_SELECTED, "GATE", 1));
        assertFalse(met(GoalKind.TARGET_SELECTED, "STATION", 1));
    }
}
