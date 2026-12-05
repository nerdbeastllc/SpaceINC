package spaceinc.choir;

import spaceinc.config.ChoirRules;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;

/**
 * A leviathan of a gas giant: down in its world's clouds most of the time, it rises now and then,
 * circles its world slowly and sinks again. Hurt badly, it dives, and does not rise for hours.
 */
public final class Leviathan {
    public enum Phase { DOWN, RISING, UP, SINKING }

    /** How deep it lies when down, in radii of its world: inside the clouds. */
    static final float DEPTH = 0.6f;

    public final ChoirCreature body;
    public final String planet;
    private Phase phase;
    private double phaseLeft;
    private double angle;
    /** Hull damage already paid out in resin. */
    double damageShed;
    /** True from a dive until it has sunk; it does not rise while the dive lasts. */
    private boolean diving;

    Leviathan(String planet, ChoirRules.Body rules, Phase phase, double phaseLeft) {
        this.planet = planet;
        this.body = new ChoirCreature(ChoirCreature.Kind.LEVIATHAN, "LEVIATHAN OF " + planet, rules);
        this.phase = phase;
        this.phaseLeft = phaseLeft;
    }

    public Phase phase() {
        return phase;
    }

    /** True while any of it is above the clouds, to be seen, shot and followed. */
    public boolean isUp() {
        return phase != Phase.DOWN;
    }

    /** Dives at once: it sinks and stays down until told it may rise. */
    void dive(ChoirRules.Cycle cycle) {
        if (diving) return;
        diving = true;
        phaseLeft = cycle.riseSeconds() * emergence(cycle);
        phase = Phase.SINKING;
    }

    boolean isDiving() {
        return diving;
    }

    /**
     * Moves it on round its world and through its rise and fall.
     *
     * @param mayRise false while a dive lasts
     */
    void update(StarSystem.Planet world, ChoirRules.Cycle cycle, boolean mayRise, float dt) {
        phaseLeft -= dt;
        if (phaseLeft <= 0) next(cycle, mayRise);
        angle += cycle.turnSpeed() * dt;
        float out = world.radius * (DEPTH + (float) (cycle.orbit() - DEPTH) * emergence(cycle));
        Vector3f at = new Vector3f((float) Math.cos(angle) * out, 0f, (float) Math.sin(angle) * out).add(world.position);
        body.steer(at, Double.MAX_VALUE, dt);
    }

    private void next(ChoirRules.Cycle cycle, boolean mayRise) {
        switch (phase) {
            case DOWN -> {
                if (!mayRise) return;
                phase = Phase.RISING;
                phaseLeft = cycle.riseSeconds();
                body.hitpoints.restore(0.0, 0.0);
                damageShed = 0.0;
            }
            case RISING -> {
                phase = Phase.UP;
                phaseLeft = cycle.upSeconds();
            }
            case UP -> {
                phase = Phase.SINKING;
                phaseLeft = cycle.riseSeconds();
            }
            case SINKING -> {
                phase = Phase.DOWN;
                phaseLeft = cycle.downSeconds();
                diving = false;
            }
        }
    }

    /** How far out of the clouds it is, from 0 (down) to 1 (up). */
    float emergence(ChoirRules.Cycle cycle) {
        double part = Math.max(0.0, Math.min(1.0, phaseLeft / cycle.riseSeconds()));
        return switch (phase) {
            case DOWN -> 0f;
            case RISING -> (float) (1.0 - part);
            case UP -> 1f;
            case SINKING -> (float) part;
        };
    }
}
