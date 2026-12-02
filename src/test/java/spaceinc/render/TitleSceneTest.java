package spaceinc.render;

import spaceinc.config.YamlSection;
import spaceinc.world.StarSystem;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The display behind the main menu follows its layout file. Needs no window. */
class TitleSceneTest {
    private final TitleScene scene = new TitleScene();
    private final YamlSection layout = YamlSection.fromResource("/config/title_screen.yaml");

    /** Where a point is in a view: across, up (both -1 to 1 on screen) and distance away. */
    private static Vector3f seen(Viewpoint from, Vector3f point) {
        Vector4f clip = new Vector4f(point, 1f).mul(new Matrix4f(from.projection()).mul(from.view()));
        return new Vector3f(clip.x / clip.w, clip.y / clip.w, clip.w);
    }

    @ParameterizedTest
    @ValueSource(floats = { 1.0f, 1.6f, 2.4f })
    void everyStarAppearsWhereAndAsLargeAsTheLayoutSays(float aspect) {
        Viewpoint from = scene.viewpoint(aspect, 0f);
        List<YamlSection> stars = layout.blocks("stars");

        assertEquals(stars.size(), scene.stars().size());
        for (int i = 0; i < stars.size(); i++) {
            StarSystem.StarBody body = scene.stars().get(i);
            float[] at = stars.get(i).numbers("at", 2);
            Vector3f where = seen(from, body.position);
            assertEquals(at[0], where.x, 1e-3f, body.name);
            assertEquals(at[1], where.y, 1e-3f, body.name);
            float size = body.starType.radius * from.projection().m11() / where.z;
            assertEquals(stars.get(i).positiveNumber("size"), size, 1e-3, body.name);
        }
    }

    @Test
    void everyPlanetAppearsWhereAndAsLargeAsTheLayoutSays() {
        Viewpoint from = scene.viewpoint(1.6f, 0f);
        List<YamlSection> planets = layout.blocks("planets");

        assertEquals(planets.size(), scene.system().planets.size());
        for (int i = 0; i < planets.size(); i++) {
            StarSystem.Planet planet = scene.system().planets.get(i);
            float[] at = planets.get(i).numbers("at", 2);
            Vector3f where = seen(from, planet.position);
            assertEquals(planets.get(i).text("name"), planet.name);
            assertEquals(at[0], where.x, 1e-3f, planet.name);
            assertEquals(at[1], where.y, 1e-3f, planet.name);
            assertEquals(planets.get(i).positiveNumber("distance"), where.z, 0.5, planet.name);
            assertEquals(planets.get(i).positiveNumber("size"),
                planet.radius * from.projection().m11() / where.z, 1e-3, planet.name);
        }
    }

    private StarSystem.Planet planet(String name) {
        return scene.system().planets.stream().filter(p -> p.name.equals(name)).findFirst().orElseThrow();
    }

    @Test
    void planetsKeepOnlyTheListedMoonsAtTheirOffsets() {
        Viewpoint from = scene.viewpoint(1.6f, 0f);
        StarSystem.Planet saturn = planet("SATURN");

        assertEquals(List.of("TITAN"), saturn.moons.stream().map(m -> m.name).toList());
        assertEquals(List.of("IO", "EUROPA"), planet("JUPITER").moons.stream().map(m -> m.name).toList());
        assertTrue(planet("MARS").moons.isEmpty());
        // Offsets are across, up and towards the viewer, in the planet's radii.
        Vector3f offset = new Vector3f(saturn.moons.get(0).position).sub(saturn.position).div(saturn.radius);
        Vector3f inView = from.view().transformDirection(offset);
        assertTrue(inView.distance(2.05f, 1.30f, 0.6f) < 1e-3f, inView.toString());
    }

    @Test
    void theUnseenLightsLightThePlanets() {
        scene.viewpoint(1.6f, 0f);
        StarSystem system = scene.system();

        assertEquals(layout.blocks("lights").size(), system.stars.size());
        assertEquals(StarSystem.StarType.G_SOL_YELLOW, system.starType);
        assertEquals(system.stars.get(0).position, system.starPos);
        assertTrue(system.stars.stream().noneMatch(scene.stars()::contains));
    }

    @Test
    void theCameraDriftsAcrossAndBackWhileBodiesStayPut() {
        Vector3f resting = new Vector3f(scene.viewpoint(1.6f, 0f).eye());
        Vector3f star = new Vector3f(scene.stars().get(0).position);

        // A quarter of one drift there and back.
        Viewpoint drifted = scene.viewpoint(1.6f, 22.5f);
        Vector3f aside = new Vector3f(drifted.eye());

        assertEquals(1500f, resting.length(), 0.01f);
        assertEquals(45f, aside.x - resting.x, 0.01f);
        assertEquals(star, scene.stars().get(0).position);
        assertTrue(scene.viewpoint(1.6f, 90f).eye().distance(resting) < 40f);
        assertEquals(0f, seen(drifted, new Vector3f()).x, 1e-4f);
    }

    @Test
    void disposingBeforeAnythingWasDrawnIsHarmless() {
        scene.dispose();

        assertTrue(scene.system().planets.stream().allMatch(p -> p.orbitMesh == null));
    }
}
