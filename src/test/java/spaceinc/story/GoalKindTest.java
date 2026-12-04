package spaceinc.story;

import spaceinc.config.InductionRules;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.ShipInventory;
import spaceinc.world.StarSystem;
import spaceinc.drones.Drone;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The checks a step's goal can make. */
class GoalKindTest {
    private final GameState s = TestGames.sol();

    private static InductionRules.Goal goal(GoalKind kind, String target, double amount) {
        return new InductionRules.Goal(kind, target, amount);
    }

    @Test
    void aTargetIsCheckedAgainstWhatTheKindTakes() {
        assertNull(GoalKind.SHIP_MOVED.problemWith(null));
        assertNotNull(GoalKind.SHIP_MOVED.problemWith("ASTEROID"));
        assertNull(GoalKind.WINDOW_OPEN.problemWith("GALAXY_MAP"));
        assertTrue(GoalKind.WINDOW_OPEN.problemWith("TRADE").contains("not one of"));
        assertNotNull(GoalKind.WINDOW_OPEN.problemWith(null));
        assertNull(GoalKind.TARGET_SELECTED.problemWith("STATION"));
        assertNull(GoalKind.EVENT.problemWith("ITEM_SOLD"));
        assertNotNull(GoalKind.EVENT.problemWith("NOTHING_HAPPENED"));
        assertNotNull(GoalKind.CARGO_GAINED.problemWith(null));
    }

    @Test
    void theShipHasMovedOnceItIsFarEnoughFromWhereItWas() {
        InductionRules.Goal moved = goal(GoalKind.SHIP_MOVED, null, 2.0);
        StepStart start = StepStart.of(s, moved);
        s.ship.position.add(1f, 0f, 0f);
        assertFalse(GoalKind.SHIP_MOVED.met(s, moved, start));

        s.ship.position.add(1.5f, 0f, 0f);
        assertTrue(GoalKind.SHIP_MOVED.met(s, moved, start));
    }

    @Test
    void cargoCountsOnlyWhatCameInSinceTheStepBegan() {
        TestGames.give(s.ship.inventory, "EL_O", 4);
        InductionRules.Goal gained = goal(GoalKind.CARGO_GAINED, "EL_O", 2.0);
        StepStart start = StepStart.of(s, gained);
        assertEquals(TestGames.count(s.ship.inventory, "EL_O"), start.count());
        TestGames.give(s.ship.inventory, "EL_O", 1);
        assertFalse(GoalKind.CARGO_GAINED.met(s, gained, start));

        TestGames.give(s.ship.inventory, "EL_O", 1);
        assertTrue(GoalKind.CARGO_GAINED.met(s, gained, start));
    }

    @Test
    void aPrefixCountsEveryItemThatStartsWithIt() {
        int before = GoalKind.cargo(s, "EL_");
        TestGames.give(s.ship.inventory, "EL_O", 3);

        assertEquals(before + 3, GoalKind.cargo(s, "EL_"));
    }

    @Test
    void aWindowGoalIsMetWhileThatWindowIsOpen() {
        InductionRules.Goal map = goal(GoalKind.WINDOW_OPEN, "GALAXY_MAP", 1.0);
        StepStart start = StepStart.of(s, map);
        assertFalse(GoalKind.WINDOW_OPEN.met(s, map, start));

        s.galaxyMapOpen = true;
        assertTrue(GoalKind.WINDOW_OPEN.met(s, map, start));
    }

    @Test
    void anEventGoalWaitsForTheEvent() {
        InductionRules.Goal sold = goal(GoalKind.EVENT, "ITEM_SOLD", 1.0);
        StepStart start = StepStart.of(s, sold);
        start.heard().add(StoryEvent.HANGAR_STORED);
        assertFalse(GoalKind.EVENT.met(s, sold, start));

        start.heard().add(StoryEvent.ITEM_SOLD);
        assertTrue(GoalKind.EVENT.met(s, sold, start));
    }

    @Test
    void noDroneIsOutAtTheStart() {
        InductionRules.Goal deployed = goal(GoalKind.DRONE_DEPLOYED, null, 1.0);

        assertFalse(GoalKind.DRONE_DEPLOYED.met(s, deployed, StepStart.of(s, deployed)));
        assertFalse(GoalKind.DRONES_ASSIGNED.met(s, deployed, StepStart.of(s, deployed)));
        assertFalse(GoalKind.WARP_ENGAGED.met(s, deployed, StepStart.of(s, deployed)));
    }

    private boolean met(GoalKind kind, String target) {
        InductionRules.Goal g = goal(kind, target, 1.0);
        return kind.met(s, g, StepStart.of(s, g));
    }

    @Test
    void theNewKindsCheckTheirTargets() {
        assertNull(GoalKind.CAMERA_FOCUS.problemWith("AWAY"));
        assertNotNull(GoalKind.CAMERA_FOCUS.problemWith("SOMEWHERE"));
        assertNull(GoalKind.AUTOPILOT.problemWith("ORBITING"));
        assertNotNull(GoalKind.AUTOPILOT.problemWith(null));
        assertNull(GoalKind.WINDOW_CLOSED.problemWith("INVENTORY"));
        assertNull(GoalKind.TARGET_SELECTED.problemWith("TRADE_EXCHANGE"));
        assertNull(GoalKind.CARGO_SELECTED.problemWith("DRONE"));
        assertNotNull(GoalKind.CARGO_SELECTED.problemWith(null));
    }

