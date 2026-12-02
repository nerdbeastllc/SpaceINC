package spaceinc.ui.fleet;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.drones.FleetCommand;
import spaceinc.game.GameState;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.hud.HudOverlay;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The fleet command window as drawn: the drone list, the order lists and their buttons. */
@GraphicsTest
class FleetOverlayTest {
    private static ScreenHud hud;

    private GameState game;
    private TestUi ui;

    @BeforeAll
    static void createHud() {
        hud = new ScreenHud();
    }

    @AfterAll
    static void dispose() {
        if (hud != null) hud.dispose();
    }

    @BeforeEach
    void openFleet() {
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        ui = new TestUi(game);
        game.fleet.open = true;
    }

    private HudOverlay.Rgba colorOf(String text) {
        return hud.exactly(text).color();
    }

    @Test
    void withNoDronesTheWindowSaysHowToDeploySome() {
        hud.show(game);

        assertTrue(hud.says("FLEET COMMAND"));
        assertTrue(hud.says("NO DRONES DEPLOYED - DEPLOY THEM FROM YOUR CARGO HOLD [I]"));
        assertTrue(hud.says("NO DRONES HERE TAKE ORDERS"));
        assertEquals(HudOverlay.MUTED, colorOf("STOP"));
    }

    @Test
    void eachDroneIsListedUnderTheHeadings() {
        Drone miner = ScreenScenes.drone(game, "MINING");

        hud.show(game);

        FleetRoster.HEADINGS.forEach(heading -> assertTrue(hud.says(heading), heading));
        assertTrue(hud.says("#" + miner.id + " MINING"));
        assertTrue(hud.says("IDLE"));
        assertTrue(hud.says("0/" + miner.cargoCapacity));
        assertTrue(hud.says("NONE SELECTED - ORDERS GO TO ALL 1 DRONE(S) HERE"));
        assertEquals(HudOverlay.WHITE, colorOf("STOP"));
    }

    @Test
    void aSelectedDroneIsTickedAndCounted() {
        Drone first = ScreenScenes.drone(game, "MINING");
        ScreenScenes.drone(game, "MINING");
        hud.show(game);
        long otherTicks = hud.texts().stream().filter("[X]"::equals).count(); // the warp button's hint
        game.fleet.toggleSelected(first.id);

        hud.show(game);

        assertEquals(otherTicks + 1, hud.texts().stream().filter("[X]"::equals).count());
        assertEquals(1, hud.texts().stream().filter("[ ]"::equals).count());
        assertTrue(hud.says("ORDERS GO TO 1 SELECTED DRONE(S)"));
    }

    @Test
    void aDroneInAnotherSystemIsGreyedAndCannotBeViewedOrTicked() {
        game.deployedDrones.add(new Drone(1, DroneType.find("MINING"), "VEGA", game.ship.position));

        hud.show(game);

        assertEquals(HudOverlay.MUTED, colorOf("AWAY"));
        assertFalse(hud.texts().contains("VIEW") || hud.texts().contains("[ ]"));
    }

    @Test
    void theViewButtonPointsTheCameraAtItsDrone() {
        Drone miner = ScreenScenes.drone(game, "MINING");

        hud.click(ui, "VIEW");

        assertEquals(miner, game.selectedTarget.drone);
    }

    @ParameterizedTest
    @CsvSource({ "ALL, 2", "MINERS, 1", "BUILDERS, 1", "IDLE, 2", "NONE, 0" })
    void theSelectButtonsAreWhereTheyAreDrawn(String label, int selected) {
        ScreenScenes.drone(game, "MINING");
        ScreenScenes.drone(game, "BUILDER");

        // The first text so lettered is the button; a drone's status can read the same.
        ScreenHud.Label button = hud.show(game).labels.stream().filter(l -> l.text().equals(label))
            .findFirst().orElseThrow();
        ui.click(button.middleX(), button.middleY());

        assertEquals(selected, FleetCommand.selected(game).size());
    }

    @ParameterizedTest
    @CsvSource({ "SET TARGET, TARGETS", "SET DROPOFF, DROPOFFS" })
    void theOrderButtonsOpenTheirListsAndCancelComesBack(String label, FleetState.Page page) {
        ScreenScenes.drone(game, "MINING");

        hud.click(ui, label);
        assertEquals(page, game.fleet.page);
        hud.click(ui, "CANCEL");

        assertEquals(FleetState.Page.ROSTER, game.fleet.page);
    }

    @ParameterizedTest
    @CsvSource({ "STOP, FOLLOW_SHIP", "RECALL, RECALLING" })
    void theStopAndRecallButtonsOrderTheDrones(String label, Drone.State state) {
        Drone miner = ScreenScenes.drone(game, "MINING");
        miner.state = Drone.State.TRANSIT_TO_TARGET;

        hud.click(ui, label);

        assertEquals(state, miner.state);
    }

    @Test
    void theTargetListShowsPlacesToMineWithTheirOres() {
        Drone miner = ScreenScenes.drone(game, "MINING");
        game.fleet.show(FleetState.Page.TARGETS);

        hud.show(game);
        FleetChoices.Choice first = FleetChoices.of(game).get(0);

        assertTrue(hud.says("CHOOSE A TARGET"));
        assertTrue(hud.says("FOR AN ASTEROID, CLICK IT IN SPACE AND IT IS LISTED FIRST"));
        assertTrue(hud.says(first.label()));
        hud.click(ui, first.label());
        assertEquals(first.label(), miner.targetName);
    }

