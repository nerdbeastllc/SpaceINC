package spaceinc.render;

import spaceinc.world.GalaxyMap;
import spaceinc.world.StarSystem;
import spaceinc.world.StarSystemConfig;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.opengl.GL11.*;

/**
 * Paints the picture seen in the middle of a jump gate: the destination's own stars
 * and planets, with distances squeezed together and planets enlarged so that the
 * whole system fits in view.
 */
final class GatePreviewRenderer {
    /** Draws a star with its corona; supplied by the scene renderer. */
    @FunctionalInterface
    interface StarPainter {
        void paint(StarSystem.StarType type, Vector3f position, float radius, Viewpoint from, float time);
    }

    private static final int SIZE = 512;
    private static final float CAMERA_DISTANCE = 245f;
    private static final float CAMERA_PITCH = 0.72f;
    private static final float OUTER_ORBIT = 80f;
    /** Angle between neighbouring planets, which spreads them around the star. */
    private static final float PLANET_SPACING = 2.39996f;

    private record Destination(List<StarSystem.StarBody> stars, List<StarSystem.Planet> planets, RenderTarget image) {}

    private record Placed(Vector3f position, float radius, StarSystem.StarBody star) {}

    private final Map<String, Destination> destinations = new HashMap<>();
    private final Shader skyShader = new Shader("shaders/skybox.vert", "shaders/skybox.frag");
    private final Shader planetShader = new Shader("shaders/planet.vert", "shaders/planet.frag");
    private final Shader lineShader = new Shader("shaders/line.vert", "shaders/line.frag");
    private final Mesh sphere = Mesh.createSphere(32, 56);
    private final Mesh orbit = Mesh.createOrbitCircle(96, 1f);
    private final Mesh quad;
    private final StarPainter starPainter;

    GatePreviewRenderer(Mesh quad, StarPainter starPainter) {
        this.quad = quad;
        this.starPainter = starPainter;
    }

    /** Draws the system as it looks now and returns the texture holding the picture. */
    int render(GalaxyMap.SystemNode node, float time) {
        Destination destination = destinations.computeIfAbsent(node.id, id -> load(node));
        destination.image().bind(SIZE, SIZE);
        glEnable(GL_DEPTH_TEST);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

        Viewpoint camera = cameraFor(node);
        List<Placed> stars = placeStars(destination.stars(), time);
        drawSky(camera);
        drawPlanets(destination.planets(), stars, camera, time);
        // Stars go last so that their coronas blend over what is behind them.
        for (Placed p : stars) starPainter.paint(p.star().starType, p.position(), p.radius(), camera, time);
        return destination.image().texture();
    }

    private static Destination load(GalaxyMap.SystemNode node) {
        List<StarSystem.Planet> planets = new ArrayList<>(StarSystemConfig.loadSystemPlanets(node.id));
        planets.sort(Comparator.comparingDouble(p -> p.orbitRadius));
        return new Destination(StarSystemConfig.loadSystemStars(node.id, node.name, node.starType),
            planets, new RenderTarget(true));
    }

    /** Each system is seen from its own side, so each has its own patch of sky behind it. */
    private static Viewpoint cameraFor(GalaxyMap.SystemNode node) {
        float yaw = Math.floorMod(node.id.hashCode(), 628) / 100f;
        float level = (float) Math.cos(CAMERA_PITCH) * CAMERA_DISTANCE;
        Vector3f eye = new Vector3f((float) Math.cos(yaw) * level,
            (float) Math.sin(CAMERA_PITCH) * CAMERA_DISTANCE, (float) Math.sin(yaw) * level);
        return new Viewpoint(
            new Matrix4f().lookAt(eye, new Vector3f(), new Vector3f(0f, 1f, 0f)),
            new Matrix4f().perspective((float) Math.toRadians(40.0), 1f, 1f, 2000f),
            eye);
    }

