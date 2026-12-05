package spaceinc.ui;

import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_B;

class BuildUiControllerTest {
    private GameState game;
    private TestUi player;
    private BuildUiController controller;

    @BeforeEach
    void newGame() {
        game = AutomationKit.game();
        player = new TestUi(game);
        controller = new BuildUiController(game);
    }

    private float menuX() {
        return (game.winWidth - BuildOverlay.MODAL_W) * 0.5f;
    }

    private float menuY() {
        return (game.winHeight - BuildOverlay.MODAL_H) * 0.5f;
    }

    private void chooseRow(int row) {
        player.key(GLFW_KEY_B);
        player.click(menuX() + 100f, menuY() + 44f + row * (BuildOverlay.ROW_H + 8f) + 10f);
    }

    /** A point on the build plane with nothing near it. */
    private Vector3f openSpace() {
        return new Vector3f(game.ship.position.x + 6f, 0f, game.ship.position.z + 4f);
    }

    private void pointAt(Vector3f spot) {
        HudOverlay.Pos screen = AutomationKit.onScreen(game, spot);
        player.ui.handleMouseMove(screen.x, screen.y);
    }

    private void clickAt(Vector3f spot) {
        HudOverlay.Pos screen = AutomationKit.onScreen(game, spot);
        player.click(screen.x, screen.y);
    }

    @ParameterizedTest
    @EnumSource(value = StructureType.class, names = {"SURFACE_MINE", "GAS_HARVESTER", "SETTLEMENT", "JUMP_GATE"}, mode = EnumSource.Mode.EXCLUDE)
    void choosingAStructureStartsPlacingIt(StructureType type) {
        chooseRow(type.ordinal());

        assertEquals(type, game.placingStructureType);
        assertFalse(game.buildMenuOpen);
        assertTrue(game.statusMsg.startsWith("CLICK IN SPACE TO PLACE " + type.displayName));
    }

    @Test
    void theCloseButtonShutsTheMenu() {
        game.buildMenuOpen = true;

        boolean used = controller.handleLeftClick(menuX() + BuildOverlay.MODAL_W - 16f, menuY() + 15f);

        assertTrue(used);
        assertFalse(game.buildMenuOpen);
        assertNull(game.placingStructureType);
    }

    @Test
    void clicksOnTheMenuBackgroundStayInTheMenu() {
        game.buildMenuOpen = true;

        assertTrue(controller.handleLeftClick(menuX() + 4f, menuY() + 4f));

        assertTrue(game.buildMenuOpen);
        assertNull(game.placingStructureType);
    }

    @Test
    void clicksBesideTheMenuPassThrough() {
        game.buildMenuOpen = true;

        assertFalse(controller.handleLeftClick(menuX() - 20f, menuY()));
    }

    @Test
    void aClosedMenuIgnoresClicks() {
        assertFalse(controller.handleLeftClick(menuX() + 100f, menuY() + 60f));

        assertNull(game.placingStructureType);
    }

    @Test
    void theOutlineFollowsTheMouseOverTheBuildPlane() {
        game.placingStructureType = StructureType.STORAGE_DEPOT;

        pointAt(openSpace());

        assertTrue(game.placementPos.distance(openSpace()) < 0.2f);
        assertEquals(0f, game.placementPos.y);
        assertTrue(game.placementValid);
    }

    @Test
    void theMouseMovesNoOutlineWhenNothingIsBeingPlaced() {
        pointAt(openSpace());

        assertEquals(new Vector3f(), game.placementPos);
        assertFalse(game.placementValid);
    }

    @Test
    void clickingPlacesAStructureUnderConstruction() {
        chooseRow(StructureType.ORBITAL_FACTORY.ordinal());

        clickAt(openSpace());

        PlayerStructure placed = game.playerStructures.get(0);
        assertAll(
            () -> assertEquals("PSTRUCT_1", placed.id),
            () -> assertEquals("SOL", placed.systemId),
            () -> assertTrue(placed.proto),
            () -> assertTrue(placed.position.distance(openSpace()) < 0.2f),
            () -> assertSame(placed, game.selectedTarget.playerStructure),
            () -> assertNull(game.placingStructureType));
    }

