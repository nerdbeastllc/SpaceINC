package spaceinc.ui.fleet;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.drones.FleetCommand;
import spaceinc.game.GameState;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.WindowRect;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_C;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;

/** Choosing drones and giving orders in the fleet command window, with the mouse. */
class FleetControllerTest {
    private GameState game;
    private TestUi player;
    private Drone first;
    private Drone second;

    @BeforeEach
    void openWindow() {
        TestSandbox.empty();
        game = AutomationKit.game();
        player = new TestUi(game);
        first = AutomationKit.drone(game, "MINING");
        second = AutomationKit.drone(game, "MINING");
        player.key(GLFW_KEY_C);
    }

    private FleetLayout at() {
        return FleetLayout.of(game);
    }

    private void clickRow(int position) {
        player.click(at().row(position).x() + 60f, AutomationKit.midY(at().row(position)));
    }

    private void clickOrder(FleetButton.Order order) {
        player.click(at().orderButton(order.ordinal()));
    }

    private int positionOf(String label) {
        List<String> labels = FleetChoices.of(game).stream().map(FleetChoices.Choice::label).toList();
        assertTrue(labels.contains(label), label + " is not offered");
        return labels.indexOf(label);
    }

    @Test
    void theKeyOpensAndClosesTheWindow() {
        assertTrue(game.fleet.open);
        assertEquals("OPENED FLEET COMMAND", game.statusMsg);

        player.key(GLFW_KEY_C);

        assertFalse(game.fleet.open);
        assertEquals("CLOSED FLEET COMMAND", game.statusMsg);
    }

    @Test
    void reopeningStartsOnTheDroneList() {
        game.fleet.show(FleetState.Page.TARGETS);

        FleetController.toggle(game);
        FleetController.toggle(game);

        assertEquals(FleetState.Page.ROSTER, game.fleet.page);
    }

    @Test
    void theCloseButtonClosesIt() {
        player.click(at().closeButton());

        assertFalse(game.fleet.open);
    }

    @Test
    void clickingARowSelectsAndDeselectsItsDrone() {
        clickRow(1);
        assertEquals(List.of(second), FleetCommand.selected(game));

        clickRow(1);
        assertEquals(List.of(), FleetCommand.selected(game));
    }

    @Test
    void dronesAwayOrRecallingCannotBeSelected() {
        second.state = Drone.State.RECALLING;
        Drone away = new Drone(9, DroneType.find("MINING"), "VEGA", new Vector3f());
        game.deployedDrones.add(away);

        clickRow(1);
        clickRow(2);

        assertFalse(game.fleet.isSelected(second.id) || game.fleet.isSelected(away.id));
    }

    @Test
    void theViewButtonTurnsTheCameraToTheDrone() {
        player.click(at().viewButton(1));

        assertSame(second, game.selectedTarget.drone);
        assertFalse(game.cameraFocus.isOnShip());
        assertFalse(game.fleet.isSelected(second.id));
        assertEquals("CAMERA FOCUS: MINING DRONE #2", game.statusMsg);
    }

    @Test
    void aSelectButtonSelectsDrones() {
        player.click(at().selectButton(FleetButton.Select.ALL.ordinal()));

        assertEquals(List.of(first, second), FleetCommand.selected(game));
    }

    @Test
    void clicksOnEmptyPartsOfTheWindowStayInIt() {
        WindowRect belowTheRows = at().row(at().visibleRows() - 1);

        assertTrue(FleetController.press(game, belowTheRows.x() + 50f, AutomationKit.midY(belowTheRows)));
        assertEquals(List.of(), FleetCommand.selected(game));
    }

    @Test
    void clicksOutsideTheWindowPassThrough() {
        assertFalse(FleetController.press(game, 5f, 5f));
        assertFalse(FleetController.scroll(game, 5f, 5f, -1.0));
    }

    @Test
    void theGalaxyMapCoversTheWindow() {
        game.galaxyMapOpen = true;

        assertFalse(FleetController.press(game, AutomationKit.midX(at().bounds()), at().listTop()));
    }

    @Test
    void aTargetIsChosenFromAList() {
        clickRow(0);
        clickOrder(FleetButton.Order.SET_TARGET);
        assertEquals(FleetState.Page.TARGETS, game.fleet.page);

        player.click(at().row(positionOf("MERCURY")));

        assertEquals("MERCURY", first.targetName);
        assertFalse(second.hasJob());
        assertEquals(FleetState.Page.ROSTER, game.fleet.page);
    }

    @Test
    void aDropoffIsChosenFromAList() {
        clickOrder(FleetButton.Order.SET_DROPOFF);

        player.click(at().row(1));

        assertEquals(AutomationKit.market(game).id, first.depositStationId);
        assertEquals(FleetState.Page.ROSTER, game.fleet.page);
    }

    @Test
    void aScrolledListGivesTheOrderShownOnTheRow() {
        clickOrder(FleetButton.Order.SET_TARGET);
        game.fleet.scroll = 2;
        String shown = FleetChoices.of(game).get(2).label();

        player.click(at().row(0));

        assertEquals(shown, first.targetName);
    }

    @Test
    void theCancelButtonLeavesTheOrdersAlone() {
        clickOrder(FleetButton.Order.SET_TARGET);

        player.click(at().orderButton(0));

        assertEquals(FleetState.Page.ROSTER, game.fleet.page);
        assertFalse(first.hasJob());
    }

    @Test
    void aClickOnNoChoiceKeepsTheListOpen() {
        clickOrder(FleetButton.Order.SET_DROPOFF);

        player.click(at().row(at().visibleRows() - 1));

        assertEquals(FleetState.Page.DROPOFFS, game.fleet.page);
    }

    @Test
    void anUnavailableOrderDoesNothing() {
        game.deployedDrones.clear();
        AutomationKit.drone(game, "COMBAT");

        clickOrder(FleetButton.Order.SET_DROPOFF);

        assertEquals(FleetState.Page.ROSTER, game.fleet.page);
    }

    @Test
    void theStopAndRecallButtonsOrderTheSelection() {
        first.targetName = "MARS";
        clickRow(0);

        clickOrder(FleetButton.Order.STOP);
        assertFalse(first.hasJob());

        clickOrder(FleetButton.Order.RECALL);
        assertEquals(Drone.State.RECALLING, first.state);
        assertEquals(Drone.State.FOLLOW_SHIP, second.state);
    }

    @Test
    void escapeStepsBackFromAChoiceBeforeItPauses() {
        clickOrder(FleetButton.Order.SET_TARGET);

        player.key(GLFW_KEY_ESCAPE);
        assertEquals(FleetState.Page.ROSTER, game.fleet.page);
        assertFalse(game.pauseMenuOpen);

        player.key(GLFW_KEY_ESCAPE);
        assertFalse(game.fleet.open);
        assertFalse(game.pauseMenuOpen);

        player.key(GLFW_KEY_ESCAPE);
        assertTrue(game.pauseMenuOpen);
    }

    @Test
    void thereIsNoChoiceToCancelInAClosedWindow() {
        game.fleet.show(FleetState.Page.TARGETS);
        game.fleet.open = false;

        assertFalse(FleetController.cancelChoice(game));
    }

    @Test
    void theRowCountFollowsThePage() {
        assertEquals(2, FleetController.rowCount(game));

        game.fleet.show(FleetState.Page.DROPOFFS);

        assertAll(() -> assertEquals(1 + game.starSystem.marketStations.size(), FleetController.rowCount(game)));
    }
}
