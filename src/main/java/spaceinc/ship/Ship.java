package spaceinc.ship;

import spaceinc.combat.Hitpoints;
import spaceinc.config.CombatRules;
import spaceinc.config.ItemCatalog;
import spaceinc.items.ShipInventory;
import spaceinc.render.Shader;
import spaceinc.world.StarSystemConfig;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.util.ArrayDeque;
import java.util.Deque;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

public class Ship {
    public final Vector3f position = arrivalPoint();
    public final Vector3f velocity = new Vector3f();
    public float yaw = (float) Math.PI; // Facing toward the star initially
    public float bank = 0f;
    public float thrustLevel = 0f;

    public final Autopilot autopilot = new Autopilot();
    public final ShipInventory inventory = new ShipInventory();
    public final ShipFitting fitting = new ShipFitting(3, 2, 2, 2);
    public final ShipTanks tanks = new ShipTanks();
    /** Damage to the shield and hull. */
    public final Hitpoints hitpoints = new Hitpoints();
    private boolean afterburning;
    private boolean warping;
    /** Below this speed, in km per second, the ship counts as at rest and burns no fuel. */
    private static final float AT_REST_SPEED = 0.5f;

    /** How fast manual piloting brings the ship back to the flight plane, in km per second. */
    private static final float LEVEL_OUT_SPEED = 12.0f;
    private static final float BASE_CRUISE_SPEED = 20.0f;
    private static final float BASE_BOOST_SPEED = 44.0f;
    private static final float CRUISE_ACCEL = 18.0f;
    private static final float BOOST_ACCEL = 38.0f;
    private static final float BASE_TURN_RATE = 5.5f;
    private static final float BASE_HULL_HP = 500.0f;

    /** Where the ship appears at the start of a game and after a jump. */
    public static Vector3f arrivalPoint() {
        return new Vector3f(0f, 0f, 118f * StarSystemConfig.distanceScale());
    }

    public boolean hitTest(Vector3f rayOrigin, Vector3f rayDir) {
        Vector3f oc = new Vector3f(position).sub(rayOrigin);
        float proj = oc.dot(rayDir);
        if (proj < 0) return false;
        float distCam = position.distance(rayOrigin);
        float pickR = Math.max(2.2f, distCam * 0.024f);
        float d2 = oc.lengthSquared() - proj * proj;
        return d2 <= pickR * pickR;
    }

    private static final int MAX_TRAIL = 90;
    private final Deque<Vector3f> trailPoints = new ArrayDeque<>();
    private float trailTimer = 0f;
    private int trailVao = 0;
    private int trailVbo = 0;

