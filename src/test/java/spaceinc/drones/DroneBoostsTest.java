package spaceinc.drones;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.testsupport.AutomationKit;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ore scanner and the telemetry link: what fitting them does for the drones. */
class DroneBoostsTest {
    /** Seconds a mining trip spends filling the hold, with or without an ore scanner: 8 units at 1.25 s. */
    private static final double FILL_SECONDS = 10.0;

    private GameState game;
    private Drone miner;
    private Vector3f rockAt;

    @BeforeEach
    void newGame() {
        game = AutomationKit.game();
        AutomationKit.roomy(game.ship.inventory);
        game.ship.fitting.clear();
        miner = AutomationKit.drone(game, "MINING");
        rockAt = new Vector3f(game.ship.position).add(40f, 0f, 0f);
    }

    private void fit(String itemId) {
        ModSpec mod = ItemCatalog.get().mods.values().stream().filter(m -> m.item().id.equals(itemId)).findFirst().orElseThrow();
        game.ship.fitting.fit(ModSlotType.UTILITY, game.ship.fitting.findEmptySlot(ModSlotType.UTILITY), mod);
    }

    /** Units mined in the time an unboosted drone takes to fill its hold. */
    private int minedInOneFill() {
        miner.assignMiningTarget(AutomationKit.rock("ROCK", rockAt, List.of(AutomationKit.deposit("HEMATITE", 100))));
        assertTrue(AutomationKit.flyUntil(game, 60, () -> miner.state == Drone.State.ORBIT_MINING));
        AutomationKit.fly(game, FILL_SECONDS - 0.05);
        return miner.getTotalCargoCount();
    }

    /** How far the drone flies towards the rock in one second. */
    private float flownInASecond() {
        miner.assignMiningTarget(AutomationKit.rock("ROCK", new Vector3f(rockAt).mul(10f), List.of(AutomationKit.deposit("HEMATITE", 100))));
        Vector3f from = new Vector3f(miner.position);
        AutomationKit.fly(game, 1.0);
        return miner.position.distance(from);
    }

    @Test
    void withoutModsADroneCarriesEightAndFliesAtItsUsualSpeed() {
        assertEquals(7, minedInOneFill(), "the eighth unit comes at exactly ten seconds");
        assertEquals(DroneBoosts.BASE_CARGO, miner.cargoCapacity);
        assertEquals(1f, miner.speedFactor);
    }

    @Test
    void theOreScannerBringsBackTenUnitsATripInTheSameTime() {
        fit("MOD_ORE_SCANNER");
        assertEquals(9, minedInOneFill(), "a unit a second: the tenth comes at ten seconds");
        assertEquals(10, miner.cargoCapacity);
        assertTrue(AutomationKit.flyUntil(game, 5, () -> miner.state == Drone.State.RETURN_TO_SHIP));
        assertEquals(10, miner.getTotalCargoCount());
    }

    @Test
    void theTelemetryLinkMakesDronesFlyAQuarterFaster() {
        float usual = flownInASecond();

        newGame();
        fit("MOD_DRONE_LINK");
        float linked = flownInASecond();

        assertEquals(usual * 1.25f, linked, usual * 0.02f);
        assertEquals(1.25f, miner.speedFactor, 1e-6f);
    }

    @Test
    void takingTheModOffPutsTheDroneBack() {
        fit("MOD_ORE_SCANNER");
        DroneController.updateDrones(game, 0.01f);
        assertEquals(10, miner.cargoCapacity);
        game.ship.fitting.clear();
        DroneController.updateDrones(game, 0.01f);
        assertEquals(DroneBoosts.BASE_CARGO, miner.cargoCapacity);
    }
}
