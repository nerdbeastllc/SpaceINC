package spaceinc.ui.fleet;

import spaceinc.drones.Drone;
import spaceinc.drones.FleetCommand;
import spaceinc.game.GameState;
import spaceinc.testsupport.AutomationKit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FleetButtonTest {
    private GameState game;
    private Drone miner;

    @BeforeEach
    void newFleet() {
        game = AutomationKit.game();
        miner = AutomationKit.drone(game, "MINING");
        AutomationKit.drone(game, "BUILDER");
        AutomationKit.drone(game, "COMBAT");
        miner.targetName = "LUNA";
    }

    private List<Integer> selectedIds() {
        return FleetCommand.selected(game).stream().map(d -> d.id).toList();
    }

    @ParameterizedTest
    @CsvSource({"ALL, 1 2 3", "MINERS, 1", "BUILDERS, 2", "IDLE, 2 3"})
    void eachSelectButtonPicksItsDrones(FleetButton.Select button, String ids) {
        button.press(game);

        assertEquals(Arrays.stream(ids.split(" ")).map(Integer::valueOf).toList(), selectedIds());
    }

    @Test
    void haulersSelectsTheLogisticsDrones() {
        Drone hauler = AutomationKit.drone(game, "LOGISTICS");

        FleetButton.Select.HAULERS.press(game);

        assertEquals(List.of(hauler.id), selectedIds());
    }

    @Test
    void noneClearsTheSelection() {
        FleetButton.Select.ALL.press(game);

        FleetButton.Select.NONE.press(game);

        assertEquals(List.of(), selectedIds());
    }

    @Test
    void aButtonMatchingNothingLeavesTheSelectionAlone() {
        game.deployedDrones.removeIf(d -> d.type.canBuild);
        game.fleet.toggleSelected(miner.id);

        FleetButton.Select.BUILDERS.press(game);

        assertEquals(List.of(miner.id), selectedIds());
        assertEquals("NOTHING MATCHES BUILDERS - SELECTION UNCHANGED", game.statusMsg);
    }

    @ParameterizedTest
    @CsvSource({
        "MINING,  true,  true,  true,  true",
        "BUILDER, true,  false, true,  true",
        "COMBAT,  false, false, true,  true",
        "LOGISTICS, true, false, true, true",
    })
    void ordersAreOfferedOnlyToDronesThatCanCarryThemOut(String type, boolean target, boolean dropoff,
                                                         boolean stop, boolean recall) {
        AutomationKit.drone(game, "LOGISTICS");
        game.deployedDrones.removeIf(d -> !d.type.key.equals(type));

        List<Boolean> offered = Arrays.stream(FleetButton.Order.values())
            .map(order -> order.isAvailable(game)).toList();

        assertEquals(List.of(target, dropoff, stop, recall), offered);
    }

    @ParameterizedTest
    @EnumSource(FleetButton.Order.class)
    void noOrderIsOfferedWithoutDrones(FleetButton.Order order) {
        game.deployedDrones.clear();

        assertFalse(order.isAvailable(game));
    }

    @ParameterizedTest
    @CsvSource({"SET_TARGET, TARGETS", "SET_DROPOFF, DROPOFFS"})
    void settingOrdersOpenTheirList(FleetButton.Order order, FleetState.Page page) {
        game.fleet.scroll = 2;

        order.give(game);

        assertEquals(page, game.fleet.page);
        assertEquals(0, game.fleet.scroll);
    }

    @Test
    void stopEndsTheJobs() {
        FleetButton.Order.STOP.give(game);

        assertFalse(miner.hasJob());
    }

    @Test
    void recallBringsTheDronesBack() {
        FleetButton.Order.RECALL.give(game);

        assertTrue(game.deployedDrones.stream().allMatch(d -> d.state == Drone.State.RECALLING));
    }
}
