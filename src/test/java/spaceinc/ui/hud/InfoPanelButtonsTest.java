package spaceinc.ui.hud;

import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestUi;
import spaceinc.testsupport.WorldTestSupport;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Clicks on the info panel's navigation buttons. */
class InfoPanelButtonsTest {
    /** The middle of each button, measured from the window's right edge. */
    private static final float WIDE = 32f + 55f;
    private static final float NARROW = 32f + 110f + 6f + 32f;
    private static final float FIRST_ROW = 40f;
    private static final float SECOND_ROW = 72f;

    private GameState game;
    private TargetInfo jupiter;

    @BeforeEach
    void sol() {
        game = TestGames.sol();
        jupiter = game.starSystem.describe(TestGames.planet(game, "JUPITER"));
    }

    private boolean click(float fromRight, float y) {
        return InfoPanelButtons.click(game, game.winWidth - fromRight, y);
    }

    private TargetInfo saturn() {
        return game.starSystem.describe(TestGames.planet(game, "SATURN"));
    }

    @ParameterizedTest
    @CsvSource({"87, 40", "87, 72", "180, 72"})
    void thereAreNoButtonsWithNothingSelectedAndTheCameraOnTheShip(float fromRight, float y) {
        assertFalse(click(fromRight, y));
        assertEquals("", game.statusMsg);
    }

    @Test
    void goToSendsTheAutopilotToTheTarget() {
        game.selectedTarget = jupiter;

        assertTrue(click(WIDE, FIRST_ROW));

        assertTrue(game.ship.autopilot.isActive());
        assertEquals("AUTOPILOT: HEADING TO JUPITER", game.statusMsg);
        assertTrue(game.cameraFocus.isOnShip());
    }

    @Test
    void lookAtTurnsTheCameraToTheTarget() {
        game.selectedTarget = jupiter;

        assertTrue(click(WIDE, SECOND_ROW));

        assertTrue(game.cameraFocus.isViewing(jupiter.getPosition()));
        assertEquals("CAMERA FOCUS: JUPITER", game.statusMsg);
        assertFalse(game.ship.autopilot.isActive());
    }

    @Test
    void theTargetInViewOffersNoLookAtButOffersTheWayBack() {
        game.selectedTarget = jupiter;
        game.cameraFocus.lookAt(jupiter);

        assertFalse(click(NARROW, SECOND_ROW));
        assertTrue(click(WIDE, SECOND_ROW));

        assertTrue(game.cameraFocus.isOnShip());
        assertEquals("CAMERA FOCUS: PLAYER CORVETTE", game.statusMsg);
    }

    @Test
    void anotherTargetSharesTheRowWithTheWayBack() {
        game.cameraFocus.lookAt(jupiter);
        game.selectedTarget = saturn();

        assertTrue(click(NARROW, SECOND_ROW));

        assertEquals("SATURN", game.cameraFocus.name());
    }

    @Test
    void theWayBackIsOfferedWithNothingSelected() {
        game.cameraFocus.lookAt(jupiter);

        assertFalse(click(WIDE, FIRST_ROW));
        assertTrue(click(WIDE, SECOND_ROW));

        assertTrue(game.cameraFocus.isOnShip());
    }

    @Test
    void theShipItselfCannotBeFlownToOrLookedAt() {
        game.selectedTarget = TargetInfo.forPlayerShip(game.ship);

        assertFalse(click(WIDE, FIRST_ROW));
        assertFalse(click(WIDE, SECOND_ROW));
    }

    @Test
    void cargoCannotBeFlownTo() {
        game.selectedTarget = null;
        game.inventoryOpen = true;
        game.itemCard = TargetInfo.forCargoItem(
            WorldTestSupport.stack(game.ship.inventory, "EL_O"), game.ship);

        assertFalse(click(WIDE, FIRST_ROW));
    }

    @Test
    void aClickThroughTheInterfaceReachesTheButtons() {
        game.selectedTarget = jupiter;

        new TestUi(game).click(game.winWidth - WIDE, FIRST_ROW);

        assertTrue(game.ship.autopilot.isActive());
    }
}
