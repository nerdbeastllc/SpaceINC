package spaceinc.ui;

import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.game.TargetInfo;
import spaceinc.save.SaveManager;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.fleet.FleetState;
import spaceinc.ui.menu.LegalState;
import spaceinc.ui.menu.SaveMenu;
import spaceinc.ui.menu.SettingsMenu;
import spaceinc.ui.menu.TitleMenu;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;

/** The keyboard: shortcuts, escape, and what the menus and full screens let through. */
class UiControllerTest {
    private GameState game;
    private TestUi ui;

    @BeforeEach
    void newGame() {
        TestSandbox.empty();
        game = TestGames.sol();
        ui = new TestUi(game);
    }

    private static Predicate<GameState> panel(String name) {
        return switch (name) {
            case "fleet" -> s -> s.fleet.open;
            case "cargo" -> s -> s.inventoryOpen;
            case "fitting" -> s -> s.fittingOpen;
            case "build" -> s -> s.buildMenuOpen;
            default -> s -> s.galaxyMapOpen;
        };
    }

    @ParameterizedTest
    @CsvSource({
        GLFW_KEY_C + ", fleet, FLEET COMMAND",
        GLFW_KEY_I + ", cargo, CORVETTE CARGO HOLD",
        GLFW_KEY_F + ", fitting, CORVETTE SHIP FITTING",
        GLFW_KEY_B + ", build, ORBITAL BUILD MENU",
        GLFW_KEY_M + ", map, GALAXY MAP"
    })
    void shortcutKeyOpensItsPanelAndClosesItAgain(int key, String name, String title) {
        ui.key(key);

        assertTrue(panel(name).test(game));
        assertEquals("OPENED " + title, game.statusMsg);

        ui.key(key);

        assertFalse(panel(name).test(game));
        assertEquals("CLOSED " + title, game.statusMsg);
    }

    @Test
    void theCargoKeyAlsoClosesTheShipMenu() {
        game.shipMenuOpen = true;

        ui.key(GLFW_KEY_I);

        assertFalse(game.shipMenuOpen);
    }

    @Test
    void theBuildKeyDropsAStructureBeingPlaced() {
        game.placingStructureType = StructureType.STORAGE_DEPOT;

        ui.key(GLFW_KEY_B);

        assertNull(game.placingStructureType);
    }

    @Test
    void theMapKeyForgetsAnUnconfirmedJump() {
        game.unconfirmedJumpId = "VEGA";

        ui.key(GLFW_KEY_M);

        assertNull(game.unconfirmedJumpId);
    }

    private TargetInfo selectGate() {
        StarSystem.JumpGate gate = game.starSystem.jumpGates.get(0);
        game.selectedTarget = new TargetInfo("GATE", "GATE", java.util.List.of(), "FEDERATION", gate.radius,
            gate.targetSystemId, () -> gate.position);
        return game.selectedTarget;
    }

    @Test
    void jJumpsThroughTheSelectedGateWhenTheShipIsAtIt() {
        TargetInfo gate = selectGate();
        game.ship.position.set(gate.getPosition());

        ui.key(GLFW_KEY_J);

        assertEquals(gate.jumpTargetSystemId, game.currentSystemId);
    }

    @Test
    void jFarFromTheGateSaysSoAndStaysPut() {
        selectGate();

        ui.key(GLFW_KEY_J);

        assertEquals("SOL", game.currentSystemId);
        assertTrue(game.statusMsg.startsWith("TOO FAR FROM THE GATE"), game.statusMsg);
    }

    @Test
    void jDoesNothingWithoutAGateSelected() {
        ui.key(GLFW_KEY_J);
        game.selectedTarget = TargetInfo.forPlayerShip(game.ship);
        ui.key(GLFW_KEY_J);

        assertEquals("SOL", game.currentSystemId);
        assertEquals("", game.statusMsg);
    }

    @Test
    void numberKeyOnTheMapJumpsToThatSystem() {
        ui.key(GLFW_KEY_M);

        ui.key(GLFW_KEY_2);

        assertEquals(game.galaxyMap.systems.get(1).id, game.currentSystemId);
        assertFalse(game.galaxyMapOpen);
    }

    @ParameterizedTest
    @ValueSource(ints = { GLFW_KEY_2, GLFW_KEY_0, GLFW_KEY_MINUS, GLFW_KEY_LEFT_BRACKET })
    void numberAndBracketKeysDoNothingInFlight(int key) {
        StarSystem.StarType star = game.starSystem.starType;

        ui.key(key);

        assertEquals("SOL", game.currentSystemId);
        assertEquals(star, game.starSystem.starType);
        assertEquals("", game.statusMsg);
    }

    @Test
    void tabMovesTheCameraOnAndShiftTabMovesItBack() {
        ui.key(GLFW_KEY_TAB);
        String first = game.cameraFocus.name();
        assertNotEquals("PLAYER CORVETTE", first);
        assertEquals("CAMERA FOCUS: " + first, game.statusMsg);

        ui.key(GLFW_KEY_TAB);
        assertNotEquals(first, game.cameraFocus.name());
        ui.ui.handleKeyPress(GLFW_KEY_TAB, GLFW_MOD_SHIFT);

        assertEquals(first, game.cameraFocus.name());
    }

