package spaceinc.world;

import spaceinc.game.GameState;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.hud.HudOverlay;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_1;

/** The galaxy map as drawn, and that its labels are where the stars can be chosen. */
@GraphicsTest
class GalaxyMapTest {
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
    void openMap() {
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        ui = new TestUi(game);
        game.galaxyMapOpen = true;
    }

    private static boolean isSystemName(String text) {
        return text.matches("\\[\\d+] .+");
    }

    private long systemsShown() {
        return hud.show(game).texts().stream().filter(GalaxyMapTest::isSystemName).count();
    }

    @Test
    void everySystemIsLabelledWithItsKind() {
        assertEquals(game.galaxyMap.systems.size(), systemsShown());
        assertTrue(hud.says("[1] SOL SYSTEM"));
        assertEquals(4, hud.texts().stream().filter(t -> t.equals("CORE (LOW PURITY)")).count());
        assertEquals(12, hud.texts().stream().filter(t -> t.equals("FRONTIER (HIGH PURITY)")).count());
    }

    @Test
    void everySystemIsLabelledWithItsThreatTier() {
        hud.show(game);
        assertEquals(4, hud.texts().stream().filter(t -> t.equals("TIER 1 SECURE")).count());
        assertEquals(3, hud.texts().stream().filter(t -> t.equals("TIER 5 LAWLESS")).count());
    }

    @Test
    void theHeadingCountsTheSystemsAndStarClasses() {
        Matcher heading = Pattern.compile("(\\d+) SYSTEMS \\((\\d+) STAR CLASSES\\)")
            .matcher(hud.show(game).label("MILKY WAY SECTOR MAP").text());

        assertTrue(heading.find());
        assertEquals(game.galaxyMap.systems.size(), Integer.parseInt(heading.group(1)));
        assertEquals(StarSystem.StarType.values().length, Integer.parseInt(heading.group(2)));
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, 1, 2, 3, 4, 5, 6, 7, 8 })
    void theNumberOnALabelIsTheKeyThatJumpsThere(int index) {
        GalaxyMap.SystemNode node = game.galaxyMap.systems.get(index);
        game.currentSystemId = "TAU_CETI";
        hud.show(game).label("[" + (index + 1) + "] " + node.name);

        ui.key(GLFW_KEY_1 + index);
        ui.key(GLFW_KEY_1 + index);

        assertEquals(node.id, game.currentSystemId);
    }

    @ParameterizedTest
    @ValueSource(floats = { 0.4f, 0.72f, 1.4f })
    void clickingAboveALabelChoosesThatStarAtAnyZoom(float zoom) {
        game.mapZoom = zoom;
        game.mapPanX = 25f;
        ScreenHud.Label label = hud.show(game).label("SIRIUS");
        float half = 22f * Math.max(0.75f, Math.min(1.6f, zoom));

        // A label starts below and to the left of its star.
        ui.click(label.x() + 58f, label.y() - half - 6f);

        assertEquals("SIRIUS", game.currentSystemId);
    }

    @Test
    void theCurrentSystemIsBracketed() {
        hud.show(game);

        assertEquals(2, hud.fills.stream().filter(f -> f.color() == HudOverlay.GREEN).count());
    }

    @Test
    void starsPannedOffTheMapLoseTheirLabels() {
        game.mapPanX = 5000f;

        assertEquals(0, systemsShown());
    }

    @Test
    void zoomingInLeavesOnlyTheStarsStillInside() {
        game.mapZoom = 5f;

        long shown = systemsShown();

        assertTrue(shown < game.galaxyMap.systems.size());
        assertTrue(hud.labels.stream().filter(l -> isSystemName(l.text())).allMatch(l -> l.x() > 70f));
    }

    @Test
    void theClosedMapIsNotDrawn() {
        game.galaxyMapOpen = false;

        assertFalse(hud.show(game).says("MILKY WAY"));
    }

    @Test
    void anUnknownSystemIdFallsBackToSol() {
        assertEquals("SOL", game.galaxyMap.findById("NOWHERE").id);
        assertEquals("VEGA", game.galaxyMap.findById("VEGA").id);
    }

    @Test
    void thePanelTakesFourFifthsOfTheWindow() {
        assertEquals(800f, GalaxyMap.panelWidth(1000f));
        assertEquals(560f, GalaxyMap.panelHeight(700f));
    }
}