    public void initTrail() {
        trailVao = glGenVertexArrays();
        trailVbo = glGenBuffers();
        glBindVertexArray(trailVao);
        glBindBuffer(GL_ARRAY_BUFFER, trailVbo);
        glBufferData(GL_ARRAY_BUFFER, (long) MAX_TRAIL * 4 * Float.BYTES, GL_DYNAMIC_DRAW);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 4 * Float.BYTES, 0);
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(1, 1, GL_FLOAT, false, 4 * Float.BYTES, 3L * Float.BYTES);
        glBindVertexArray(0);
    }

    public void update(float dt, Vector3f manualInputDir, boolean boost) {
        boolean hasManual = manualInputDir.lengthSquared() > 0.01f;
        if (hasManual) autopilot.disengage(); // Manual piloting overrides the autopilot
        afterburning = boost && (hasManual || autopilot.isActive());

        if (autopilot.isActive()) {
            followAutopilot(dt, boost);
        } else if (hasManual) {
            steer(dt, new Vector3f(manualInputDir).normalize(), boost);
        } else {
            coast(dt);
        }

        position.add(new Vector3f(velocity).mul(dt));
        recordTrail(dt);
    }

    boolean isMoving() {
        return velocity.length() > AT_REST_SPEED;
    }

    /** True while the engines are being driven with the afterburner. */
    public boolean isAfterburning() {
        return afterburning;
    }

    public void syncFittingStats() {
        inventory.setCapacityBonus(fitting.sumStat("cargoMass"), fitting.sumStat("cargoVolume"));
    }

    /** True while the warp drive is engaged. */
    public boolean isWarping() {
        return warping;
    }

    public void setWarping(boolean warping) {
        this.warping = warping;
    }

    public float maxSpeed(boolean boost) {
        if (warping) return ItemCatalog.get().survival.warp().speed();
        float bonus = (float) fitting.sumStat(boost ? "boostSpeed" : "cruiseSpeed");
        return (boost ? BASE_BOOST_SPEED : BASE_CRUISE_SPEED) + bonus;
    }

    public float acceleration(boolean boost) {
        if (warping) return ItemCatalog.get().survival.warp().acceleration();
        float bonus = (float) fitting.sumStat("accel");
        return (boost ? BOOST_ACCEL : CRUISE_ACCEL) + bonus;
    }

    public float turnRate() {
        return BASE_TURN_RATE + (float) fitting.sumStat("turnRate");
    }

    public float maxShieldHp() {
        return (float) fitting.sumStat("shieldHp");
    }

    public float shieldRegen() {
        return (float) fitting.sumStat("shieldRegen");
    }

    public float maxHullHp() {
        return BASE_HULL_HP + (float) fitting.sumStat("hullHp");
    }

    /** The shield and hull the fitted ship has when undamaged. */
    public Hitpoints.Capacity capacity() {
        return new Hitpoints.Capacity(maxShieldHp(), maxHullHp());
    }

    /** Recharges the shield, once it has gone long enough without being hit. */
    public void regenerateShield(float dt) {
        hitpoints.clampTo(capacity());
        hitpoints.regenerate(dt, shieldRegen(), CombatRules.get().shieldRegenDelay());
    }

    private void steer(float dt, Vector3f direction, boolean boost) {
        turnToward(dt, direction);
        Vector3f forward = new Vector3f((float) Math.sin(yaw), 0f, (float) Math.cos(yaw));
        velocity.y = 0f;
        velocity.add(forward.mul(acceleration(boost) * dt));
        slowToLimit(dt, maxSpeed(boost));
        position.y -= Math.signum(position.y) * Math.min(Math.abs(position.y), LEVEL_OUT_SPEED * dt);
        easeThrust(dt, warping ? 2.5f : boost ? 1.5f : 1.0f);
    }

    /** Holds the speed to a limit, bringing it down fast, not at once, after warp ends. */
    private void slowToLimit(float dt, float limit) {
        float speed = velocity.length();
        if (speed <= limit) return;
        float slowed = Math.max(limit, speed - ItemCatalog.get().survival.warp().acceleration() * dt);
        velocity.normalize().mul(slowed);
    }

    private void followAutopilot(float dt, boolean boost) {
        Vector3f change = autopilot.desiredVelocity(position, dt, maxSpeed(boost), acceleration(false)).sub(velocity);
        boolean tooFast = velocity.length() > maxSpeed(boost);
        float limit = (tooFast ? ItemCatalog.get().survival.warp().acceleration() : acceleration(boost)) * dt;
        if (change.length() > limit) change.normalize(limit);
        velocity.add(change);

        float speed = velocity.length();
        if (Math.hypot(velocity.x, velocity.z) > 0.5) turnToward(dt, velocity);
        easeThrust(dt, 0.15f + 0.85f * Math.min(1.5f, speed / maxSpeed(false)));
    }

    /** Gentle space drag for crisp isometric feel. */
    private void coast(float dt) {
        float drag = (float) Math.exp(-2.2 * dt);
        velocity.mul(drag);
        bank += (0f - bank) * Math.min(1.0f, dt * 4.0f);
        thrustLevel += (0.15f - thrustLevel) * Math.min(1.0f, dt * 5.0f);
    }

    private void turnToward(float dt, Vector3f direction) {
        float targetYaw = (float) Math.atan2(direction.x, direction.z);
        float diff = normalizeAngle(targetYaw - yaw);
        yaw = normalizeAngle(yaw + diff * Math.min(1.0f, dt * turnRate()));

        float targetBank = Math.max(-0.55f, Math.min(0.55f, -diff * 0.9f));
        bank += (targetBank - bank) * Math.min(1.0f, dt * 6.0f);
    }

    private void easeThrust(float dt, float level) {
        thrustLevel += (level - thrustLevel) * Math.min(1.0f, dt * 8.0f);
    }

    private void recordTrail(float dt) {
        trailTimer += dt;
        if (trailTimer >= 0.03f) {
            trailTimer = 0f;
            Vector3f aft = new Vector3f(
                position.x - (float) Math.sin(yaw) * 1.15f,
                position.y,
                position.z - (float) Math.cos(yaw) * 1.15f
            );
            trailPoints.addFirst(aft);
            while (trailPoints.size() > MAX_TRAIL) {
                trailPoints.removeLast();
            }
        }
    }

    public Matrix4f getModelMatrix() {
        return new Matrix4f()
            .translate(position)
            .rotateY(yaw)
            .rotateZ(bank)
            .scale(0.95f);
    }

    public void drawTrail(Shader lineShader, Matrix4f view, Matrix4f proj) {
        if (trailPoints.size() < 2) return;

        int n = trailPoints.size();
        FloatBuffer fb = MemoryUtil.memAllocFloat(n * 4);
        int idx = 0;
        for (Vector3f p : trailPoints) {
            float alpha = 1.0f - ((float) idx / (n - 1));
            alpha = alpha * alpha;
            fb.put(p.x).put(p.y).put(p.z).put(alpha);
            idx++;
        }
        fb.flip();

        glBindBuffer(GL_ARRAY_BUFFER, trailVbo);
        glBufferSubData(GL_ARRAY_BUFFER, 0, fb);
        MemoryUtil.memFree(fb);

        lineShader.use();
        lineShader.setMat4("uView", view);
        lineShader.setMat4("uProjection", proj);
        lineShader.setVec3("uColor", 1.75f, 0.78f, 0.14f);
        lineShader.setInt("uUseAlphaAttr", 1); // fade along the trail
        lineShader.setFloat("uOpacity", 0.85f);

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE);
        glBindVertexArray(trailVao);
        glDrawArrays(GL_LINE_STRIP, 0, n);
        glBindVertexArray(0);
        glDisable(GL_BLEND);
    }

    private static float normalizeAngle(float a) {
        while (a > Math.PI) a -= (float) (2.0 * Math.PI);
        while (a < -Math.PI) a += (float) (2.0 * Math.PI);
        return a;
    }

    public void dispose() {
        if (trailVao != 0) glDeleteVertexArrays(trailVao);
        if (trailVbo != 0) glDeleteBuffers(trailVbo);
    }
}
