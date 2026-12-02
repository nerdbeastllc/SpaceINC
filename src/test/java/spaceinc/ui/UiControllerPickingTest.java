package spaceinc.ui;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestUi;
import spaceinc.world.GalaxyMap;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;

/** Choosing things in space with the mouse, and turning and zooming the view. */
class UiControllerPickingTest {
    private static final float MIDDLE_X = TestGames.WIDTH * 0.5f;
    private static final float MIDDLE_Y = TestGames.HEIGHT * 0.5f;

    private GameState game;
    private TestUi ui;

    @BeforeEach
    void newGame() {
        game = TestGames.sol();
        ui = new TestUi(game);
        game.ship.position.set(0f, -90_000f, 0f);
    }

    private void clickMiddle() {
        ui.click(MIDDLE_X, MIDDLE_Y);
    }

    private TargetInfo lookAndClick(Vector3f point) {
        ScreenScenes.aim(game, point);
        clickMiddle();
        return game.selectedTarget;
    }

    @Test
    void clickingTheShipTargetsIt() {
        game.ship.position.set(ScreenScenes.EMPTY_SPACE);

        TargetInfo target = lookAndClick(game.ship.position);

        assertTrue(target.isPlayerShip);
        assertEquals("TARGET LOCKED: PLAYER CORVETTE", game.statusMsg);
    }

    @Test
    void clickingADroneTargetsIt() {
        Drone drone = ScreenScenes.drone(game, "MINING");
        drone.position.set(ScreenScenes.EMPTY_SPACE);

        assertSame(drone, lookAndClick(drone.position).drone);
    }

    @Test
    void clickingAStructureTargetsIt() {
        PlayerStructure depot = ScreenScenes.structure(game, StructureType.STORAGE_DEPOT, true);
        depot.position.set(ScreenScenes.EMPTY_SPACE);

        assertSame(depot, lookAndClick(depot.position).playerStructure);
    }

    @Test
    void theNearerOfTwoThingsInLineIsChosen() {
        PlayerStructure depot = ScreenScenes.structure(game, StructureType.STORAGE_DEPOT, true);
        depot.position.set(ScreenScenes.EMPTY_SPACE);
        ScreenScenes.aim(game, depot.position);
        Drone inFront = ScreenScenes.drone(game, "MINING");
        inFront.position.set(game.camera.getEyePos()).lerp(depot.position, 0.5f);

        clickMiddle();

        assertSame(inFront, game.selectedTarget.drone);
    }

    @Test
    void thingsBehindTheCameraCannotBeChosen() {
        ScreenScenes.aim(game, ScreenScenes.EMPTY_SPACE);
        Vector3f behind = new Vector3f(game.camera.getEyePos()).mul(2f).sub(ScreenScenes.EMPTY_SPACE);
        ScreenScenes.drone(game, "MINING").position.set(behind);
        ScreenScenes.structure(game, StructureType.STORAGE_DEPOT, true).position.set(behind);
        game.asteroidField = null;

        clickMiddle();

        assertNull(game.selectedTarget);
        assertEquals("", game.statusMsg);
    }

    @Test
    void thingsInAnotherSystemCannotBeChosen() {
        Drone away = new Drone(1, DroneType.find("MINING"), "VEGA", ScreenScenes.EMPTY_SPACE);
        game.deployedDrones.add(away);
        game.playerStructures.add(new PlayerStructure("PSTRUCT_1", "VEGA", StructureType.STORAGE_DEPOT,
            ScreenScenes.EMPTY_SPACE));

        assertNull(lookAndClick(ScreenScenes.EMPTY_SPACE));
    }

    @Test
    void clickingEmptySpaceDropsTheTarget() {
        game.selectedTarget = TargetInfo.forPlayerShip(game.ship);

        assertNull(lookAndClick(ScreenScenes.EMPTY_SPACE));
    }

    @ParameterizedTest
    @ValueSource(strings = { "MERCURY", "EARTH", "SATURN" })
    void clickingAPlanetTargetsIt(String name) {
        StarSystem.Planet planet = TestGames.planet(game, name);
        game.cameraFocus.lookAt(game.starSystem.describe(planet));
        game.asteroidField = null;

        assertEquals(name, lookAndClick(planet.position).name);
    }

    @Test
    void clickingAnAsteroidTargetsIt() {
        Vector3f rock = game.asteroidField.getTargetInfo(7, game.starSystem::orbitTime).getPosition();

        TargetInfo target = lookAndClick(rock);

        assertTrue(target.name.matches(".+ #\\d{4}"), target.name);
        assertFalse(target.deposits.isEmpty());
    }

    private void rightDrag(float fromX, float fromY, float toX, float toY) {
        ui.ui.handleRightButton(GLFW_PRESS, fromX, fromY);
        ui.ui.handleMouseMove(toX, toY);
        ui.ui.handleRightButton(GLFW_RELEASE, toX, toY);
    }

    private void showShip() {
        game.ship.position.set(ScreenScenes.EMPTY_SPACE);
        ScreenScenes.aim(game, game.ship.position);
    }

    @Test
    void rightClickingTheShipOpensItsMenu() {
        showShip();

        ui.rightClick(MIDDLE_X, MIDDLE_Y);

        assertTrue(game.shipMenuOpen);
        assertEquals(MIDDLE_X, game.shipMenuX);
        assertEquals(MIDDLE_Y, game.shipMenuY);
    }

