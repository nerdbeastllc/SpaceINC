package spaceinc.world;

import spaceinc.game.PlayerSettings;
import spaceinc.game.SystemScale;

import org.joml.Vector3f;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads star types, stars, planets and moons from config/star_system.yaml,
 * applying the world scale to their sizes and distances.
 */
public final class StarSystemConfig {
    private static final Map<String, Object> ROOT = loadRoot();

    private static final float BODY_SCALE = positive("scale", "bodySize");
    private static final float BASE_DISTANCE_SCALE = positive("scale", "distance");
    private static final float DISTANCE_SCALE = BASE_DISTANCE_SCALE
        * SystemScale.factor(PlayerSettings.load(PlayerSettings.FILE).getSystemScale());
    private static final JumpGateStyle JUMP_GATE_STYLE = new JumpGateStyle(
        positive("jumpGates", "radius"), positive("jumpGates", "minScreenRadius"),
        positive("jumpGates", "lensRadius"), positive("jumpGates", "lensReach"),
        positive("jumpGates", "glow"));

    private StarSystemConfig() {}

    /** How much larger stars, planets, moons and asteroids are than their base radius. */
    public static float bodyScale() {
        return BODY_SCALE;
    }

    /** How much farther apart things are than their base distance. */
    public static float distanceScale() {
        return DISTANCE_SCALE;
    }

    /** The distance scale at the usual system size, which saved games from before the setting were made at. */
    public static float baseDistanceScale() {
        return BASE_DISTANCE_SCALE;
    }

    public static JumpGateStyle jumpGateStyle() {
        return JUMP_GATE_STYLE;
    }

