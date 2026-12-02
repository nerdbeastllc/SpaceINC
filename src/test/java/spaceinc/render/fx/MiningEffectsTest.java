package spaceinc.render.fx;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.testsupport.AutomationKit;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Which drones get a mining effect, where the beam goes, and what the strike throws up. */
class MiningEffectsTest {
    private static final float STEP = 1f / 60f;
    private static final float RADIUS = 2f;

    private GameState game;
    private Drone miner;
    private final Vector3f rockAt = new Vector3f(100f, 0f, 0f);

    @BeforeEach
    void newGame() {
        game = AutomationKit.game();
        miner = AutomationKit.drone(game, "MINING");
        miner.assignMiningTarget(new TargetInfo("ROCK", "TEST ROCK", List.of(), "UNCLAIMED", RADIUS, () -> rockAt));
        miner.position.set(rockAt).add(RADIUS + 2.4f, 0f, 0f);
        miner.state = Drone.State.ORBIT_MINING;
    }

    private void run(float seconds) {
        for (float t = 0f; t < seconds; t += STEP) game.miningEffects.update(game, STEP);
    }

    private long count(MiningParticle.Kind kind) {
        return game.miningEffects.of(miner).particles().stream().filter(p -> p.kind == kind).count();
    }

    @Test
    void aMiningDroneFiresItsBeamAtTheSurfaceBelowIt() {
        run(STEP);

        MiningEmitter effect = game.miningEffects.of(miner);
        assertNotNull(effect);
        assertTrue(effect.isFiring());
        assertEquals(RADIUS, effect.strikeWorld().distance(rockAt), 1e-4f);
        Vector3f down = new Vector3f(rockAt).sub(miner.position).normalize();
        Vector3f beam = new Vector3f(effect.strikeWorld()).sub(effect.nozzleWorld()).normalize();
        assertEquals(1f, down.dot(beam), 1e-4f);
    }

    @Test
    void theStrikeThrowsUpSparksSmokeAndRock() {
        run(1f);

        assertAll(
            () -> assertTrue(count(MiningParticle.Kind.SPARK) > 0),
            () -> assertTrue(count(MiningParticle.Kind.SMOKE) > 0),
            () -> assertTrue(count(MiningParticle.Kind.CHUNK) > 0));
    }

    @Test
    void droneThatIsNotMiningHasNoEffect() {
        miner.state = Drone.State.TRANSIT_TO_TARGET;

        run(1f);

        assertNull(game.miningEffects.of(miner));
    }

    @Test
    void whenMiningStopsTheBeamGoesOutAndTheLastParticlesFinish() {
        run(1f);
        miner.state = Drone.State.RETURN_TO_SHIP;

        run(STEP);
        MiningEmitter effect = game.miningEffects.of(miner);
        assertFalse(effect.isFiring());
        assertFalse(effect.particles().isEmpty());

        run(6f);
        assertNull(game.miningEffects.of(miner));
    }

    @Test
    void dronesInAnotherSystemHaveNoEffect() {
        Drone away = new Drone(game.nextDroneId++, DroneType.find("MINING"), "VEGA", new Vector3f(miner.position));
        away.assignMiningTarget(new TargetInfo("ROCK", "TEST ROCK", List.of(), "UNCLAIMED", RADIUS, () -> rockAt));
        away.state = Drone.State.ORBIT_MINING;
        game.deployedDrones.add(away);

        run(STEP);

        assertNull(game.miningEffects.of(away));
        assertNotNull(game.miningEffects.of(miner));
    }

    @Test
    void arrivingInAnotherSystemLeavesTheOldEffectsBehind() {
        run(1f);
        game.deployedDrones.clear();
        game.currentSystemId = "VEGA";

        run(STEP);

        assertTrue(game.miningEffects.emitters().isEmpty());
    }

    @Test
    void oneDroneNeverHasMoreThanTheLimitOfParticles() {
        run(30f);

        assertTrue(game.miningEffects.of(miner).particles().size() <= MiningEmitter.MAX_PARTICLES);
    }

    @Test
    void theEffectFollowsTheBodyAsItMoves() {
        run(0.5f);
        MiningEmitter effect = game.miningEffects.of(miner);
        Vector3f strikeBefore = effect.strikeWorld();

        rockAt.add(50f, 0f, 0f);
        miner.position.add(50f, 0f, 0f);
        run(STEP);

        assertEquals(50f, effect.strikeWorld().distance(strikeBefore), 1e-3f);
    }

    @Test
    void rockChunksEndUpInTheDrone() {
        run(0.3f);
        miner.state = Drone.State.RETURN_TO_SHIP;
        miner.position.set(rockAt).add(RADIUS + 2.4f, 0f, 0f);

        // Chunks are pulled in well before their life runs out; sparks and smoke fade.
        run(2.5f);

        MiningEmitter effect = game.miningEffects.of(miner);
        assertTrue(effect == null || effect.particles().stream().noneMatch(p -> p.kind == MiningParticle.Kind.CHUNK));
    }
}
