package spaceinc;

import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Draws the hulls in a fight: the training hulk turning slowly as it drifts, hostiles,
 * Federation patrol cutters, and the wrecks tumbling where things were destroyed.
 */
final class CombatScene {
    static final float HULK_SCALE = 1.6f;
    static final float WRECK_SCALE = 1.2f;
    private static final float HULK_TURN = 0.3f;
    private static final float WRECK_TUMBLE = 0.15f;
    static final float HOSTILE_SCALE = 1.4f;
    /** Scavenger rust, laid over the hull and engines. */
    static final Vector4f SCAVENGER_TINT = new Vector4f(1.0f, 0.42f, 0.16f, 0.75f);
    /** Federation blue and white, for the patrol cutters. */
    static final Vector4f FEDERATION_TINT = new Vector4f(0.55f, 0.78f, 1.0f, 0.7f);
    static final float PATROL_SCALE = 1.6f;
    static final Vector4f PLAYER_WRECK_TINT = new Vector4f(0.3f, 0.8f, 1.0f, 0.5f);
    static final Vector4f NO_TINT = new Vector4f();

    private CombatScene() {}

    /** The meshes a fight is drawn with. */
    record Meshes(Mesh derelict, Mesh skiff, Mesh raider) {
        static Meshes create(Mesh derelict) {
            return new Meshes(derelict, HostileMeshFactory.createSkiff(), HostileMeshFactory.createRaider());
        }

        Mesh forHull(String hullKey) {
            return HostileSpawner.RAIDER.equals(hullKey) ? raider : skiff;
        }
    }

    /** Draws with the lit shader, which must already be in use with the camera set. */
    static void drawHulls(GameState s, Shader shader, Meshes meshes) {
        float time = s.currentElapsed;
        if (s.combat.hulk.isPresent(s)) {
            shader.setFloat("uThrust", 0.2f);
            shader.setMat4("uModel", hulkModel(s.combat.hulk, time));
            meshes.derelict().draw();
        }
        drawHostiles(s, shader, meshes);
        drawPatrols(s, shader, meshes);
        shader.setFloat("uThrust", 0f);
        for (Wreck w : s.combat.wrecks.inSystem(s.currentSystemId)) {
            shader.setMat4("uModel", wreckModel(w, time));
            meshes.derelict().draw();
        }
        shader.setVec4("uTint", PLAYER_WRECK_TINT);
        for (PlayerWreck w : s.combat.playerWrecks.inSystem(s.currentSystemId)) {
            shader.setMat4("uModel", new Matrix4f().translate(w.position).rotateXYZ(0.4f, time * 0.1f, 0.3f).scale(WRECK_SCALE));
            meshes.derelict().draw();
        }
        shader.setVec4("uTint", NO_TINT);
    }

    private static void drawHostiles(GameState s, Shader shader, Meshes meshes) {
        shader.setFloat("uThrust", 0.9f);
        shader.setVec4("uTint", SCAVENGER_TINT);
        for (Hostile h : s.combat.hostiles.all()) {
            shader.setMat4("uModel", hostileModel(h));
            meshes.forHull(h.hull.key()).draw();
        }
        shader.setVec4("uTint", NO_TINT);
    }

    private static void drawPatrols(GameState s, Shader shader, Meshes meshes) {
        shader.setFloat("uThrust", 0.9f);
        shader.setVec4("uTint", FEDERATION_TINT);
        for (PatrolShip ship : s.combat.patrol.ships()) {
            shader.setMat4("uModel", new Matrix4f().translate(ship.position).rotateY(ship.yaw).scale(PATROL_SCALE));
            meshes.raider().draw();
        }
        shader.setVec4("uTint", NO_TINT);
    }

    static Matrix4f hostileModel(Hostile h) {
        return new Matrix4f().translate(h.position).rotateY(h.yaw).scale(HOSTILE_SCALE * (0.6f + h.signature() * 0.25f));
    }

    static Matrix4f hulkModel(TrainingHulk hulk, float time) {
        return new Matrix4f().translate(hulk.position()).rotateY(time * HULK_TURN).scale(HULK_SCALE);
    }

    /** Each wreck tumbles about its own axis, set by its id, so no two turn alike. */
    static Matrix4f wreckModel(Wreck w, float time) {
        float spin = time * WRECK_TUMBLE * (1f + (w.id % 5) * 0.2f);
        return new Matrix4f().translate(w.position)
            .rotateXYZ(spin + w.id, spin * 0.6f + w.id * 1.7f, w.id * 0.9f)
            .scale(WRECK_SCALE);
    }
}