    /** The first star sits in the middle and any companions circle close around it. */
    private static List<Placed> placeStars(List<StarSystem.StarBody> stars, float time) {
        List<Placed> placed = new ArrayList<>();
        for (int i = 0; i < stars.size(); i++) {
            StarSystem.StarBody star = stars.get(i);
            float radius = 4f + star.starType.radius / StarSystemConfig.bodyScale() * 0.9f;
            Vector3f position = new Vector3f();
            if (i > 0) {
                radius *= 0.5f;
                float angle = i * 2.6f + time * 0.07f;
                float distance = placed.get(0).radius() + radius + 3f * i;
                position.set((float) Math.cos(angle) * distance, 0f, (float) Math.sin(angle) * distance);
            }
            placed.add(new Placed(position, radius, star));
        }
        return placed;
    }

    private void drawSky(Viewpoint camera) {
        glDepthMask(false);
        skyShader.use();
        skyShader.setMat4("uInvVP", new Matrix4f(camera.projection()).mul(camera.view()).invert());
        skyShader.setVec3("uCameraPos", camera.eye());
        quad.draw();
        glDepthMask(true);
    }

    private void drawPlanets(List<StarSystem.Planet> planets, List<Placed> stars, Viewpoint camera, float time) {
        float starEdge = 0f;
        for (Placed p : stars) starEdge = Math.max(starEdge, p.position().length() + p.radius());
        float inner = starEdge + 5f;

        for (int i = 0; i < planets.size(); i++) {
            float distance = inner + (OUTER_ORBIT - inner) * (i + 0.5f) / planets.size();
            drawOrbit(distance, stars.get(0).star().starType.lightColor, camera);

            float angle = i * PLANET_SPACING + time * 0.12f / (1f + i * 0.4f);
            Vector3f position = new Vector3f(
                (float) Math.cos(angle) * distance, 0f, (float) Math.sin(angle) * distance);
            drawPlanet(planets.get(i), position, stars, camera, time);
        }
    }

    private void drawOrbit(float radius, Vector3f color, Viewpoint camera) {
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        lineShader.use();
        lineShader.setMat4("uView", new Matrix4f(camera.view()).scale(radius));
        lineShader.setMat4("uProjection", camera.projection());
        lineShader.setInt("uUseAlphaAttr", 0);
        lineShader.setVec3("uColor", color);
        lineShader.setFloat("uOpacity", 0.10f);
        orbit.draw();
        glDisable(GL_BLEND);
    }

    private void drawPlanet(StarSystem.Planet planet, Vector3f position, List<Placed> stars,
                            Viewpoint camera, float time) {
        float baseRadius = planet.radius / StarSystemConfig.bodyScale();
        float radius = Math.max(2.8f, Math.min(9f, 2f + baseRadius));
        planetShader.use();
        planetShader.setMat4("uView", camera.view());
        planetShader.setMat4("uProjection", camera.projection());
        planetShader.setVec3("uCameraPos", camera.eye());
        planetShader.setFloat("uTime", time);
        lightFrom(stars);
        planetShader.setInt("uPlanetType", planet.planetType);
        planetShader.setVec3("uColorA", planet.colorA);
        planetShader.setVec3("uColorB", planet.colorB);
        planetShader.setVec3("uColorC", planet.colorC);
        planetShader.setMat4("uModel", new Matrix4f().translate(position)
            .rotateZ(planet.axialTilt).rotateY(time * planet.spinSpeed).scale(radius));
        sphere.draw();
    }

    private void lightFrom(List<Placed> stars) {
        int count = Math.min(3, stars.size());
        planetShader.setVec3("uStarPos", stars.get(0).position());
        planetShader.setVec3("uStarLightColor", stars.get(0).star().starType.lightColor);
        planetShader.setInt("uStarCount", count);
        planetShader.setFloat("uDistanceScale", 1f);
        for (int i = 0; i < count; i++) {
            planetShader.setVec3("uStarPositions[" + i + "]", stars.get(i).position());
            planetShader.setVec3("uStarColors[" + i + "]", stars.get(i).star().starType.lightColor);
        }
    }

    void dispose() {
        destinations.values().forEach(d -> d.image().dispose());
        destinations.clear();
        skyShader.dispose();
        planetShader.dispose();
        lineShader.dispose();
        sphere.dispose();
        orbit.dispose();
    }
}