    @Test
    void aLockedAsteroidIsListedFirstAsTheHintSays() {
        ScreenScenes.drone(game, "MINING");
        game.selectedTarget = game.asteroidField.getTargetInfo(3, game.starSystem::orbitTime);
        game.fleet.show(FleetState.Page.TARGETS);

        hud.show(game);

        ScreenHud.Label locked = hud.label("LOCKED: ");
        assertEquals(FleetLayout.of(game).listTop() + 8f, locked.y());
        assertTrue(locked.text().endsWith(" #0004"), locked.text());
    }

    @Test
    void theDropoffListShowsTheShipAndTheStations() {
        ScreenScenes.drone(game, "MINING");
        game.fleet.show(FleetState.Page.DROPOFFS);

        hud.show(game);

        assertTrue(hud.says("CHOOSE A DROPOFF"));
        assertTrue(hud.says("PLAYER CORVETTE"));
        assertTrue(hud.says("STATION HANGAR"));
        assertFalse(hud.says("FOR AN ASTEROID"));
    }

    @Test
    void anEmptyTargetListSaysSo() {
        ScreenScenes.drone(game, "COMBAT");
        game.fleet.show(FleetState.Page.TARGETS);

        assertTrue(hud.show(game).says("NOTHING HERE FOR THESE DRONES"));
    }

    private List<ScreenHud.Label> rowTexts() {
        FleetLayout at = FleetLayout.of(game);
        return hud.show(game).labels.stream()
            .filter(l -> l.y() >= at.listTop() && l.y() < at.listTop() + at.visibleRows() * 26f)
            .filter(l -> l.x() >= at.x() && l.x() < at.right())
            .toList();
    }

    @Test
    void aLongListShowsOnlyWhatFitsFromTheScrollPosition() {
        for (int i = 0; i < 30; i++) ScreenScenes.drone(game, "MINING");
        game.fleet.scroll = 5;

        long numbers = rowTexts().stream().filter(l -> l.text().endsWith(" MINING")).count();

        assertEquals(FleetLayout.of(game).visibleRows(), numbers);
        assertFalse(hud.texts().contains("#5 MINING"));
        assertTrue(hud.texts().contains("#6 MINING"));
    }

    /** The top of the scrollbar's thumb, or -1 if there is no scrollbar. */
    private float thumbTop() {
        float x = FleetLayout.of(game).scrollbarX() + 1f;
        return hud.show(game).fills.stream().filter(f -> f.area().x() == x && f.area().width() == 6f)
            .map(f -> f.area().y()).findFirst().orElse(-1f);
    }

    @Test
    void theScrollbarAppearsForALongListAndMovesWithIt() {
        ScreenScenes.drone(game, "MINING");
        assertEquals(-1f, thumbTop());
        for (int i = 0; i < 30; i++) ScreenScenes.drone(game, "MINING");
        float top = thumbTop();
        game.fleet.scroll = 99;

        FleetLayout at = FleetLayout.of(game);
        assertEquals(at.listTop(), top);
        assertEquals(at.listTop() + at.scrollTrack().height() - at.thumbHeight(31), thumbTop(), 0.01f);
    }

    /** Every text of the rows stays within the window, however narrow it is. */
    private void assertRowsFit() {
        FleetLayout at = FleetLayout.of(game);
        for (ScreenHud.Label label : rowTexts()) {
            assertTrue(label.x() + label.area().width() <= at.right() - 12f, label.text());
        }
    }

    @ParameterizedTest
    @CsvSource({ "ROSTER", "TARGETS", "DROPOFFS" })
    void longNamesAreCutToFitANarrowWindow(FleetState.Page page) {
        Drone miner = ScreenScenes.drone(game, "MINING");
        miner.targetName = "AN EXCEEDINGLY LONG ASTEROID NAME #1234";
        miner.assignDepositStation(ScreenScenes.station(game));
        game.fleet.width = FleetLayout.MIN_WIDTH;
        game.fleet.show(page);

        assertRowsFit();
    }

    @Test
    void aCutAsteroidNameKeepsItsNumber() {
        Drone miner = ScreenScenes.drone(game, "MINING");
        miner.targetName = "AN EXCEEDINGLY LONG ASTEROID NAME #1234";
        game.fleet.width = FleetLayout.MIN_WIDTH;

        String shown = hud.show(game).label("AN EXC").text();

        assertTrue(shown.endsWith(" #1234") && shown.length() < miner.targetName.length(), shown);
    }

    @ParameterizedTest
    @CsvSource({ "AN EXCEEDINGLY LONG NAME WITH NO NUMBER, AN EXC", "A #123456789012345678901234567890, A #" })
    void otherLongNamesAreSimplyCutShort(String name, String start) {
        ScreenScenes.drone(game, "MINING").targetName = name;
        game.fleet.width = FleetLayout.MIN_WIDTH;

        String shown = hud.show(game).label(start).text();

        assertTrue(name.startsWith(shown) && shown.length() < name.length(), shown);
    }

    @Test
    void theCloseCrossClosesTheWindow() {
        hud.click(ui, "X");

        assertFalse(hud.show(game).says("SELECT:"));
        assertFalse(game.fleet.open);
    }
}
