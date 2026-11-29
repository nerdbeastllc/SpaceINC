package spaceinc;

import org.joml.Vector3f;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Loads StarType definitions and Sol system planets/moons from config/star_system.yaml.
 */
public final class StarSystemConfig {
    private static final Map<String, Object> ROOT = loadRoot();

    private StarSystemConfig() {}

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
        type.radius = toFloat(cfg.get("radius"));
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
        List<StarSystem.StarBody> result = new ArrayList<>();
        for (Map<String, Object> sm : list) {
            result.add(new StarSystem.StarBody(
                (String) sm.get("id"),
                (String) sm.get("name"),
                StarSystem.StarType.valueOf((String) sm.get("starType")),
                toOrbit((List<Object>) sm.get("orbit"))
            ));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    public static List<StarSystem.Planet> loadSystemPlanets(String systemId) {
        Map<String, Object> systems = (Map<String, Object>) ROOT.get("systems");
        if (systems == null) return Collections.emptyList();
        List<Map<String, Object>> list = (List<Map<String, Object>>) systems.get(systemId);
        if (list == null) return Collections.emptyList();
        List<StarSystem.Planet> result = new ArrayList<>();
        for (Map<String, Object> pm : list) {
            result.add(buildPlanet(pm));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private static StarSystem.Planet buildPlanet(Map<String, Object> pm) {
        boolean isBinary = Boolean.TRUE.equals(pm.get("isBinaryPluto"));
        float binaryOff = pm.containsKey("binaryOffset") ? toFloat(pm.get("binaryOffset")) : 0f;
        StarSystem.Planet p = new StarSystem.Planet(
            (String) pm.get("name"),
            toInt(pm.get("type")),
            toFloat(pm.get("radius")),
            toOrbit((List<Object>) pm.get("orbit")),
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
        for (Map<String, Object> mm : moons) {
            p.addMoon(new StarSystem.Moon(
                (String) mm.get("name"),
                toInt(mm.get("type")),
                toFloat(mm.get("radius")),
                toOrbit((List<Object>) mm.get("orbit")),
                toPalette((List<Object>) mm.get("palette"))
            ));
        }
    }

    private static StarSystem.OrbitSpec toOrbit(List<Object> vals) {
        return new StarSystem.OrbitSpec(
            toFloat(vals.get(0)), toFloat(vals.get(1)), toFloat(vals.get(2)), toFloat(vals.get(3)));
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