    @Test
    void theTildeKeyOpensTheConsoleWhichTakesTheKeysUntilEscapeClosesIt() {
        ui.key(GLFW_KEY_GRAVE_ACCENT);
        assertTrue(game.console.isOpen());
        ui.ui.handleCharInput('h');
        ui.key(GLFW_KEY_TAB);
        assertEquals("h", game.console.input());

        ui.key(GLFW_KEY_ESCAPE);
        assertFalse(game.console.isOpen());
        assertFalse(game.pauseMenuOpen);
    }

    @Test
    void escapeOpensAndClosesThePauseMenu() {
        ui.key(GLFW_KEY_ESCAPE);
        assertTrue(game.pauseMenuOpen);

        ui.key(GLFW_KEY_ESCAPE);

        assertFalse(game.pauseMenuOpen);
    }

    @Test
    void escapeClosesOneThingAtATime() {
        game.fleet.open = true;
        game.fleet.show(FleetState.Page.TARGETS);
        game.refineryOpen = true;
        game.wiringFromNodeId = 2;
        game.galaxyMapOpen = true;

        ui.key(GLFW_KEY_ESCAPE);
        assertAll(() -> assertEquals(FleetState.Page.ROSTER, game.fleet.page), () -> assertTrue(game.refineryOpen));
        ui.key(GLFW_KEY_ESCAPE);
        assertAll(() -> assertFalse(game.refineryOpen), () -> assertEquals(0, game.wiringFromNodeId),
            () -> assertTrue(game.galaxyMapOpen));
        ui.key(GLFW_KEY_ESCAPE);
        assertAll(() -> assertFalse(game.galaxyMapOpen), () -> assertFalse(game.pauseMenuOpen));
        ui.key(GLFW_KEY_ESCAPE);
        assertAll(() -> assertFalse(game.fleet.open), () -> assertFalse(game.pauseMenuOpen));
        ui.key(GLFW_KEY_ESCAPE);

        assertTrue(game.pauseMenuOpen);
    }

    @Test
    void escapeFromThePauseMenuLeavesAHalfGivenFleetOrderAlone() {
        game.fleet.open = true;
        game.fleet.show(FleetState.Page.TARGETS);
        game.pauseMenuOpen = true;

        ui.key(GLFW_KEY_ESCAPE);

        assertFalse(game.pauseMenuOpen);
        assertEquals(FleetState.Page.TARGETS, game.fleet.page);
    }

    @Test
    void escapeOnAMenuScreenGoesBackToThePauseMenu() {
        game.pauseMenuOpen = true;
        game.menuSubMode = SettingsMenu.MODE;

        ui.key(GLFW_KEY_ESCAPE);

        assertNull(game.menuSubMode);
        assertTrue(game.pauseMenuOpen);
    }

    @ParameterizedTest
    @ValueSource(ints = { GLFW_KEY_I, GLFW_KEY_M, GLFW_KEY_B, GLFW_KEY_C, GLFW_KEY_F, GLFW_KEY_TAB })
    void shortcutsAreIgnoredWhilePaused(int key) {
        game.pauseMenuOpen = true;

        ui.key(key);

        assertFalse(game.inventoryOpen || game.galaxyMapOpen || game.buildMenuOpen || game.fleet.open
            || game.fittingOpen);
        assertTrue(game.cameraFocus.isOnShip());
    }

    @Test
    void typedLettersNameTheSaveAndEnterWritesIt() {
        game.pauseMenuOpen = true;
        SaveMenu.open(game);
        game.saveNameInput = "";

        ui.type("alpha");
        ui.key(GLFW_KEY_BACKSPACE);
        ui.key(GLFW_KEY_ENTER);

        assertTrue(SaveManager.exists("ALPH"));
        assertFalse(game.pauseMenuOpen);
    }

    @ParameterizedTest
    @ValueSource(ints = { GLFW_KEY_ESCAPE, GLFW_KEY_I, GLFW_KEY_M })
    void keysAreIgnoredOnTheRescueAndGameOverScreens(int key) {
        for (Peril peril : new Peril[] { Peril.STRANDED, Peril.DEAD }) {
            game.peril = peril;

            ui.key(key);

            assertFalse(game.pauseMenuOpen || game.inventoryOpen || game.galaxyMapOpen);
        }
    }

    @Test
    void onTheMainMenuOnlyEscapeDoesAnything() {
        TitleMenu.open(game);
        game.menuSubMode = SettingsMenu.MODE;

        ui.key(GLFW_KEY_I);
        assertFalse(game.inventoryOpen);
        assertEquals(SettingsMenu.MODE, game.menuSubMode);
        ui.key(GLFW_KEY_ESCAPE);

        assertNull(game.menuSubMode);
        assertFalse(game.pauseMenuOpen);
    }

    @Test
    void theLicenseScreenTakesTheKeys() {
        game.legal.open(LegalState.Mode.ABOUT);

        ui.key(GLFW_KEY_DOWN);
        assertEquals(1, game.legal.scroll);
        ui.key(GLFW_KEY_I);
        assertFalse(game.inventoryOpen);
        ui.key(GLFW_KEY_ESCAPE);

        assertFalse(game.legal.isOpen());
        assertFalse(game.pauseMenuOpen);
    }
}
