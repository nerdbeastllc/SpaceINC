package spaceinc;

import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Decides when hostiles come. The core is calm at first; then lone scavengers are sighted
 * near the drones; then, once the ship is armed or enough time has passed, first contact;
 * after that a raid every few minutes. Frontier systems skip the calm. Nothing comes while
 * hostiles are already here, while a station window is open, or just after a tow.
 */
final class ThreatDirector {
    /** In a core system, the first raid after arriving waits at least this long. */
    static final double ARRIVAL_SECONDS = 120.0;

    /** What the director has done so far; saved with the game. */
    boolean firstContactDone;
    double nextSightingAt;
    double nextEncounterAt;
    /** Play time until which each system is left alone, after a tow out of it. */
    final Map<String, Double> graceUntil = new HashMap<>();

    void update(GameState s) {
        if (!s.combat.hostiles.isEmpty() || isBusy(s)) return;
        double now = s.playClock.seconds();
        if (graceUntil.getOrDefault(s.currentSystemId, 0.0) > now) return;
        if (isCore(s)) updateCore(s, now);
        else if (now >= nextEncounterAt) raid(s);
    }

    /** Sets the clock for a newly entered system: frontier systems come at the player quickly. */
    void arrive(GameState s) {
        double now = s.playClock.seconds();
        HostileRules.Timing timing = HostileRules.get().timing();
        if (isCore(s)) nextEncounterAt = Math.max(nextEncounterAt, now + ARRIVAL_SECONDS);
        else nextEncounterAt = now + timing.frontierFirstMinutes() * 60.0;
    }

    /** Leaves a system alone for a while after the player is towed out of it. */
    void grantGrace(String systemId, double now) {
        graceUntil.put(systemId, now + HostileRules.get().timing().graceMinutes() * 60.0);
    }

    private void updateCore(GameState s, double now) {
        HostileRules.Calm calm = HostileRules.get().timing().calm();
        double minutes = now / 60.0;
        if (minutes < calm.calmMinutes()) return;
        if (firstContactDone) {
            if (now >= nextEncounterAt) raid(s);
            return;
        }
        boolean armedAndWarned = isArmed(s) && minutes >= calm.sightingsEnd();
        if (armedAndWarned || minutes >= calm.firstContactMinutes()) {
            firstContact(s);
        } else if (now >= nextSightingAt) {
            sighting(s);
            nextSightingAt = now + calm.sightingEvery() * 60.0;
        }
    }

    /** What the HUD says about the danger here. */
    String outlook(GameState s) {
        int count = s.combat.hostiles.all().size();
        if (count > 0) return count + (count == 1 ? " HOSTILE" : " HOSTILES") + " IN SYSTEM";
        if (!isCore(s)) return "SCAVENGERS ACTIVE";
        double left = HostileRules.get().timing().calm().calmMinutes() - s.playClock.minutes();
        if (left > 0.0) return String.format("SECTOR CALM (%d MIN)", (long) Math.ceil(left));
        return firstContactDone ? "SCAVENGERS ACTIVE" : "SCAVENGERS SIGHTED";
    }

    /** A lone skiff looks the drones over and leaves. */
    void sighting(GameState s) {
        Drone drone = HostileBrain.nearestDrone(s, s.ship.position);
        if (drone == null) return;
        HostileSpawner.arrive(s, List.of(HostileSpawner.SKIFF), Hostile.Mode.SIGHTING, drone.position);
        String near = drone.targetName != null ? drone.targetName : TargetInfo.droneName(drone);
        s.setStatus("SCAVENGER SIGHTED NEAR " + near + ". THEY PREY ON UNGUARDED DRONES");
    }

    /** Two skiffs come for the drones, with a reminder of how to fight. */
    void firstContact(GameState s) {
        firstContactDone = true;
        nextEncounterAt = s.playClock.seconds() + encounterSeconds(s);
        HostileSpawner.arrive(s, List.of(HostileSpawner.SKIFF, HostileSpawner.SKIFF), Hostile.Mode.RAID, target(s));
        s.setStatus("FIRST CONTACT: 2 SCAVENGER SKIFFS INBOUND. [T] LOCK  [O] ORBIT  [G] WEAPONS");
    }

    /** A squad of the tier's size comes for the drones or the ship. */
    void raid(GameState s) {
        nextEncounterAt = s.playClock.seconds() + encounterSeconds(s);
        HostileRules rules = HostileRules.get();
        List<String> hulls = HostileSpawner.squad(rules, rules.profile(HostileSpawner.tier(s)), s.combat.random);
        int came = HostileSpawner.arrive(s, hulls, Hostile.Mode.RAID, target(s)).size();
        s.setStatus(rules.faction() + " INBOUND: " + came + (came == 1 ? " SHIP" : " SHIPS"));
    }

    private static double encounterSeconds(GameState s) {
        return HostileRules.get().timing().encounterMinutes(HostileSpawner.tier(s)) * 60.0;
    }

    /** Where a raid heads: the nearest drone to the ship, or the ship. */
    private static Vector3f target(GameState s) {
        Drone drone = HostileBrain.nearestDrone(s, s.ship.position);
        return drone != null ? drone.position : s.ship.position;
    }

    static boolean isCore(GameState s) {
        return HostileSpawner.tier(s) <= 1;
    }

    /** True with a weapon fitted, or a combat drone out. */
    static boolean isArmed(GameState s) {
        if (!s.combat.weapons.fitted().isEmpty()) return true;
        return s.deployedDrones.stream().anyMatch(d -> d.type.canCombat);
    }

    /** No new encounter starts while a station window is open. */
    static boolean isBusy(GameState s) {
        return s.stationHangarOpen || s.refineryOpen || s.factoryOpen || s.marketMode != null;
    }
}
