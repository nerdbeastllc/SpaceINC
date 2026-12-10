package spaceinc.drones;

import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.testsupport.AutomationKit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A drone mines pure rock faster and poor rock slower; salvage and wells are not rock. */
class PurityMiningTest {
    private GameState game;
    private Drone miner;
    private float usual;

    @BeforeEach
    void newGame() {
        game = AutomationKit.game();
        game.ship.fitting.clear();
        miner = AutomationKit.drone(game, "MINING");
        miner.targetDeposits = List.of(AutomationKit.deposit("HEMATITE", 100));
        usual = DroneController.secondsPerUnit(game, miner);
    }

    private static List<MineralRegistry.OreDeposit> rock(int purity) {
        return List.of(new MineralRegistry.OreDeposit(MineralRegistry.requireOre("HEMATITE"), 100, purity));
    }

    @Test
    void frontierRockComesOutFasterAndCoreRockSlower() {
        miner.targetDeposits = rock(80);
        assertEquals(usual / 1.3f, DroneController.secondsPerUnit(game, miner), 1e-4);

        miner.targetDeposits = rock(20);
        assertEquals(usual / 0.7f, DroneController.secondsPerUnit(game, miner), 1e-4);
    }

    @Test
    void salvageIsNotRockAndKeepsTheUsualPace() {
        miner.targetDeposits = rock(95);
        miner.takeTargetUnit = () -> true;

        assertEquals(usual, DroneController.secondsPerUnit(game, miner), 1e-6);
    }
}
