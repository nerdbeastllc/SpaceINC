package spaceinc.render;

import spaceinc.config.DiscoveryRules;
import spaceinc.discovery.Site;
import spaceinc.game.GameState;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Sites in space: wrecks and caches as derelict hulls, dead stations as dark stations, and signals
 * and anomalies as faint bubbles.
 */
final class SiteScene {
    /** Halcyon grey-gold, so a site never looks like a fresh combat wreck. */
    static final Vector4f SITE_TINT = new Vector4f(0.62f, 0.55f, 0.38f, 0.45f);
    static final float TUMBLE = 0.05f;
    static final float ANOMALY_BUBBLE = 6f;

    /** A bubble to draw: an unidentified signal's sphere, or an anomaly's glow. */
    record Bubble(Vector3f position, float radius, boolean signal) {}

    private SiteScene() {}

    /** Draws the identified sites here with the lit ship shader, which the caller has set up. */
    static void drawSites(GameState s, Shader shader, Mesh derelict, Mesh station) {
        shader.setVec4("uTint", SITE_TINT);
        for (Site site : s.discoveries.sites.shownIn(s.currentSystemId)) {
            Mesh mesh = meshFor(site, derelict, station);
            if (mesh == null || !site.isKnown()) continue;
            shader.setMat4("uModel", model(site, s));
            mesh.draw();
        }
        shader.setVec4("uTint", CombatScene.NO_TINT);
    }

    private static Mesh meshFor(Site site, Mesh derelict, Mesh station) {
        return switch (site.def.kind()) {
            case WRECK, DATA_CACHE -> derelict;
            case DEAD_STATION -> station;
            case ANOMALY -> null;
        };
    }

    static Matrix4f model(Site site, GameState s) {
        float spin = s.currentElapsed * TUMBLE;
        float scale = switch (site.def.kind()) {
            case DATA_CACHE -> 0.9f;
            case DEAD_STATION -> 1.3f;
            default -> site.radius();
        };
        return new Matrix4f().translate(site.position(s.starSystem)).rotateY(spin).rotateX(0.4f).scale(scale);
    }

    /** Signals and anomalies here, as bubbles. */
    static List<Bubble> bubbles(GameState s) {
        DiscoveryRules rules = s.discoveries.rules;
        List<Bubble> bubbles = new ArrayList<>();
        for (Site site : s.discoveries.sites.shownIn(s.currentSystemId)) {
            if (site.isSignal()) {
                bubbles.add(new Bubble(site.signalCentre(s.starSystem, rules.signal().offset()), (float) rules.signal().radius(), true));
            } else if (site.def.kind() == DiscoveryRules.Kind.ANOMALY) {
                bubbles.add(new Bubble(site.position(s.starSystem), ANOMALY_BUBBLE, false));
            }
        }
        return bubbles;
    }
}
