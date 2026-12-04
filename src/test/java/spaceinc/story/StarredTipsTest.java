package spaceinc.story;

import spaceinc.combat.Wreck;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The first batch of LEDGER's tips after the recycler and the second drone: each comes when it is due, and not when it is not needed. */
class StarredTipsTest {
    private final GameState s = TestGames.sol();

    @BeforeEach
    void begin() {
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.tours.restore(Map.of());
        s.story.induction.restore(new Induction.Saved(Induction.Status.DONE, 0, false));
        s.story.comms.restore(Set.of());
        s.ship.fitting.clear();
        s.settings.setLedgerTips(true);
        s.credits = 0;
        s.ship.inventory.maxMassKg = 1e9;
        s.ship.inventory.maxVolumeM3 = 1e9;
    }

    /** True if the tip is said when the tips are next looked at. */
    private boolean says(String id) {
        s.playClock.restore(s.playClock.seconds() + 2.0);
        s.story.tips.notice(s);
        return s.story.tips.said(s, id);
    }

    private void fillHold(double share) {
        TestGames.give(s.ship.inventory, "EL_CU", 10);
        s.ship.inventory.maxMassKg = s.ship.inventory.getUsedMassKg() / share;
    }

    private Drone miner() {
        Drone d = AutomationKit.drone(s, "MINING");
        d.depositMode = Drone.DepositMode.PLAYER_SHIP;
        return d;
    }

    @Test
    void theOreScannerWithTwoMinersOutAndTheCreditsForIt() {
        miner();
        s.credits = 2800;
        assertFalse(says("ore_scanner"));
        miner();
        TestGames.give(s.ship.inventory, "MOD_ORE_SCANNER", 1);
        assertFalse(says("ore_scanner"));
        s.ship.inventory.items.removeIf(i -> i.id.equals("MOD_ORE_SCANNER"));
        assertTrue(says("ore_scanner"));
    }

    @Test
    void salvagingWhenWrecksAreHereAndAMinerIsOut() {
        s.combat.wrecks.leave(new Wreck.Site(s.currentSystemId, new Vector3f(), "DRONE HULK"), 3, 0.0);
        assertFalse(says("salvaging"));
        Drone d = miner();
        d.salvaging = true;
        assertFalse(says("salvaging"));
        d.salvaging = false;
        assertTrue(says("salvaging"));
    }

    @Test
    void theDropoffWhenMinersDeliverToAFullHold() {
        Drone d = miner();
        TestGames.give(s.ship.inventory, "MOD_CARGO_EXPANDER", 1);
        fillHold(0.92);
        assertFalse(says("dropoff"));
        fillHold(0.96);
        d.depositMode = Drone.DepositMode.STATION;
        assertFalse(says("dropoff"));
        d.depositMode = Drone.DepositMode.PLAYER_SHIP;
        assertTrue(says("dropoff"));
    }

    @Test
    void theCargoPodWhenTheHoldIsNearlyFull() {
        fillHold(0.85);
        assertFalse(says("cargo_expander"));
        fillHold(0.91);
        assertTrue(says("cargo_expander"));
    }

    @Test
    void jumpGatesWhenOneIsSelected() {
        assertFalse(says("jump_gates"));
        s.selectedTarget = new TargetInfo("GATE", "JUMP GATE", List.of(), null, 1f, "ALPHA", Vector3f::new);
        assertTrue(says("jump_gates"));
    }
}
