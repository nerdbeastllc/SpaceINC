package spaceinc.render;

import spaceinc.config.ItemCatalog;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenPixels;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.world.GalaxyMap;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.awt.image.BufferedImage;
import java.util.function.IntPredicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@GraphicsTest
class SceneRendererTest {
    /** The middle of the screen, where the camera is aimed, clear of every HUD panel. */
    private static final WindowRect MIDDLE = new WindowRect(620f, 350f, 200f, 200f);
    private static final WindowRect ALL = new WindowRect(0f, 0f, TestGames.WIDTH, TestGames.HEIGHT);

    private static SceneRenderer renderer;
    private static HudOverlay hud;

    private GameState game;

    @BeforeAll
    static void createRenderer() {
        renderer = new SceneRenderer(TestGames.WIDTH, TestGames.HEIGHT);
        hud = new HudOverlay();
    }

    @AfterAll
    static void dispose() {
        if (renderer != null) renderer.dispose();
        if (hud != null) hud.dispose();
    }

    @BeforeEach
    void newGame() {
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        // The ship is far below, so that the camera can look at empty space.
        game.ship.position.set(0f, -90_000f, 0f);
        ScreenScenes.aim(game, ScreenScenes.EMPTY_SPACE);
    }

    @AfterEach
    void disposeGame() {
        game.starSystem.dispose();
        game.asteroidField.dispose();
    }

    private BufferedImage frame() {
        renderer.renderFrame(game, hud, 60);
        return Graphics.capture(game.fbWidth, game.fbHeight);
    }

    private static int litPixels(BufferedImage picture) {
        return ScreenPixels.lit(picture, ALL);
    }

    @Test
    void drawingBuildsTheMeshesThatLoadingLeavesOut() {
        game = TestGames.sol();
        ScreenScenes.aim(game, game.ship.position);

        assertTrue(litPixels(frame()) > 1600);

        assertNotNull(TestGames.planet(game, "SATURN").ringMesh);
        assertNotNull(TestGames.planet(game, "EARTH").orbitMesh);
    }

    @Test
    void theSameMomentIsDrawnTheSameWay() {
        BufferedImage first = frame();

        assertEquals(0, ScreenPixels.changed(first, frame(), ALL));
    }

    /** How many pixels around the middle change when something is added to the scene. */
    private int changeMadeBy(Runnable adding) {
        BufferedImage before = frame();
        adding.run();
        return ScreenPixels.changed(before, frame(), MIDDLE);
    }

    private Drone droneInTheMiddle(String systemId) {
        Drone drone = new Drone(1, DroneType.find("MINING"), systemId, ScreenScenes.EMPTY_SPACE);
        game.deployedDrones.add(drone);
        return drone;
    }

    @Test
    void dronesInThisSystemAreDrawn() {
        game.camera.zoom(20f);
        ScreenScenes.aim(game, ScreenScenes.EMPTY_SPACE);

        assertTrue(changeMadeBy(() -> droneInTheMiddle("SOL")) > 200);
    }

    @Test
    void aMiningDroneDrawsItsBeamAndDebris() {
        game.camera.zoom(20f);
        ScreenScenes.aim(game, ScreenScenes.EMPTY_SPACE);
        Drone miner = droneInTheMiddle("SOL");
        Vector3f rockAt = new Vector3f(ScreenScenes.EMPTY_SPACE).add(-3f, 0f, 0f);
        miner.assignMiningTarget(new TargetInfo("ROCK", "TEST ROCK", java.util.List.of(), "UNCLAIMED", 0.6f,
            () -> rockAt));
        miner.state = Drone.State.ORBIT_MINING;
        game.currentElapsed = 2f;

        int difference = changeMadeBy(() -> {
            for (int i = 0; i < 30; i++) game.miningEffects.update(game, 1f / 60f);
        });

        assertTrue(difference > 300, "pixels " + difference);
    }

    @Test
    void dronesElsewhereAreNotDrawn() {
        assertEquals(0, changeMadeBy(() -> droneInTheMiddle("VEGA")));
    }

    private PlayerStructure structureInTheMiddle(StructureType type, boolean finished) {
        PlayerStructure ps = ScreenScenes.structure(game, type, finished);
        ps.position.set(ScreenScenes.EMPTY_SPACE);
        return ps;
    }

    @ParameterizedTest
    @EnumSource(StructureType.class)
    void finishedStructuresAndBuildingSitesLookDifferent(StructureType type) {
        PlayerStructure ps = structureInTheMiddle(type, false);

        int difference = changeMadeBy(() -> ps.proto = false);

        assertTrue(difference > 500, "pixels " + difference);
    }

