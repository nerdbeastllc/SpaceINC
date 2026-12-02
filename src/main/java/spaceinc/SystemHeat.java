package spaceinc;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * How busy the player has been in each system, from 0 to 100. Mining, factories and
 * deliveries raise it; finished structures hold it above a floor; kills and time bring it
 * down. The hotter a system, the bigger and more frequent its encounters.
 */
final class SystemHeat {
    static final double MAX = 100.0;

    private final Map<String, Double> heat = new HashMap<>();
    /** Play time until which each system's heat is held at its floor, after its outpost fell. */
    private final Map<String, Double> quietUntil = new HashMap<>();
    /** The play time of the last update. */
    private double now;

    double of(String systemId) {
        return heat.getOrDefault(systemId, 0.0);
    }

    Map<String, Double> all() {
        return Collections.unmodifiableMap(heat);
    }

    /** Puts back the heat of a loaded game. */
    void restore(Map<String, Double> saved) {
        heat.clear();
        saved.forEach((id, value) -> set(id, value));
    }

    void add(String systemId, double amount) {
        if (isQuiet(systemId)) return;
        set(systemId, of(systemId) + amount);
    }

    /** Holds a system at its floor until this play time. */
    void quiet(GameState s, String systemId, double until) {
        quietUntil.put(systemId, until);
        set(systemId, floor(s, systemId));
    }

    boolean isQuiet(String systemId) {
        return quietUntil.getOrDefault(systemId, 0.0) > now;
    }

    Map<String, Double> quietUntil() {
        return Collections.unmodifiableMap(quietUntil);
    }

    /** Puts back when each system's quiet ends, from a loaded game. */
    void restoreQuiet(Map<String, Double> saved) {
        quietUntil.clear();
        quietUntil.putAll(saved);
    }

    /** Takes heat off, as a kill does, but never below the floor the system's structures hold it at. */
    void cool(GameState s, String systemId, double amount) {
        set(systemId, Math.max(floor(s, systemId), of(systemId) - amount));
    }

    private void set(String systemId, double value) {
        heat.put(systemId, Math.max(0.0, Math.min(MAX, value)));
    }

    /** The heat a system's finished structures hold it at, at least. */
    static double floor(GameState s, String systemId) {
        ThreatRules.HeatRules rules = ThreatRules.get().heat();
        double floor = 0.0;
        for (PlayerStructure ps : s.playerStructures) {
            if (!ps.proto && ps.systemId.equals(systemId)) floor += rules.floorOf(ps.type);
        }
        return Math.min(rules.floorCap(), floor);
    }

    /** Every system is held at its floor; running factories warm theirs above it; then all cool toward it. */
    void update(GameState s, double dt) {
        now = s.playClock.seconds();
        Set<String> systems = new HashSet<>(heat.keySet());
        for (PlayerStructure ps : s.playerStructures) systems.add(ps.systemId);
        coolToward(s, systems, 0.0);
        warmFactories(s, dt);
        coolToward(s, systems, ThreatRules.get().heat().decayPerHour() / 3600.0 * dt);
    }

    private void coolToward(GameState s, Set<String> systems, double amount) {
        for (String id : systems) set(id, Math.max(floor(s, id), of(id) - amount));
    }

    private void warmFactories(GameState s, double dt) {
        double perSecond = ThreatRules.get().heat().gains().factoryPerMinute() / 60.0;
        if (perSecond <= 0.0) return;
        for (Map.Entry<String, FactoryGraph> entry : s.stationFactories.entrySet()) {
            String systemId = factorySystem(s, entry.getKey());
            if (systemId != null && isWorking(entry.getValue())) add(systemId, perSecond * dt);
        }
    }

    private static boolean isWorking(FactoryGraph graph) {
        return graph.running && graph.nodes.stream().anyMatch(n -> n.activeJob);
    }

    /** The system a factory is in: a structure's own, or this system for one of its stations. */
    static String factorySystem(GameState s, String factoryId) {
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.id.equals(factoryId)) return ps.systemId;
        }
        boolean stationHere = s.starSystem.marketStations.stream().anyMatch(st -> st.id.equals(factoryId));
        return stationHere ? s.currentSystemId : null;
    }
}