    @Test
    void aClosedWindowGoalIsMetOnceTheWindowShuts() {
        s.inventoryOpen = true;
        assertFalse(met(GoalKind.WINDOW_CLOSED, "INVENTORY"));

        s.inventoryOpen = false;
        assertTrue(met(GoalKind.WINDOW_CLOSED, "INVENTORY"));
    }

    @Test
    void theMarketAndTheCommsLogCountAsWindows() {
        assertFalse(met(GoalKind.WINDOW_OPEN, "MARKET_SELL"));
        s.marketMode = "SELL";
        assertTrue(met(GoalKind.WINDOW_OPEN, "MARKET_SELL"));
        assertFalse(met(GoalKind.WINDOW_OPEN, "MARKET_BUY"));

        s.storyWindows.logOpen = true;
        assertTrue(met(GoalKind.WINDOW_OPEN, "COMMS_LOG"));
    }

    @Test
    void aCargoGoalWaitsForThatKindOfItemToBeSelected() {
        assertFalse(met(GoalKind.CARGO_SELECTED, "DRONE"));
        ShipInventory.CargoItem drone = s.ship.inventory.items.stream()
            .filter(i -> "DRONE".equals(i.kind)).findFirst().orElseThrow();

        s.ship.inventory.selectedItem = drone;

        assertTrue(met(GoalKind.CARGO_SELECTED, "DRONE"));
    }

    @Test
    void theShipCountsAsStoppedOnlyWhenAlmostStill() {
        s.ship.velocity.set(0f, 0f, 0f);
        assertTrue(met(GoalKind.SHIP_STOPPED, null));

        s.ship.velocity.set(5f, 0f, 0f);
        assertFalse(met(GoalKind.SHIP_STOPPED, null));
    }

    @Test
    void theCameraGoalsSeeTurningZoomingAndWhatItFollows() {
        InductionRules.Goal turned = goal(GoalKind.CAMERA_TURNED, null, 1.0);
        StepStart start = StepStart.of(s, turned);
        s.camera.orbit(0.5f, 0f);
        assertTrue(GoalKind.CAMERA_TURNED.met(s, turned, start));

        InductionRules.Goal zoomed = goal(GoalKind.CAMERA_ZOOMED, null, 1.0);
        start = StepStart.of(s, zoomed);
        assertFalse(GoalKind.CAMERA_ZOOMED.met(s, zoomed, start));
        s.camera.zoom(3f);
        assertTrue(GoalKind.CAMERA_ZOOMED.met(s, zoomed, start));

        assertTrue(met(GoalKind.CAMERA_FOCUS, "SHIP"));
        s.cameraFocus.lookAt(asteroid());
        assertTrue(met(GoalKind.CAMERA_FOCUS, "AWAY"));
        assertFalse(met(GoalKind.CAMERA_FOCUS, "SHIP"));
    }

    @Test
    void aTradeExchangeIsAStationThatIsNotAFactory() {
        s.selectedTarget = asteroid();
        assertTrue(met(GoalKind.TARGET_SELECTED, "ASTEROID"));
        assertFalse(met(GoalKind.TARGET_SELECTED, "STATION"));

        for (StarSystem.MarketStation st : s.starSystem.marketStations) {
            s.selectedTarget = new TargetInfo(st.name, "STATION", List.of(), null, 1f, null, st, () -> st.position);
            assertTrue(met(GoalKind.TARGET_SELECTED, "STATION"));
            assertEquals(!st.isFactory, met(GoalKind.TARGET_SELECTED, "TRADE_EXCHANGE"));
        }
    }

    @Test
    void nothingIsUnderWayAtTheStart() {
        assertTrue(met(GoalKind.WARP_OFF, null));
        assertFalse(met(GoalKind.AFTERBURNER_USED, null));
        assertFalse(met(GoalKind.AUTOPILOT, "FLYING"));
        assertFalse(met(GoalKind.AUTOPILOT, "ORBITING"));
        assertFalse(met(GoalKind.REFINERY_WIRED, null));
    }

    @Test
    void aDropoffGoalWaitsForAMinerToDeliverWhereItSays() {
        assertNull(GoalKind.DRONE_DROPOFF.problemWith("STATION"));
        assertNotNull(GoalKind.DRONE_DROPOFF.problemWith("PLANET"));
        assertFalse(met(GoalKind.DRONE_DROPOFF, "SHIP"));
        Drone miner = AutomationKit.drone(s, "MINING");
        assertTrue(met(GoalKind.DRONE_DROPOFF, "SHIP"));
        assertFalse(met(GoalKind.DRONE_DROPOFF, "STATION"));

        miner.assignDepositStation(s.starSystem.marketStations.get(0));

        assertTrue(met(GoalKind.DRONE_DROPOFF, "STATION"));
        assertFalse(met(GoalKind.DRONE_DROPOFF, "SHIP"));
    }

    private static TargetInfo asteroid() {
        Vector3f at = new Vector3f(50f, 0f, 0f);
        return new TargetInfo("ROCK", "C-TYPE ASTEROID", List.of(), null, 1f, () -> at);
    }
}