    @Test
    void theShipMenuStaysInsideTheWindow() {
        showShip();
        game.resizeWindow(200, 60);

        // The ship is in the middle, too near the right and bottom edges for the whole menu.
        ui.rightClick(100f, 30f);

        assertTrue(game.shipMenuOpen);
        assertEquals(36f, game.shipMenuX);
        assertEquals(16f, game.shipMenuY);
    }

    @Test
    void rightClickingElsewhereClosesTheShipMenu() {
        showShip();
        game.shipMenuOpen = true;

        ui.rightClick(30f, 600f);

        assertFalse(game.shipMenuOpen);
    }

    @Test
    void choosingTheShipMenuOpensTheCargoHold() {
        showShip();
        ui.rightClick(MIDDLE_X, MIDDLE_Y);

        ui.click(MIDDLE_X + 20f, MIDDLE_Y + 10f);

        assertTrue(game.inventoryOpen);
        assertFalse(game.shipMenuOpen);
    }

    @Test
    void clickingAwayFromTheShipMenuDismissesIt() {
        showShip();
        ui.rightClick(MIDDLE_X, MIDDLE_Y);

        ui.click(MIDDLE_X - 40f, MIDDLE_Y - 40f);

        assertFalse(game.shipMenuOpen);
        assertFalse(game.inventoryOpen);
    }

    @Test
    void draggingWithTheRightButtonTurnsTheViewWithoutOpeningMenus() {
        showShip();
        Vector3f eye = new Vector3f(game.camera.getEyePos());

        rightDrag(MIDDLE_X - 100f, MIDDLE_Y, MIDDLE_X, MIDDLE_Y);
        ScreenScenes.aim(game, game.ship.position);

        assertNotEquals(eye, game.camera.getEyePos());
        assertFalse(game.shipMenuOpen);
        assertFalse(game.rightDragging);
    }

    @Test
    void movingTheMouseWithNoButtonHeldDoesNotTurnTheView() {
        showShip();
        Vector3f eye = new Vector3f(game.camera.getEyePos());

        ui.ui.handleMouseMove(10f, 10f);
        ui.ui.handleMouseMove(400f, 300f);
        ScreenScenes.aim(game, game.ship.position);

        assertEquals(eye.distance(game.camera.getEyePos()), 0f, 0.01f);
    }

    @Test
    void draggingOnTheMapPansIt() {
        game.galaxyMapOpen = true;
        showShip();

        rightDrag(500f, 400f, 530f, 380f);

        assertEquals(30f, game.mapPanX);
        assertEquals(-20f, game.mapPanY);
        assertFalse(game.shipMenuOpen);
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void rightClickingTheShipDoesNothingOnTheMapOrWhilePaused(boolean map) {
        showShip();
        game.galaxyMapOpen = map;
        game.pauseMenuOpen = !map;

        ui.rightClick(MIDDLE_X, MIDDLE_Y);

        assertFalse(game.shipMenuOpen);
    }

    @Test
    void rightClickingCancelsAStructureBeingPlaced() {
        showShip();
        game.placingStructureType = StructureType.STORAGE_DEPOT;

        ui.rightClick(MIDDLE_X, MIDDLE_Y);

        assertNull(game.placingStructureType);
        assertEquals("CANCELLED STRUCTURE PLACEMENT", game.statusMsg);
        assertFalse(game.shipMenuOpen);
    }

    @Test
    void theWheelZoomsTheCamera() {
        float zoom = game.camera.getZoom();

        ui.ui.handleScroll(1, 700f, 600f);

        assertTrue(game.camera.getZoom() < zoom);
    }

    @ParameterizedTest
    @ValueSource(doubles = { 100, -100, 1 })
    void theWheelZoomsTheMapWithinLimits(double notches) {
        game.galaxyMapOpen = true;
        float camera = game.camera.getZoom();

        ui.ui.handleScroll(notches, 700f, 450f);

        float expected = Math.max(0.28f, Math.min(5.0f, 0.72f * (float) Math.pow(1.12, notches)));
        assertEquals(expected, game.mapZoom, 1e-4f);
        assertEquals(camera, game.camera.getZoom());
    }

    @Test
    void clickingAStarOnTheMapJumpsThere() {
        game.galaxyMapOpen = true;
        game.mapPanX = 5f;
        GalaxyMap.SystemNode sirius = game.galaxyMap.findById("SIRIUS");
        float width = GalaxyMap.panelWidth(game.winWidth), height = GalaxyMap.panelHeight(game.winHeight);
        float x = MIDDLE_X + game.mapPanX + sirius.mapX * width * 0.36f * game.mapZoom;
        float y = (game.winHeight - height) * 0.5f + height * 0.54f + sirius.mapY * height * 0.30f * game.mapZoom;

        ui.click(x, y);

        assertEquals("SIRIUS", game.currentSystemId);
        assertNull(game.selectedTarget);
    }

    @Test
    void clickingTheMapBesideTheStarsChoosesNothingInSpace() {
        showShip();
        game.galaxyMapOpen = true;

        clickMiddle();

        assertTrue(game.galaxyMapOpen);
        assertNull(game.selectedTarget);
    }

    @Test
    void aGameWithoutAnAsteroidFieldCanStillPickTheShip() {
        game.asteroidField = null;
        game.ship.position.set(ScreenScenes.EMPTY_SPACE);

        assertNotNull(lookAndClick(game.ship.position));
    }
}
