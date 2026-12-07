package spaceinc.ui;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.ship.ShipTanks;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.world.GalaxyMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;

class GalaxyMapControllerTest {
    private GameState game;

    @BeforeEach
    void openMap() {
        game = TestGames.sol();
        game.galaxyMapOpen = true;
    }

    /** Where the map draws a system's star, by the same sums as the overlay that draws it. */
    private HudOverlay.Pos star(String id) {
        float mw = GalaxyMap.panelWidth(game.winWidth);
        float mh = GalaxyMap.panelHeight(game.winHeight);
        float centreX = (game.winWidth - mw) * 0.5f + mw * 0.5f + game.mapPanX;
        float centreY = (game.winHeight - mh) * 0.5f + mh * 0.54f + game.mapPanY;
        GalaxyMap.SystemNode node = game.galaxyMap.findById(id);
        return new HudOverlay.Pos(centreX + node.mapX * mw * 0.36f * game.mapZoom,
            centreY + node.mapY * mh * 0.30f * game.mapZoom);
    }

    private void clickStar(String id, float asideX, float asideY) {
        HudOverlay.Pos at = star(id);
        GalaxyMapController.click(game, at.x + asideX, at.y + asideY);
    }

    @Test
    void clickingAStarJumpsThereAndClosesTheMap() {
        clickStar("CENTAURI", 0f, 0f);

        assertEquals("CENTAURI", game.currentSystemId);
        assertFalse(game.galaxyMapOpen);
        assertTrue(game.ship.tanks.isEmpty(ShipTanks.Tank.XENON));
    }

    @Test
    void theMapStaysOpenWhenTheShipCannotJump() {
        clickStar("SOL", 0f, 0f);

        assertEquals("SOL", game.currentSystemId);
        assertTrue(game.galaxyMapOpen);
        assertTrue(game.statusMsg.startsWith("ALREADY IN THE SOL SYSTEM"), game.statusMsg);
    }

    @Test
    void clickingEmptySpaceDoesNothing() {
        GalaxyMapController.click(game, 5f, 5f);

        assertEquals("SOL", game.currentSystemId);
        assertTrue(game.galaxyMapOpen);
        assertEquals("", game.statusMsg);
    }

    @ParameterizedTest
    @CsvSource({"150, -70, 1.0", "-200, 90, 2.0", "0, 0, 0.28"})
    void starsAreWhereAPannedAndZoomedMapShowsThem(float panX, float panY, float zoom) {
        game.mapPanX = panX;
        game.mapPanY = panY;
        game.mapZoom = zoom;

        clickStar("SIRIUS", 0f, 0f);

        assertEquals("SIRIUS", game.currentSystemId);
    }

    /** The reach of a click grows with the zoom, between a smallest and a largest size. */
    @ParameterizedTest
    @CsvSource({"0.28, 19, true", "0.28, 21, false", "1.0, 25, true", "1.0, 27, false",
        "5.0, 46, true", "5.0, 48, false"})
    void nearMissesCountWithinReach(float zoom, float aside, boolean hits) {
        game.mapZoom = zoom;
        HudOverlay.Pos target = star("CENTAURI");
        game.mapPanX = 700f - target.x;
        game.mapPanY = 450f - target.y;

        clickStar("CENTAURI", aside, 0f);

        assertEquals(hits ? "CENTAURI" : "SOL", game.currentSystemId);
    }

    @Test
    void aClickMustBeCloseUpAndDownToo() {
        clickStar("CENTAURI", 0f, 40f);

        assertEquals("SOL", game.currentSystemId);
    }

    @Test
    void aOneWayJumpKeepsTheMapOpenUntilClickedAgain() {
        TestGames.takeAll(game.ship.inventory, "EL_XE");
        clickStar("VEGA", 0f, 0f);
        assertTrue(game.galaxyMapOpen);
        assertEquals("SOL", game.currentSystemId);

        clickStar("VEGA", 0f, 0f);

        assertEquals("VEGA", game.currentSystemId);
        assertFalse(game.galaxyMapOpen);
    }

    @Test
    void aMouseClickReachesTheMapThroughTheInterface() {
        HudOverlay.Pos at = star("PROCYON");

        new TestUi(game).click(at.x, at.y);

        assertEquals("PROCYON", game.currentSystemId);
    }

    @ParameterizedTest
    @CsvSource({"50, CENTAURI", "51, SIRIUS", "52, PROCYON"})
    void aNumberKeyJumpsToThatSystem(int key, String expected) {
        assertTrue(GalaxyMapController.pressNumberKey(game, key));

        assertEquals(expected, game.currentSystemId);
        assertFalse(game.galaxyMapOpen);
    }

    @Test
    void theHighestNumberKeyIsTheNinthSystem() {
        game.ship.inventory.addOrStack(ItemCatalog.get().items.get("EL_XE"), 1);

        assertTrue(GalaxyMapController.pressNumberKey(game, GLFW_KEY_9));

        assertEquals(game.galaxyMap.systems.get(8).id, game.currentSystemId);
    }

    @Test
    void theFirstNumberKeyIsHome() {
        assertTrue(GalaxyMapController.pressNumberKey(game, GLFW_KEY_1));

        assertEquals("SOL", game.currentSystemId);
        assertTrue(game.galaxyMapOpen);
    }

    @ParameterizedTest
    @ValueSource(ints = {GLFW_KEY_0, GLFW_KEY_SEMICOLON, GLFW_KEY_M})
    void otherKeysAreLeftAlone(int key) {
        assertFalse(GalaxyMapController.pressNumberKey(game, key));

        assertEquals("SOL", game.currentSystemId);
    }

    @Test
    void numberKeysAreLeftAloneWhileTheMapIsClosed() {
        game.galaxyMapOpen = false;

        assertFalse(GalaxyMapController.pressNumberKey(game, GLFW_KEY_2));

        assertEquals("SOL", game.currentSystemId);
    }

    @Test
    void aStarOutsideTheMapPanelCannotBeClicked() {
        // Pan until the star lies left of the panel, where HudOverlay and SceneRenderer draw nothing.
        game.mapPanX = 20f - star("CENTAURI").x;
        float panelLeft = (game.winWidth - GalaxyMap.panelWidth(game.winWidth)) * 0.5f;
        assertTrue(star("CENTAURI").x < panelLeft);

        clickStar("CENTAURI", 0f, 0f);

        assertEquals("SOL", game.currentSystemId);
        assertTrue(game.ship.tanks.isFull(ShipTanks.Tank.XENON));
    }
}