    @SuppressWarnings("unchecked")
    private static float positive(String section, String key) {
        Map<String, Object> values = (Map<String, Object>) ROOT.get(section);
        if (values == null || !(values.get(key) instanceof Number n) || n.floatValue() <= 0f) {
            throw new IllegalStateException("star_system.yaml: " + section + "." + key + " must be a number above 0");
        }
        return n.floatValue();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> loadRoot() {
        try (InputStream in = StarSystemConfig.class.getResourceAsStream("/config/star_system.yaml")) {
            if (in == null) throw new IllegalStateException("Missing /config/star_system.yaml");
            return new Yaml().load(in);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load star_system.yaml", e);
        }
    }

    @SuppressWarnings("unchecked")
    public static void applyStarType(StarSystem.StarType type) {
        Map<String, Object> stars = (Map<String, Object>) ROOT.get("starTypes");
        if (stars == null) return;
        Map<String, Object> cfg = (Map<String, Object>) stars.get(type.name());
        if (cfg == null) return;

        type.displayName = (String) cfg.get("displayName");
        type.radius = toFloat(cfg.get("radius")) * BODY_SCALE;
        type.granulationScale = toFloat(cfg.get("granulationScale"));
        type.hdrIntensity = toFloat(cfg.get("hdrIntensity"));
        type.hotColor.set(toVec3(cfg.get("hotColor")));
        type.midColor.set(toVec3(cfg.get("midColor")));
        type.coolColor.set(toVec3(cfg.get("coolColor")));
        type.coronaColor.set(toVec3(cfg.get("coronaColor")));
        type.lightColor.set(toVec3(cfg.get("lightColor")));
    }

    @SuppressWarnings("unchecked")
    public static List<StarSystem.StarBody> loadSystemStars(String systemId, String fallbackName, StarSystem.StarType fallbackType) {
        Map<String, Object> allStars = (Map<String, Object>) ROOT.get("systemStars");
        List<Map<String, Object>> list = (allStars != null) ? (List<Map<String, Object>>) allStars.get(systemId) : null;
        if (list == null || list.isEmpty()) {
            return Collections.singletonList(new StarSystem.StarBody("A", fallbackName, fallbackType,
                new StarSystem.OrbitSpec(0f, 0f, 0f, 0f)));
        }
        return clearedStars(list);
    }

    /** The stars of a system, their orbits kept clear of each other as the distance scale shrinks. */
    @SuppressWarnings("unchecked")
    private static List<StarSystem.StarBody> clearedStars(List<Map<String, Object>> list) {
        int n = list.size();
        float[] wanted = new float[n];
        float[] radii = new float[n];
        for (int i = 0; i < n; i++) {
            StarSystem.OrbitSpec orbit = toOrbit((List<Object>) list.get(i).get("orbit"));
            wanted[i] = orbit.orbitRadius * DISTANCE_SCALE;
            radii[i] = StarSystem.StarType.valueOf((String) list.get(i).get("starType")).radius;
        }
        float[] orbits = starOrbits(list, wanted, radii);
        StarSystem.StarBody[] result = new StarSystem.StarBody[n];
        for (int i = 0; i < n; i++) {
            Map<String, Object> sm = list.get(i);
            StarSystem.OrbitSpec listed = toOrbit((List<Object>) sm.get("orbit"));
            result[i] = new StarSystem.StarBody((String) sm.get("id"), (String) sm.get("name"),
                StarSystem.StarType.valueOf((String) sm.get("starType")), withDistance(listed, orbits[i]));
        }
        return List.of(result);
    }

    /**
     * Stars that move at one speed are a group around one centre. The groups are cleared from
     * the middle outwards, each outside the reach of the ones inside it.
     */
    @SuppressWarnings("unchecked")
    private static float[] starOrbits(List<Map<String, Object>> list, float[] wanted, float[] radii) {
        java.util.TreeMap<Float, List<Integer>> groups = new java.util.TreeMap<>();
        for (int i = 0; i < wanted.length; i++) {
            float speed = toOrbit((List<Object>) list.get(i).get("orbit")).orbitSpeed;
            groups.computeIfAbsent(speed, k -> new ArrayList<>()).add(i);
        }
        List<List<Integer>> inOrder = new ArrayList<>(groups.values());
        inOrder.sort(java.util.Comparator.comparingDouble(g -> wanted[g.get(0)]));
        float[] orbits = new float[wanted.length];
        float reach = 0f;
        for (List<Integer> group : inOrder) {
            float[] cleared = OrbitClearance.starGroup(pick(wanted, group), pick(radii, group), reach);
            for (int k = 0; k < group.size(); k++) {
                orbits[group.get(k)] = cleared[k];
                reach = Math.max(reach, cleared[k] + radii[group.get(k)]);
            }
        }
        return orbits;
    }

    private static float[] pick(float[] values, List<Integer> indexes) {
        float[] picked = new float[indexes.size()];
        for (int k = 0; k < picked.length; k++) picked[k] = values[indexes.get(k)];
        return picked;
    }

    @SuppressWarnings("unchecked")
    public static List<StarSystem.Planet> loadSystemPlanets(String systemId) {
        return loadSystemPlanets(systemId,
            loadSystemStars(systemId, systemId, StarSystem.StarType.G_SOL_YELLOW));
    }

    /** The planets of a system, each clear of the star it circles and of the planets inside it. */
    @SuppressWarnings("unchecked")
    public static List<StarSystem.Planet> loadSystemPlanets(String systemId, List<StarSystem.StarBody> stars) {
        Map<String, Object> systems = (Map<String, Object>) ROOT.get("systems");
        if (systems == null) return Collections.emptyList();
        List<Map<String, Object>> list = (List<Map<String, Object>>) systems.get(systemId);
        if (list == null) return Collections.emptyList();
        float[] distances = clearedPlanetOrbits(list, stars,
            KeplerSpacing.distances(list.stream().map(StarSystemConfig::listedOrbit).toList()));
        List<StarSystem.Planet> result = new ArrayList<>();
        for (int i = 0; i < distances.length; i++) {
            result.add(buildPlanet(list.get(i), distances[i]));
        }
        return result;
    }

    /** Scales the planets' distances, then keeps each outside the star and the planet inside it. */
    private static float[] clearedPlanetOrbits(List<Map<String, Object>> list,
                                               List<StarSystem.StarBody> stars, float[] kepler) {
        float[] cleared = new float[kepler.length];
        java.util.Map<String, List<Integer>> byStar = new LinkedHashMap<>();
        for (int i = 0; i < kepler.length; i++) {
            byStar.computeIfAbsent(String.valueOf(list.get(i).get("parentStar")), k -> new ArrayList<>()).add(i);
        }
        byStar.forEach((starId, indexes) -> {
            float[] wanted = new float[indexes.size()];
            float[] reach = new float[indexes.size()];
            for (int k = 0; k < wanted.length; k++) {
                wanted[k] = kepler[indexes.get(k)] * DISTANCE_SCALE;
                reach[k] = planetReach(list.get(indexes.get(k)));
            }
            float[] orbits = OrbitClearance.planets(wanted, reach, starRadius(starId, stars));
            for (int k = 0; k < orbits.length; k++) cleared[indexes.get(k)] = orbits[k];
        });
        return cleared;
    }

    /** The radius of the named star, or of the one in the middle if no star is named. */
    private static float starRadius(String starId, List<StarSystem.StarBody> stars) {
        for (StarSystem.StarBody star : stars) {
            if (star.id.equals(starId)) return star.starType.radius;
        }
        return stars.isEmpty() ? 0f : stars.get(0).starType.radius;
    }

    /** How far from the middle of a planet its surface, binary partner or farthest moon reaches. */
    @SuppressWarnings("unchecked")
    private static float planetReach(Map<String, Object> pm) {
        float radius = toFloat(pm.get("radius")) * BODY_SCALE;
        float reach = radius;
        if (pm.containsKey("binaryOffset")) reach += toFloat(pm.get("binaryOffset")) * DISTANCE_SCALE;
        List<Map<String, Object>> moons = (List<Map<String, Object>>) pm.get("moons");
        if (moons == null) return reach;
        float[] orbits = moonOrbits(moons, radius);
        for (int i = 0; i < orbits.length; i++) {
            reach = Math.max(reach, orbits[i] + toFloat(moons.get(i).get("radius")) * BODY_SCALE);
        }
        return reach;
    }

    /** The moons' distances from their planet, each outside the planet and the moon inside it. */
    @SuppressWarnings("unchecked")
    private static float[] moonOrbits(List<Map<String, Object>> moons, float planetRadius) {
        float[] wanted = new float[moons.size()];
        float[] radii = new float[moons.size()];
        for (int i = 0; i < wanted.length; i++) {
            wanted[i] = toOrbit((List<Object>) moons.get(i).get("orbit")).orbitRadius * DISTANCE_SCALE;
            radii[i] = toFloat(moons.get(i).get("radius")) * BODY_SCALE;
        }
        return OrbitClearance.moons(wanted, radii, planetRadius);
    }

    /**
     * One planet of a system built at another size, with its moons to match, for showing
     * outside the game's own world. It has no place in an orbit.
     */
    @SuppressWarnings("unchecked")
    public static StarSystem.Planet loadPlanetSized(String systemId, String name, float radius) {
        Map<String, Object> systems = (Map<String, Object>) ROOT.get("systems");
        List<Map<String, Object>> planets = (List<Map<String, Object>>) systems.getOrDefault(systemId, List.of());
        Map<String, Object> listed = planets.stream().filter(pm -> name.equals(pm.get("name"))).findFirst()
            .orElseThrow(() -> new IllegalStateException("star_system.yaml has no planet " + name + " in " + systemId));
        float factor = radius / (toFloat(listed.get("radius")) * BODY_SCALE);
        Map<String, Object> sized = resized(listed, factor);
        List<Map<String, Object>> moons = (List<Map<String, Object>>) listed.getOrDefault("moons", List.of());
        sized.put("moons", moons.stream().map(moon -> resized(moon, factor)).toList());
        return buildPlanet(sized, 0f);
    }

    /** Copies a planet or moon listing with its radius multiplied. */
    private static Map<String, Object> resized(Map<String, Object> body, float factor) {
        Map<String, Object> copy = new LinkedHashMap<>(body);
        copy.put("radius", toFloat(body.get("radius")) * factor);
        return copy;
    }

    @SuppressWarnings("unchecked")
    private static KeplerSpacing.Orbit listedOrbit(Map<String, Object> pm) {
        StarSystem.OrbitSpec orbit = toOrbit((List<Object>) pm.get("orbit"));
        String center = String.valueOf(pm.get("parentStar"));
        return new KeplerSpacing.Orbit(center, orbit.orbitRadius, orbit.orbitSpeed);
    }

    @SuppressWarnings("unchecked")
    private static StarSystem.Planet buildPlanet(Map<String, Object> pm, float distance) {
        boolean isBinary = Boolean.TRUE.equals(pm.get("isBinaryPluto"));
        float binaryOff = pm.containsKey("binaryOffset") ? toFloat(pm.get("binaryOffset")) * DISTANCE_SCALE : 0f;
        StarSystem.OrbitSpec listed = toOrbit((List<Object>) pm.get("orbit"));
        StarSystem.Planet p = new StarSystem.Planet(
            (String) pm.get("name"),
            toInt(pm.get("type")),
            toFloat(pm.get("radius")) * BODY_SCALE,
            withDistance(listed, distance),
            toFloat(pm.get("spinSpeed")),
            Boolean.TRUE.equals(pm.get("hasRings")),
            isBinary,
            binaryOff,
            toPalette((List<Object>) pm.get("palette"))
        );
        p.parentStarId = (String) pm.get("parentStar");
        addMoons(p, (List<Map<String, Object>>) pm.get("moons"));
        return p;
    }

    @SuppressWarnings("unchecked")
    private static void addMoons(StarSystem.Planet p, List<Map<String, Object>> moons) {
        if (moons == null) return;
        float[] orbits = moonOrbits(moons, p.radius);
        for (int i = 0; i < orbits.length; i++) {
            Map<String, Object> mm = moons.get(i);
            p.addMoon(new StarSystem.Moon(
                (String) mm.get("name"),
                toInt(mm.get("type")),
                toFloat(mm.get("radius")) * BODY_SCALE,
                withDistance(toOrbit((List<Object>) mm.get("orbit")), orbits[i]),
                toPalette((List<Object>) mm.get("palette"))
            ));
        }
    }

    private static StarSystem.OrbitSpec toOrbit(List<Object> vals) {
        return new StarSystem.OrbitSpec(
            toFloat(vals.get(0)), toFloat(vals.get(1)), toFloat(vals.get(2)), toFloat(vals.get(3)));
    }

    private static StarSystem.OrbitSpec withDistance(StarSystem.OrbitSpec orbit, float distance) {
        return new StarSystem.OrbitSpec(distance, orbit.startAngle, orbit.orbitSpeed, orbit.inclinationOrTilt);
    }

    private static StarSystem.BodyPalette toPalette(List<Object> vals) {
        return new StarSystem.BodyPalette(
            new Vector3f(toFloat(vals.get(0)), toFloat(vals.get(1)), toFloat(vals.get(2))),
            new Vector3f(toFloat(vals.get(3)), toFloat(vals.get(4)), toFloat(vals.get(5))),
            new Vector3f(toFloat(vals.get(6)), toFloat(vals.get(7)), toFloat(vals.get(8)))
        );
    }

    @SuppressWarnings("unchecked")
    private static Vector3f toVec3(Object obj) {
        List<Object> vals = (List<Object>) obj;
        return new Vector3f(toFloat(vals.get(0)), toFloat(vals.get(1)), toFloat(vals.get(2)));
    }

    private static float toFloat(Object o) {
        return ((Number) o).floatValue();
    }

    private static int toInt(Object o) {
        return ((Number) o).intValue();
    }
}
