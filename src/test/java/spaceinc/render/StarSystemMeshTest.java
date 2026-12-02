package spaceinc.render;

import spaceinc.game.GameState;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.WorldGlSupport;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.opengl.GL30.glIsVertexArray;

/** The orbit and ring shapes a star system keeps on the graphics card. */
@GraphicsTest
class StarSystemMeshTest {
    private GameState game;
    private StarSystem system;

    @BeforeEach
    void sol() {
        game = TestGames.sol();
        system = game.starSystem;
        system.ensureMeshes();
    }

    @AfterEach
    void dispose() {
        system.dispose();
    }

    private List<Mesh> meshes() {
        List<Mesh> all = new ArrayList<>();
        for (StarSystem.Planet p : system.planets) {
            all.add(p.orbitMesh);
            if (p.ringMesh != null) all.add(p.ringMesh);
            p.moons.forEach(m -> all.add(m.orbitMesh));
        }
        return all;
    }

    private static boolean isOnCard(Mesh mesh) {
        return glIsVertexArray(WorldGlSupport.handle(mesh, "vao"));
    }

    @Test
    void everyOrbitGetsAShape() {
        assertAll(meshes().stream().map(mesh -> () -> {
            assertNotNull(mesh);
            assertTrue(isOnCard(mesh));
        }));
    }

    @Test
    void onlyRingedPlanetsGetRings() {
        for (StarSystem.Planet p : system.planets) {
            assertEquals(p.hasRings, p.ringMesh != null, p.name);
        }
        assertNotNull(TestGames.planet(game, "URANUS").ringMesh);
        assertNull(TestGames.planet(game, "EARTH").ringMesh);
    }

    @Test
    void shapesAreBuiltOnce() {
        List<Mesh> first = meshes();

        system.ensureMeshes();

        List<Mesh> second = meshes();
        for (int i = 0; i < first.size(); i++) assertSame(first.get(i), second.get(i));
    }

    @Test
    void disposingFreesTheShapes() {
        List<Mesh> built = meshes();

        system.dispose();

        built.forEach(mesh -> assertFalse(isOnCard(mesh)));
    }

    @Test
    void loadingAnotherSystemFreesTheOldShapes() {
        List<Mesh> built = meshes();

        game.jumpToSystem(game.galaxyMap.findById("CENTAURI"));

        built.forEach(mesh -> assertFalse(isOnCard(mesh)));
        assertTrue(system.planets.stream().allMatch(p -> p.orbitMesh == null));
    }
}
