package spaceinc.combat;

import spaceinc.config.CombatRules;
import spaceinc.game.GameState;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;

/**
 * A derelict drone hulk drifting beyond the Sol trade exchange, for trying weapons on. It
 * has a shield and a hull like any target, leaves a wreck to salvage when destroyed, and a
 * fresh one drifts in a little later. It never fires back.
 */
public final class TrainingHulk implements CombatTarget {
    public static final String NAME = "DERELICT DRONE HULK";
    static final String SYSTEM_ID = "SOL";
    static final String STATION_ID = "SOL_MARKET";
    static final Hitpoints.Capacity CAPACITY = new Hitpoints.Capacity(300.0, 1200.0);
    static final double SHIELD_REGEN = 20.0;
    static final double RESPAWN_SECONDS = 90.0;
    /** How far beyond the station, away from its planet, the hulk drifts, in km. */
    static final float STATION_GAP = 45f;
    /** The hulk drifts round a small circle, so that it crosses the sights a little. */
    static final float DRIFT_RADIUS = 6f;
    static final float DRIFT_TURN = 0.6f;
    static final float SIGNATURE = 2.5f;
    static final float RADIUS = 1.6f;

    private final Vector3f position = new Vector3f();
    private final Vector3f velocity = new Vector3f();
    private final Hitpoints hitpoints = new Hitpoints();
    private float driftAngle;
    private double respawnIn;
    private boolean wrecked;
    private boolean placed;

    @Override public String name() { return NAME; }
    @Override public Vector3f position() { return position; }
    @Override public Vector3f velocity() { return velocity; }
    @Override public float signature() { return SIGNATURE; }
    @Override public float radius() { return RADIUS; }
    @Override public Hitpoints hitpoints() { return hitpoints; }
    @Override public Hitpoints.Capacity capacity() { return CAPACITY; }

    /** The station the hulk drifts beside, when the player is in Sol. */
    static StarSystem.MarketStation station(GameState s) {
        if (!SYSTEM_ID.equals(s.currentSystemId)) return null;
        for (StarSystem.MarketStation st : s.starSystem.marketStations) {
            if (STATION_ID.equals(st.id)) return st;
        }
        return null;
    }

    /** True while there is a hulk to shoot at here. */
    public boolean isPresent(GameState s) {
        return !isDestroyed() && station(s) != null;
    }

    /** Drifts the hulk along, recharges its shield, and brings a new one once the wait is over. */
    public void update(GameState s, float dt) {
        StarSystem.MarketStation st = station(s);
        if (st == null) {
            placed = false;
            return;
        }
        if (isDestroyed()) {
            awaitRespawn(dt);
            return;
        }
        hitpoints.regenerate(dt, SHIELD_REGEN, CombatRules.get().shieldRegenDelay());
        drift(st, dt);
    }

    private void drift(StarSystem.MarketStation st, float dt) {
        driftAngle += DRIFT_TURN * dt;
        Vector3f outward = new Vector3f(st.position).sub(st.hostPlanet.position);
        outward.y = 0f;
        if (outward.lengthSquared() < 1e-6f) outward.set(1f, 0f, 0f);
        Vector3f next = outward.normalize(st.radius + STATION_GAP).add(st.position)
            .add((float) Math.cos(driftAngle) * DRIFT_RADIUS, 0f, (float) Math.sin(driftAngle) * DRIFT_RADIUS);
        if (placed && dt > 0f) velocity.set(next).sub(position).div(dt);
        else velocity.zero();
        position.set(next);
        placed = true;
    }

    /** Counts down to a new hulk, once the old one's wreck has been left. */
    private void awaitRespawn(float dt) {
        if (!wrecked) return;
        respawnIn -= dt;
        if (respawnIn <= 0.0) respawn();
    }

    private void respawn() {
        hitpoints.restore(0.0, 0.0);
        wrecked = false;
        placed = false;
    }

    /** True once, just after the hulk is destroyed: it is time to leave a wreck. */
    boolean takeDestruction() {
        if (!isDestroyed() || wrecked) return false;
        wrecked = true;
        respawnIn = RESPAWN_SECONDS;
        return true;
    }
}