    @Test
    void structuresElsewhereAreNotDrawn() {
        assertEquals(0, changeMadeBy(() -> game.playerStructures.add(new PlayerStructure("PSTRUCT_1", "VEGA",
            StructureType.SHIELD_ARRAY, ScreenScenes.EMPTY_SPACE))));
    }

    @Test
    void aShieldGeneratorRaisesABubbleWiderThanItsStructure() {
        WindowRect around = new WindowRect(320f, 150f, 800f, 600f);
        PlayerStructure ps = structureInTheMiddle(StructureType.STORAGE_DEPOT, true);
        int plain = ScreenPixels.lit(frame(), around);
        game.playerStructures.remove(ps);

        structureInTheMiddle(StructureType.SHIELD_ARRAY, true);

        assertTrue(ScreenPixels.lit(frame(), around) > plain + 2000);
    }

    private int countMiddle(BufferedImage picture, IntPredicate color) {
        return ScreenPixels.count(picture, MIDDLE, color);
    }

    private static boolean isGreen(int c) {
        return ScreenPixels.green(c) > ScreenPixels.red(c) + 60 && ScreenPixels.green(c) > ScreenPixels.blue(c);
    }

    private static boolean isRed(int c) {
        return ScreenPixels.red(c) > ScreenPixels.green(c) + 60 && ScreenPixels.red(c) > ScreenPixels.blue(c) + 60;
    }

    @Test
    void aStructureBeingPlacedIsGreenWhereItMayGoAndRedWhereItMayNot() {
        game.placingStructureType = StructureType.PLAYER_STATION;
        game.placementPos.set(ScreenScenes.EMPTY_SPACE);
        game.placementValid = true;
        BufferedImage good = frame();
        game.placementValid = false;

        BufferedImage bad = frame();

        assertTrue(countMiddle(good, SceneRendererTest::isGreen) > 300);
        assertEquals(0, countMiddle(good, SceneRendererTest::isRed));
        assertTrue(countMiddle(bad, SceneRendererTest::isRed) > 300);
        assertEquals(0, countMiddle(bad, SceneRendererTest::isGreen));
    }

    private void showShip() {
        game.ship.position.set(ScreenScenes.EMPTY_SPACE);
        game.camera.zoom(10f);
        ScreenScenes.aim(game, ScreenScenes.EMPTY_SPACE);
    }

    @Test
    void theShipIsDrawn() {
        game.camera.zoom(10f);
        ScreenScenes.aim(game, ScreenScenes.EMPTY_SPACE);

        assertTrue(changeMadeBy(() -> game.ship.position.set(ScreenScenes.EMPTY_SPACE)) > 1000);
    }

    @ParameterizedTest
    @ValueSource(strings = { "MOD_SHIELD_GEN_1", "MOD_SHIELD_GEN_2" })
    void aFittedShieldGeneratorWrapsTheShip(String modId) {
        showShip();
        ModSpec generator = ItemCatalog.get().mods.get(modId);

        int difference = changeMadeBy(() -> game.ship.fitting.fit(ModSlotType.SHIELD, 0, generator));

        assertTrue(difference > 2000, "pixels " + difference);
    }

    @Test
    void theTargetIsRingedInCyan() {
        game.ship.position.set(ScreenScenes.EMPTY_SPACE);
        // Clear of the HUD's own panels, around the ship in the middle.
        WindowRect around = new WindowRect(570f, 300f, 300f, 300f);
        IntPredicate cyan = c -> ScreenPixels.blue(c) > ScreenPixels.red(c) + 40
            && ScreenPixels.green(c) > ScreenPixels.red(c) + 30;
        int before = ScreenPixels.count(frame(), around, cyan);

        game.selectedTarget = TargetInfo.forPlayerShip(game.ship);

        assertTrue(ScreenPixels.count(frame(), around, cyan) > before + 150);
    }

    @Test
    void aRingedPlanetShowsItsRings() {
        StarSystem.Planet saturn = TestGames.planet(game, "SATURN");
        game.cameraFocus.lookAt(game.starSystem.describe(saturn));
        game.camera.zoom(-12f);
        ScreenScenes.aim(game, saturn.position);
        BufferedImage ringed = frame();

        // The renderer has built the mesh by now, and does not build it twice.
        saturn.ringMesh.dispose();
        saturn.ringMesh = null;

        int difference = ScreenPixels.changed(ringed, frame(), ALL);
        assertTrue(difference > 500, "pixels " + difference);
    }

    @Test
    void moonOrbitsAppearAroundThePlanetBeingViewed() {
        StarSystem.Planet earth = TestGames.planet(game, "EARTH");
        game.cameraFocus.lookAt(game.starSystem.describe(earth));
        game.camera.zoom(-12f);
        ScreenScenes.aim(game, earth.position);
        BufferedImage viewing = frame();

        // Without a new camera update the view stays; only the moons' orbits go.
        game.cameraFocus.returnToShip();

        assertTrue(ScreenPixels.changed(viewing, frame(), ALL) > 300);
    }

