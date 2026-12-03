package spaceinc.combat.allies;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.combat.threat.ThreatDirector;
import spaceinc.combat.weapons.DamageModel;
import spaceinc.config.ThreatRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEffects;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Federation's answer to raiders in its core systems: a while after raiders appear,
 * patrol cutters arrive and hunt them. A contract bought at a core station halves the wait
 * in that system for a few hours. Patrols are not saved; contracts are.
 */
public final class FederationPatrol {
    /** Radians a second a cutter moves around what it circles. */
    private static final float CIRCLE_RATE = 0.45f;

    private final List<PatrolShip> ships = new ArrayList<>();
    /** Seconds until the patrol arrives, or negative when none has been called. */
    private double arrivesIn = -1.0;
    /** Play time until which each system's contract runs, by system id. */
    public final Map<String, Double> contractUntil = new HashMap<>();

    public List<PatrolShip> ships() {
        return Collections.unmodifiableList(ships);
    }

    /** Seconds until a called patrol arrives, or negative when none is on its way. */
    public double arrivesIn() {
        return arrivesIn;
    }

    public void clear() {
        ships.clear();
        arrivesIn = -1.0;
    }

    public boolean hasContract(GameState s) {
        return contractUntil.getOrDefault(s.currentSystemId, 0.0) > s.playClock.seconds();
    }

    /** Seconds a patrol takes to answer here. */
    double responseSeconds(GameState s) {
        double seconds = ThreatRules.get().patrol().response().seconds();
        return (hasContract(s) ? seconds * 0.5 : seconds) * StoryEffects.patrolShare(s.story.reputation);
    }

    public void update(GameState s, float dt) {
        if (!ThreatDirector.isCore(s)) {
            clear();
            return;
        }
        boolean raiders = s.combat.hostiles.all().stream().anyMatch(Hostile::isThreat);
        if (ships.isEmpty()) call(s, raiders, dt);
        for (PatrolShip ship : List.copyOf(ships)) fly(s, ship, dt);
        ships.removeIf(ship -> ship.leaving && ship.position.distance(s.ship.position) > PatrolShip.GONE_DISTANCE);
    }

    /** Calls a patrol when raiders appear, and brings it in once it has had time to come. */
    private void call(GameState s, boolean raiders, float dt) {
        if (!raiders) {
            arrivesIn = -1.0;
            return;
        }
        if (arrivesIn < 0.0) {
            arrivesIn = responseSeconds(s);
            s.setStatus(String.format("FEDERATION PATROL RESPONDING - ETA %.0f S", arrivesIn));
            StoryEvents.raise(s, StoryEvent.PATROL_RESPONDING);
            return;
        }
        arrivesIn -= dt;
        if (arrivesIn <= 0.0) arrive(s);
    }

    private void arrive(GameState s) {
        arrivesIn = -1.0;
        ThreatRules.Patrol rules = ThreatRules.get().patrol();
        Vector3f centre = HostileSpawner.arrivalPoint(s, s.ship.position);
        for (int i = 0; i < rules.response().ships(); i++) {
            Vector3f at = new Vector3f(centre).add(i * HostileSpawner.SPREAD, 0f, 0f);
            ships.add(new PatrolShip(at, rules.gun().weapon(), i * 2.1f));
        }
        s.setStatus("FEDERATION PATROL ARRIVED: " + ships.size() + " CUTTERS");
    }

    private static void fly(GameState s, PatrolShip ship, float dt) {
        float speed = ThreatRules.get().patrol().response().speed();
        if (ship.gun != null) ship.gun.tick(dt);
        Hostile target = ship.leaving ? null : nearestRaider(s, ship.position);
        if (target == null) {
            ship.leaving = true;
            Vector3f away = new Vector3f(ship.position).sub(s.ship.position);
            if (away.lengthSquared() < 1e-6f) away.set(1f, 0f, 0f);
            ship.flyToward(away.normalize(PatrolShip.GONE_DISTANCE * 2f).add(s.ship.position), speed, dt);
            return;
        }
        ship.circle += dt * CIRCLE_RATE;
        float hold = ship.gun == null ? 10f : (float) ship.gun.weapon.range() * PatrolShip.HOLD_SHARE;
        Vector3f goal = new Vector3f((float) Math.cos(ship.circle), 0f, (float) Math.sin(ship.circle))
            .mul(hold).add(target.position);
        ship.flyToward(goal, speed, dt);
        if (ship.gun == null) return;
        DamageModel.Shooter from = new DamageModel.Shooter(ship.position, ship.velocity);
        AlliedGunnery.fire(s, ship.gun, from, new AlliedGunnery.Aimed(target, ThreatRules.get().patrol().gun()));
    }

    private static Hostile nearestRaider(GameState s, Vector3f from) {
        return DroneEvasion.nearestRaider(s, from, Double.MAX_VALUE);
    }

    /**
     * Buys a contract for this system: patrols answer twice as fast for a few hours.
     *
     * @return false if the player cannot pay
     */
    public boolean buyContract(GameState s) {
        ThreatRules.Contract contract = ThreatRules.get().patrol().contract();
        if (s.credits < contract.credits()) return false;
        s.credits -= contract.credits();
        double now = s.playClock.seconds();
        double from = Math.max(now, contractUntil.getOrDefault(s.currentSystemId, now));
        contractUntil.put(s.currentSystemId, from + contract.hours() * 3600.0);
        StoryEvents.raise(s, StoryEvent.PATROL_CONTRACT);
        return true;
    }
}
