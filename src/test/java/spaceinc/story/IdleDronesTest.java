package spaceinc.story;

import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** LEDGER speaks up when a working drone runs out of things to do. */
class IdleDronesTest {
    private final GameState s = TestGames.sol();
    private final IdleDrones idle = s.story.idleDrones;
    private double clock;

    @BeforeEach
    void begin() {
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.comms.restore(Set.of());
        s.story.log.restore(List.of());
    }

    /** Lets this much play time pass, then looks at the drones. */
    private void after(double seconds) {
        clock += seconds;
        s.playClock.restore(clock);
        idle.notice(s);
    }

    private List<String> files() {
        for (int i = 0; i < 6; i++) s.story.comms.update(20.0, clock);
        return s.story.log.newestFirst().stream().map(CommsMessage::resource).toList();
    }

    private static void work(Drone d) {
        d.state = Drone.State.TRANSIT_TO_TARGET;
        d.targetName = "CERES";
    }

    private static void finish(Drone d) {
        d.clearJob();
        d.state = Drone.State.FOLLOW_SHIP;
    }

    @Test
    void aMinerThatStopsWorkingIsReportedOnceItHasStayedIdle() {
        Drone miner = AutomationKit.drone(s, "MINING");
        work(miner);
        after(1.0);
        finish(miner);
        after(1.0);
        assertTrue(files().isEmpty());

        after(IdleDrones.SETTLE_SECONDS);
        List<String> said = files();
        assertEquals(1, said.size());
        assertTrue(said.getFirst().contains("vo_ledger_drone_idle_mining_"));
        assertTrue(s.statusMsg.endsWith(" IS IDLE"));

        after(30.0);
        assertEquals(1, files().size());
    }

    @Test
    void aDroneJustLaunchedOrBetweenJobsIsNotReported() {
        AutomationKit.drone(s, "BUILDER");
        after(10.0);

        Drone hauler = AutomationKit.drone(s, "LOGISTICS");
        work(hauler);
        after(1.0);
        finish(hauler);
        after(1.0);
        work(hauler);
        after(10.0);

        assertTrue(files().isEmpty());
    }

    @Test
    void guardsAndMedicsAreNeverReported() {
        for (String type : List.of("COMBAT", "REPAIR")) {
            Drone d = AutomationKit.drone(s, type);
            d.state = Drone.State.GUARDING;
            after(1.0);
            d.state = Drone.State.FOLLOW_SHIP;
        }
        after(10.0);
        assertTrue(files().isEmpty());
    }

    @Test
    void eachKindHasItsOwnLines() {
        Drone builder = AutomationKit.drone(s, "BUILDER");
        Drone hauler = AutomationKit.drone(s, "LOGISTICS");
        work(builder);
        work(hauler);
        after(1.0);
        finish(builder);
        finish(hauler);
        after(1.0);
        after(IdleDrones.SETTLE_SECONDS);

        List<String> said = files();
        assertTrue(said.stream().anyMatch(f -> f.contains("drone_idle_builder_")));
        assertTrue(said.stream().anyMatch(f -> f.contains("drone_idle_logistics_")));
    }
}