    @Test
    void aBinaryPlanetsMoonOrbitsAreDrawnAroundItsSharedCentre() {
        StarSystem.Planet pluto = game.starSystem.planets.stream().filter(p -> p.isBinaryPluto)
            .findFirst().orElseThrow();
        game.cameraFocus.lookAt(game.starSystem.describe(pluto));
        game.camera.zoom(-12f);
        ScreenScenes.aim(game, pluto.position);
        BufferedImage viewing = frame();

        game.cameraFocus.returnToShip();

        assertTrue(ScreenPixels.changed(viewing, frame(), ALL) > 100);
    }

    @Test
    void aJumpGateIsDrawnOverTheScene() {
        Vector3f gate = game.starSystem.jumpGates.get(0).position;
        ScreenScenes.aim(game, gate);

        int difference = changeMadeBy(() -> game.starSystem.jumpGates.clear());

        assertTrue(difference > 500, "pixels " + difference);
    }

    @Test
    void theMainMenuShowsTheTitleDisplayInsteadOfTheGame() {
        game.asteroidField.dispose();
        BufferedImage playing = frame();
        game.atTitle = true;

        BufferedImage title = frame();

        assertTrue(ScreenPixels.changed(playing, title, ALL) > 50_000);
        assertTrue(ScreenPixels.lit(title, new WindowRect(1100f, 0f, 340f, 250f)) > 2000, "the blue giant");
    }

    @Test
    void thePictureFillsAWindowOfAnotherSize() {
        game.atTitle = true;
        Graphics.resize(game, 1000, 700);

        BufferedImage title = frame();

        assertTrue(ScreenPixels.lit(title, new WindowRect(760f, 460f, 240f, 240f)) > 1000);
        assertTrue(ScreenPixels.lit(title, new WindowRect(0f, 460f, 240f, 240f)) > 1000);
    }

    /** Where the galaxy map shows a system's star. */
    private HudOverlay.Pos starOnMap(GalaxyMap.SystemNode node) {
        float width = GalaxyMap.panelWidth(game.winWidth), height = GalaxyMap.panelHeight(game.winHeight);
        return new HudOverlay.Pos(game.winWidth * 0.5f + game.mapPanX + node.mapX * width * 0.36f * game.mapZoom,
            (game.winHeight - height) * 0.5f + height * 0.54f + game.mapPanY
                + node.mapY * height * 0.30f * game.mapZoom);
    }

    /** The bright pixels in a box: a map star has a glowing rim around a darker middle. */
    private static int glowing(BufferedImage picture, WindowRect box) {
        return ScreenPixels.count(picture, box, c -> ScreenPixels.brightness(c) > 250);
    }

    private static WindowRect around(HudOverlay.Pos at) {
        return new WindowRect(at.x - 20f, at.y - 20f, 40f, 40f);
    }

    @Test
    void theGalaxyMapShowsAStarAtEverySystemsPlace() {
        game.galaxyMapOpen = true;

        BufferedImage map = frame();

        for (GalaxyMap.SystemNode node : game.galaxyMap.systems) {
            assertTrue(glowing(map, around(starOnMap(node))) > 40, node.name);
        }
    }

    @Test
    void mapStarsAreCutOffAtTheEdgesOfTheMap() {
        game.galaxyMapOpen = true;
        // Puts the middle of Sol's star on the left edge of the panel, 144 pixels in.
        GalaxyMap.SystemNode sol = game.galaxyMap.findById("SOL");
        game.mapPanX = 0f;
        game.mapPanX = 145f - starOnMap(sol).x;
        float y = starOnMap(sol).y;

        BufferedImage map = frame();

        assertEquals(0, glowing(map, new WindowRect(120f, y - 20f, 24f, 40f)), "outside the panel");
        assertTrue(glowing(map, new WindowRect(147f, y - 20f, 24f, 40f)) > 20, "inside it");
    }

    @Test
    void thePauseMenuHidesTheMapStars() {
        game.galaxyMapOpen = true;
        WindowRect crab = around(starOnMap(game.galaxyMap.findById("CRAB")));
        int shown = glowing(frame(), crab);
        game.pauseMenuOpen = true;

        int paused = glowing(frame(), crab);

        assertTrue(paused < shown / 3, paused + " of " + shown);
    }

    @Test
    void mapStarsDoNotShowThroughAWindowOpenedOverTheMap() {
        game.galaxyMapOpen = true;
        game.openFactoryForStation(ScreenScenes.factoryStation(game));
        // This star lies under an empty part of the factory window.
        WindowRect star = around(starOnMap(game.galaxyMap.findById("CRAB")));

        assertEquals(0, glowing(frame(), star));
    }
}