    @Test
    void eachPlacedStructureHasItsOwnId() {
        chooseRow(0);
        clickAt(openSpace());
        chooseRow(1);
        clickAt(openSpace().add(-14f, 0f, 0f));

        assertEquals(2, game.playerStructures.stream().map(p -> p.id).distinct().count());
    }

    @Test
    void aBlockedSpotRefusesTheStructure() {
        AutomationKit.structure(game, StructureType.STORAGE_DEPOT, 6f);
        chooseRow(0);

        clickAt(new Vector3f(game.ship.position.x + 6f, 0f, game.ship.position.z));

        assertEquals(1, game.playerStructures.size());
        assertEquals(StructureType.PLAYER_STATION, game.placingStructureType);
        assertTrue(game.statusMsg.startsWith("CANNOT PLACE HERE"));
    }

    private boolean validAt(Vector3f spot) {
        game.camera.update(10f, spot, (float) game.winWidth / game.winHeight);
        game.placingStructureType = StructureType.STORAGE_DEPOT;
        controller.updatePlacementCursor(game.winWidth * 0.5f, game.winHeight * 0.5f);
        return game.placementValid;
    }

    private static Vector3f beside(Vector3f body, float distance) {
        return new Vector3f(body.x + distance, 0f, body.z);
    }

    @Test
    void structuresKeepClearOfStars() {
        StarSystem.StarBody sun = game.starSystem.stars.get(0);
        float limit = sun.starType.radius + StructureType.STORAGE_DEPOT.radius + 14f;

        assertFalse(validAt(beside(sun.position, limit - 1f)));
        assertTrue(validAt(beside(sun.position, limit + 1f)));
    }

    @Test
    void structuresKeepClearOfPlanets() {
        StarSystem.Planet mars = TestGames.planet(game, "MARS");
        mars.position.y = 0f;
        float limit = mars.radius + StructureType.STORAGE_DEPOT.radius + 8f;

        assertFalse(validAt(beside(mars.position, limit - 1f)));
        assertTrue(validAt(beside(mars.position, limit + 1f)));
    }

    @Test
    void structuresKeepClearOfStations() {
        StarSystem.MarketStation station = AutomationKit.market(game);
        station.position.set(openSpace());

        assertFalse(validAt(beside(station.position, 3f)));
    }

    @Test
    void structuresOfOtherSystemsDoNotBlock() {
        game.playerStructures.add(new PlayerStructure("P", "VEGA", StructureType.STORAGE_DEPOT, openSpace()));

        assertTrue(validAt(openSpace()));
    }

    /** Looks along the build plane, so that the screen's upper half shows no part of it. */
    private void lowerCamera() {
        game.camera.orbit(0f, -10f);
        game.camera.update(10f, game.ship.position, (float) game.winWidth / game.winHeight);
        game.placingStructureType = StructureType.STORAGE_DEPOT;
    }

    private float rayHeight(float screenY) {
        Vector3f origin = new Vector3f(), direction = new Vector3f();
        game.camera.screenToRay(100f, screenY, game.winWidth, game.winHeight, origin, direction);
        return direction.y;
    }

    @Test
    void theSkyIsNoPlaceToBuild() {
        lowerCamera();
        game.placementValid = true;

        controller.updatePlacementCursor(100f, 0f);

        assertTrue(rayHeight(0f) > 0f);
        assertFalse(game.placementValid);
    }

    @Test
    void theHorizonIsNoPlaceToBuild() {
        lowerCamera();
        float above = 0f, below = game.winHeight;
        for (int i = 0; i < 60; i++) {
            float middle = (above + below) * 0.5f;
            if (rayHeight(middle) > 0f) above = middle;
            else below = middle;
        }
        game.placementValid = true;

        controller.updatePlacementCursor(100f, above);

        assertTrue(Math.abs(rayHeight(above)) < 1e-4f);
        assertFalse(game.placementValid);
    }
}
