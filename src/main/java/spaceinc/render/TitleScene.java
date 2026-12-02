package spaceinc.render;

import spaceinc.config.YamlSection;
import spaceinc.world.StarSystem;
import spaceinc.world.StarSystemConfig;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The picture behind the main menu: a composed display of the game's stars and planets,
 * laid out by config/title_screen.yaml, seen by a slowly drifting camera.
 */
final class TitleScene {
    private static final String CONFIG = "/config/title_screen.yaml";

    /** How the camera sees the display. Angles are in radians. */
    private record Lens(float fieldOfView, float distance, float pitch, float sway, float swaySeconds) {
        /** Half the height of the view at this distance from the camera. */
        float halfHeight(float away) {
            return away * (float) Math.tan(fieldOfView * 0.5f);
        }
    }

    /**
     * Where a body appears.
     *
     * @param across from the middle of the screen, -1 and 1 being its edges
     * @param up     likewise
     * @param away   distance from the camera
     */
    private record Spot(float across, float up, float away) {}

    private record Star(StarSystem.StarBody body, Spot spot) {}

    /** @param moonOffsets where each moon sits from its planet, in the planet's radii */
    private record World(StarSystem.Planet planet, Spot spot, List<Vector3f> moonOffsets) {}

    private final Lens lens;
    /** The stars in the picture and the unseen ones that light it. */
    private final List<Star> placedStars = new ArrayList<>();
    private final List<World> worlds = new ArrayList<>();
    private final List<StarSystem.StarBody> shownStars = new ArrayList<>();
    /** The planets as the renderer takes them, with the lights as its stars. */
    private final StarSystem system = new StarSystem();

    TitleScene() {
        YamlSection config = YamlSection.fromResource(CONFIG);
        lens = readLens(config.block("camera"));
        system.stars.clear();
        system.planets.clear();
        config.blocks("lights").forEach(this::addLight);
        config.blocks("stars").forEach(this::addStar);
        config.blocks("planets").forEach(this::addWorld);
        if (system.stars.isEmpty()) throw config.error("lights", "must list at least one light for the planets");
        system.starType = system.stars.get(0).starType;
    }

    private static Lens readLens(YamlSection camera) {
        return new Lens(
            (float) Math.toRadians(camera.positiveNumber("fieldOfView")),
            (float) camera.positiveNumber("distance"),
            (float) Math.toRadians(camera.optionalNumber("pitch", 0)),
            (float) camera.optionalNumber("sway", 0),
            (float) camera.positiveNumber("swaySeconds"));
    }

    /** A star that lights the planets from a chosen place, normally outside the picture. */
    private void addLight(YamlSection entry) {
        StarSystem.StarType type = StarSystem.StarType.valueOf(entry.text("type"));
        system.stars.add(placeStar(entry, type, (float) entry.positiveNumber("distance")));
    }

    /** A star keeps its own radius, so how large it should look decides how far away it is. */
    private void addStar(YamlSection entry) {
        StarSystem.StarType type = StarSystem.StarType.valueOf(entry.text("type"));
        float away = type.radius / lens.halfHeight(1f) / (float) entry.positiveNumber("size");
        shownStars.add(placeStar(entry, type, away));
    }

    private StarSystem.StarBody placeStar(YamlSection entry, StarSystem.StarType type, float away) {
        float[] at = entry.numbers("at", 2);
        StarSystem.StarBody body = new StarSystem.StarBody("TITLE_" + placedStars.size(), type.displayName, type,
            new StarSystem.OrbitSpec(0f, 0f, 0f, 0f));
        placedStars.add(new Star(body, new Spot(at[0], at[1], away)));
        return body;
    }

    /** A planet is placed at a chosen distance and built as large as it should look there. */
    private void addWorld(YamlSection entry) {
        float away = (float) entry.positiveNumber("distance");
        float radius = (float) entry.positiveNumber("size") * lens.halfHeight(away);
        float[] at = entry.numbers("at", 2);
        StarSystem.Planet planet = StarSystemConfig.loadPlanetSized(entry.text("system"), entry.text("name"), radius);
        List<Vector3f> offsets = keepListedMoons(planet, entry);
        worlds.add(new World(planet, new Spot(at[0], at[1], away), offsets));
        system.planets.add(planet);
    }

    /** Leaves the planet only the moons the layout lists, and returns where each goes. */
    private static List<Vector3f> keepListedMoons(StarSystem.Planet planet, YamlSection entry) {
        List<StarSystem.Moon> all = List.copyOf(planet.moons);
        planet.moons.clear();
        List<Vector3f> offsets = new ArrayList<>();
        if (!entry.has("moons")) return offsets;
        for (YamlSection listed : entry.blocks("moons")) {
            String name = listed.text("name");
            planet.moons.add(all.stream().filter(m -> m.name.equals(name)).findFirst()
                .orElseThrow(() -> listed.error("name", "is not a moon of " + planet.name)));
            float[] offset = listed.numbers("offset", 3);
            offsets.add(new Vector3f(offset[0], offset[1], offset[2]));
        }
        return offsets;
    }

    /** The planets to draw, lit by the system's stars. */
    StarSystem system() {
        return system;
    }

    /** The stars to be seen. */
    List<StarSystem.StarBody> stars() {
        return shownStars;
    }

    /** Lays the bodies out for a screen of this shape and returns the camera at this time. */
    Viewpoint viewpoint(float aspect, float time) {
        place(aspect);
        float turn = time * (float) (2.0 * Math.PI) / lens.swaySeconds();
        Vector3f eye = restingEye().add(
            (float) Math.sin(turn) * lens.sway(), (float) Math.sin(turn * 0.7f) * lens.sway() * 0.4f, 0f);
        Matrix4f projection = new Matrix4f().perspective(lens.fieldOfView(), aspect, 1f, 40_000f);
        return new Viewpoint(lookingAtMiddle(eye), projection, eye);
    }

    private Vector3f restingEye() {
        return new Vector3f(0f, (float) Math.sin(lens.pitch()), (float) Math.cos(lens.pitch())).mul(lens.distance());
    }

    private static Matrix4f lookingAtMiddle(Vector3f eye) {
        return new Matrix4f().lookAt(eye, new Vector3f(), new Vector3f(0f, 1f, 0f));
    }

    /** Bodies stay put as the camera drifts, so nearer ones seem to move against farther ones. */
    private void place(float aspect) {
        Matrix4f toWorld = lookingAtMiddle(restingEye()).invert();
        for (Star star : placedStars) {
            toWorld.transformPosition(inView(star.spot(), aspect), star.body().position);
        }
        for (World world : worlds) {
            StarSystem.Planet planet = world.planet();
            toWorld.transformPosition(inView(world.spot(), aspect), planet.position);
            for (int i = 0; i < planet.moons.size(); i++) {
                Vector3f offset = toWorld.transformDirection(new Vector3f(world.moonOffsets().get(i)));
                planet.moons.get(i).position.set(offset).mul(planet.radius).add(planet.position);
            }
        }
        system.starPos.set(system.stars.get(0).position);
    }

    private Vector3f inView(Spot spot, float aspect) {
        float halfHeight = lens.halfHeight(spot.away());
        return new Vector3f(spot.across() * halfHeight * aspect, spot.up() * halfHeight, -spot.away());
    }

    void dispose() {
        system.dispose();
    }
}
