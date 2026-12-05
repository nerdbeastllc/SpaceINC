package spaceinc.render;

import spaceinc.combat.TrainingHulk;
import spaceinc.combat.Wreck;
import spaceinc.combat.allies.AlliedShip;
import spaceinc.combat.allies.Allies;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.combat.hostiles.Outpost;
import spaceinc.config.CompanyRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.ship.PlayerWreck;

import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Draws the hulls in a fight: the training hulk turning slowly as it drifts, hostiles,
 * allied ships in their factions' colours, and the wrecks tumbling where things were destroyed.
 */
final class CombatScene {
    static final float HULK_SCALE = 1.6f;
    static final float WRECK_SCALE = 1.2f;
    private static final float HULK_TURN = 0.3f;
    private static final float WRECK_TUMBLE = 0.15f;
    static final float HOSTILE_SCALE = 1.4f;
    /** Scavenger rust, laid over the hull and engines. */
    static final Vector4f SCAVENGER_TINT = new Vector4f(1.0f, 0.42f, 0.16f, 0.75f);
    /** How strongly a faction's colour is laid over its ships. */
    static final float FACTION_TINT = 0.75f;
    static final float OUTPOST_SCALE = 5f;
    private static final float OUTPOST_TURN = 0.05f;
    /** How strongly an allied hull's colour is laid over it. */
    static final float ALLY_TINT = 0.7f;
    static final float ALLY_SCALE = 1.6f;
    static final float FREIGHTER_SCALE = 2.4f;
    static final Vector4f PLAYER_WRECK_TINT = new Vector4f(0.3f, 0.8f, 1.0f, 0.5f);
    /** No tint at all. Not {@code new Vector4f()}, which is (0, 0, 0, 1): fully black. */
    static final Vector4f NO_TINT = new Vector4f(0f, 0f, 0f, 0f);
    /** How strongly the company's livery colours its drones and structures. */
    static final float LIVERY_TINT = 0.55f;
    /** Every hostile's engines and lights glow red, whatever its faction's colour. */
    static final Vector4f HOSTILE_GLOW = new Vector4f(2.4f, 0.16f, 0.1f, 1f);

    private CombatScene() {}

    /** The meshes a fight is drawn with. */
    record Meshes(Mesh derelict, Mesh skiff, Mesh raider) {
        static Meshes create(Mesh derelict) {
            return new Meshes(derelict, HostileMeshFactory.createSkiff(), HostileMeshFactory.createRaider());
        }

        Mesh forHull(String hullKey) {
            return HostileSpawner.RAIDER.equals(hullKey) ? raider : skiff;
        }

        /** The light, fast hulls are drawn as skiffs, the rest as raiders. */
        Mesh forHull(HostileRules.HullSpec hull) {
            return switch (hull.role()) {
                case TACKLER, DRONE -> skiff;
                case SKIRMISHER -> forHull(hull.key());
                default -> raider;
            };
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
        drawOutpost(s, shader, meshes);
        drawAllies(s, shader, meshes);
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
        shader.setVec4("uGlow", HOSTILE_GLOW);
        for (Hostile h : s.combat.hostiles.all()) {
            shader.setVec4("uTint", tint(h.faction));
            shader.setMat4("uModel", hostileModel(h));
            meshes.forHull(h.hull).draw();
        }
        shader.setVec4("uTint", NO_TINT);
        shader.setVec4("uGlow", NO_TINT);
    }

    /** The system's outpost, a great slow-turning hull in its faction's colours. */
    private static void drawOutpost(GameState s, Shader shader, Meshes meshes) {
        Outpost outpost = s.combat.outposts.here(s);
        if (outpost == null || outpost.isDestroyed()) return;
        shader.setFloat("uThrust", 0.1f);
        shader.setVec4("uTint", tint(outpost.faction));
        shader.setVec4("uGlow", HOSTILE_GLOW);
        shader.setMat4("uModel", new Matrix4f().translate(outpost.position())
            .rotateY(s.currentElapsed * OUTPOST_TURN).scale(OUTPOST_SCALE));
        meshes.derelict().draw();
        shader.setVec4("uTint", NO_TINT);
        shader.setVec4("uGlow", NO_TINT);
    }

    /** A faction's colour as a tint, or scavenger rust if it has none. */
    /** The company's livery laid over its drones and structures, or no tint if none is chosen. */
    static Vector4f livery(GameState s) {
        CompanyRules.Colours colours = s.company.colours();
        if (colours == null) return NO_TINT;
        float[] c = colours.primary();
        return new Vector4f(c[0], c[1], c[2], LIVERY_TINT);
    }

    static Vector4f tint(HostileRules.Faction faction) {
        float[] c = faction.tint();
        if (c == null || c.length < 3) return SCAVENGER_TINT;
        return new Vector4f(c[0], c[1], c[2], FACTION_TINT);
    }

    /** Patrol cutters, escorts and militia as raiders in their own colours; freighters as big skiffs. */
    private static void drawAllies(GameState s, Shader shader, Meshes meshes) {
        shader.setFloat("uThrust", 0.9f);
        for (AlliedShip ship : Allies.all(s)) {
            float[] c = ship.hull.tint();
            shader.setVec4("uTint", new Vector4f(c[0], c[1], c[2], ALLY_TINT));
            boolean freighter = ship.role == AlliedShip.Role.FREIGHTER;
            float scale = freighter ? FREIGHTER_SCALE : ALLY_SCALE;
            shader.setMat4("uModel", new Matrix4f().translate(ship.position).rotateY(ship.yaw).scale(scale));
            (freighter ? meshes.skiff() : meshes.raider()).draw();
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
