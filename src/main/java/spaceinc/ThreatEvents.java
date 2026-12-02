package spaceinc;

import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Starts the hostile events the threat director picks: a sighting, harassment of the
 * drones, or a raid announced with a countdown and then launched.
 */
final class ThreatEvents {
    private ThreatEvents() {}

    /** Picks an event for the tier by its weights. */
    static ThreatEvent pick(Map<ThreatEvent, Double> weights, Random random) {
        double total = weights.values().stream().mapToDouble(Double::doubleValue).sum();
        double roll = random.nextDouble() * total;
        ThreatEvent last = ThreatEvent.HARASSMENT;
        for (ThreatEvent event : ThreatEvent.values()) {
            double weight = weights.getOrDefault(event, 0.0);
            if (weight <= 0.0) continue;
            last = event;
            if (roll < weight) return event;
            roll -= weight;
        }
        return last;
    }

    static void start(GameState s, ThreatEvent event) {
        switch (event) {
            case SIGHTING -> sighting(s);
            case HARASSMENT -> harass(s);
            case RAID -> announceRaid(s);
        }
    }

    /** A lone skiff looks the drones over and leaves. */
    static void sighting(GameState s) {
        Drone drone = HostileBrain.nearestDrone(s, s.ship.position);
        if (drone == null) return;
        HostileSpawner.arrive(s, List.of(HostileSpawner.SKIFF), Hostile.Mode.SIGHTING, drone.position);
        String near = drone.targetName != null ? drone.targetName : TargetInfo.droneName(drone);
        s.setStatus("SCAVENGER SIGHTED NEAR " + near + ". THEY PREY ON UNGUARDED DRONES");
    }

    /** A small squad slips in after the drones, with no warning. */
    static void harass(GameState s) {
        double budget = EncounterBudget.budget(s) * EncounterBudget.HARASSMENT_SHARE;
        HostileSpawner.arrive(s, squad(s, budget), Hostile.Mode.RAID, target(s));
    }

    /** Announces a raid on this system, with a bearing to come from. */
    static void announceRaid(GameState s) {
        double angle = s.combat.random.nextDouble() * Math.PI * 2.0;
        double warning = ThreatRules.get().pacing().raidWarningSeconds();
        PendingRaid raid = new PendingRaid(warning, EncounterBudget.budget(s), angle);
        s.combat.threat.pending.put(s.currentSystemId, raid);
        boolean structures = StructureDefense.nearestWorking(s, s.ship.position) != null;
        s.setStatus(raid.countdown() + (structures ? " - DEFEND YOUR STRUCTURES" : " - DEFEND YOUR DRONES"));
    }

    /** The raid's squad arrives from its bearing. */
    static void launch(GameState s, PendingRaid raid) {
        Vector3f target = raidTarget(s);
        Vector3f from = new Vector3f((float) Math.cos(raid.angle), 0f, (float) Math.sin(raid.angle))
            .mul(HostileSpawner.ARRIVAL_DISTANCE).add(target);
        int came = HostileSpawner.arriveAt(s, squad(s, raid.budget), Hostile.Mode.RAID, from).size();
        s.setStatus(HostileRules.get().faction() + " RAID: " + came + (came == 1 ? " SHIP" : " SHIPS") + " ARRIVING");
    }

    static List<String> squad(GameState s, double budget) {
        HostileRules.AiProfile profile = HostileRules.get().profile(HostileSpawner.tier(s));
        return EncounterBudget.squad(budget, profile.squad(), s.combat.random);
    }

    /** Where a raid heads: the player's working structure nearest the ship, else as {@link #target}. */
    static Vector3f raidTarget(GameState s) {
        PlayerStructure structure = StructureDefense.nearestWorking(s, s.ship.position);
        return structure != null ? structure.position : target(s);
    }

    /** Where hostiles head: the nearest drone to the ship, or the ship. */
    static Vector3f target(GameState s) {
        Drone drone = HostileBrain.nearestDrone(s, s.ship.position);
        return drone != null ? drone.position : s.ship.position;
    }
}
