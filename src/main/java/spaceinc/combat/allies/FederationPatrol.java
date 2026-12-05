package spaceinc.combat.allies;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.combat.threat.ThreatDirector;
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
 * in that system for a few hours. Cutters are allied ships (config/allies.yaml), which raiders
 * can shoot down. Patrols are not saved; contracts are.
 */
public final class FederationPatrol {
    static final String FEDERATION = "FEDERATION";

    private final List<AlliedShip> ships = new ArrayList<>();
    /** Seconds until the patrol arrives, or negative when none has been called. */
    private double arrivesIn = -1.0;
    /** Play time until which each system's contract runs, by system id. */
    public final Map<String, Double> contractUntil = new HashMap<>();

    public List<AlliedShip> ships() {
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
        for (AlliedShip ship : List.copyOf(ships)) fly(s, ship, dt);
        AlliedFlight.removeLost(s, ships);
        ships.removeIf(ship -> AlliedFlight.isGone(s, ship));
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
        Vector3f centre = HostileSpawner.arrivalPoint(s, s.ship.position);
        ships.addAll(AlliedFlight.arrive(FEDERATION, AlliedShip.Role.PATROL, ThreatRules.get().patrol().response().ships(), centre));
        s.setStatus("FEDERATION PATROL ARRIVED: " + ships.size() + " CUTTERS");
    }

    private static void fly(GameState s, AlliedShip ship, float dt) {
        if (ship.leaving || !AlliedFlight.fightNearest(s, ship, ship.position, Double.MAX_VALUE, dt)) AlliedFlight.leave(s, ship, dt);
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
