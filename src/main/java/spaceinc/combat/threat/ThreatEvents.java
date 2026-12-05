package spaceinc.combat.threat;

import spaceinc.audio.CombatSounds;
import spaceinc.combat.defence.StructureDefense;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrain;
import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.combat.hostiles.Outpost;
import spaceinc.config.HostileRules;
import spaceinc.config.ThreatRules;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.story.StoryEffects;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.PlayerStructure;

import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Starts the hostile events the threat director picks: a sighting, harassment of the
 * drones, or a raid announced with a countdown and then launched. Each comes from one of
 * the factions that fly the system's tier, other than those paid off there; the frontier's
 * own events are {@link FrontierEvents}.
 */
public final class ThreatEvents {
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
            case AMBUSH -> FrontierEvents.ambush(s);
            case TRIBUTE -> FrontierEvents.demandTribute(s);
            case PATROL -> FrontierEvents.patrol(s);
        }
    }

    /** One of the factions flying this tier that has not been paid off here, at random; null if none. */
    static HostileRules.Faction faction(GameState s) {
        List<HostileRules.Faction> here = HostileRules.get().factionsIn(HostileSpawner.tier(s)).stream()
            .filter(f -> !s.combat.threat.isPaidOff(s, f.key()) && !StoryEffects.leavesAlone(s, f.key())).toList();
        HostileRules.Faction favoured = spaceinc.directive.PostGame.favoured(s, here);
        if (favoured != null) return favoured;
        if (here.size() <= 1) return here.isEmpty() ? null : here.get(0);
        return here.get(s.combat.random.nextInt(here.size()));
    }

    /** A lone skiff comes in after the drones. */
    static void sighting(GameState s) {
        Drone drone = HostileBrain.nearestDrone(s, s.ship.position);
        if (drone == null || StoryEffects.leavesAlone(s, HostileRules.get().firstFaction().key())) return;
        HostileSpawner.Party party = new HostileSpawner.Party(HostileRules.get().firstFaction(),
            List.of(HostileSpawner.SKIFF), Hostile.Mode.RAID, 0.0);
        HostileSpawner.Approach approach = HostileSpawner.approach(s, drone.position);
        HostileSpawner.inbound(s, party, approach, drone.position);
        String near = drone.targetName != null ? drone.targetName : TargetInfo.droneName(drone);
        s.setStatus("SCAVENGER INBOUND " + approach.text() + " FOR YOUR DRONE AT " + near);
        StoryEvents.raise(s, StoryEvent.SCAVENGERS_SIGHTED, party.faction().key());
    }

    /** A small squad comes in after the drones. */
    static void harass(GameState s) {
        HostileRules.Faction faction = faction(s);
        if (faction == null) return;
        double budget = EncounterBudget.budget(s) * EncounterBudget.HARASSMENT_SHARE;
        HostileSpawner.Party party = new HostileSpawner.Party(faction, squad(s, budget, faction), Hostile.Mode.RAID, budget);
        Vector3f target = target(s);
        HostileSpawner.Approach approach = HostileSpawner.approach(s, target);
        int came = HostileSpawner.inbound(s, party, approach, target).size();
        s.setStatus(faction.name() + ": " + came + (came == 1 ? " SHIP" : " SHIPS") + " INBOUND " + approach.text());
        if (came > 0) StoryEvents.raise(s, StoryEvent.HOSTILES_INBOUND, StoryEvent.SQUAD);
    }

    /** Announces a raid on this system, with a bearing to come from. */
    static void announceRaid(GameState s) {
        HostileRules.Faction faction = faction(s);
        if (faction == null) return;
        double warning = ThreatRules.get().pacing().raidWarningSeconds();
        PendingRaid raid = new PendingRaid(warning, EncounterBudget.budget(s), raidAngle(s), faction.key());
        s.combat.threat.pending.put(s.currentSystemId, raid);
        boolean structures = StructureDefense.nearestWorking(s, s.ship.position) != null;
        s.setStatus(raid.countdown() + (structures ? " - DEFEND YOUR STRUCTURES" : " - DEFEND YOUR DRONES"));
        StoryEvents.raise(s, StoryEvent.RAID_INCOMING, faction.key());
        CombatSounds.alarm(s);
    }

    /**
     * A campaign calls a raid of one faction on the current system, warned this many seconds ahead.
     *
     * @return false if a raid is already coming here
     */
    public static boolean callRaid(GameState s, HostileRules.Faction faction, double warningSeconds) {
        if (s.combat.threat.pending.containsKey(s.currentSystemId)) return false;
        PendingRaid raid = new PendingRaid(warningSeconds, EncounterBudget.budget(s), raidAngle(s), faction.key());
        s.combat.threat.pending.put(s.currentSystemId, raid);
        s.setStatus(raid.countdown());
        StoryEvents.raise(s, StoryEvent.RAID_INCOMING, faction.key());
        CombatSounds.alarm(s);
        return true;
    }

    /** The raid's squad arrives from its bearing. */
    static void launch(GameState s, PendingRaid raid) {
        Vector3f target = raidTarget(s);
        HostileSpawner.Approach approach = new HostileSpawner.Approach(HostileSpawner.deepSpace(target, raid.angle), null);
        HostileRules.Faction faction = HostileRules.get().faction(raid.faction);
        HostileSpawner.Party party = new HostileSpawner.Party(faction, squad(s, raid.budget, faction), Hostile.Mode.RAID, raid.budget);
        int came = HostileSpawner.inbound(s, party, approach, target).size();
        s.setStatus(faction.name() + " RAID: " + came + (came == 1 ? " SHIP" : " SHIPS") + " INBOUND " + approach.text());
        if (came > 0) StoryEvents.raise(s, StoryEvent.HOSTILES_INBOUND, StoryEvent.RAID);
    }

    /** The bearing a raid comes from: that of the system's outpost, if there is one, else at random. */
    public static double raidAngle(GameState s) {
        Outpost outpost = s.combat.outposts.here(s);
        if (outpost == null) return s.combat.random.nextDouble() * Math.PI * 2.0;
        Vector3f target = raidTarget(s);
        return Math.atan2(outpost.position().z - target.z, outpost.position().x - target.x);
    }

    /** A squad of the first faction's hulls for this budget. */
    public static List<String> squad(GameState s, double budget) {
        return squad(s, budget, HostileRules.get().firstFaction());
    }

    /** A squad of the faction's hulls for this budget, as many as the tier allows. */
    public static List<String> squad(GameState s, double budget, HostileRules.Faction faction) {
        HostileRules.AiProfile profile = HostileRules.get().profile(HostileSpawner.tier(s));
        List<String> hulls = new java.util.ArrayList<>(EncounterBudget.squad(budget, profile.squad(), faction, s.combat.random));
        for (int i = s.combat.threat.extraInterceptors(faction); i > 0; i--) FrontierEvents.addTackler(faction, hulls);
        return hulls;
    }

    /** Where a raid heads: the player's working structure nearest the ship, else as {@link #target}. */
    public static Vector3f raidTarget(GameState s) {
        PlayerStructure structure = StructureDefense.nearestWorking(s, s.ship.position);
        return structure != null ? structure.position : target(s);
    }

    /** Where hostiles head: the nearest drone to the ship, or the ship. */
    static Vector3f target(GameState s) {
        Drone drone = HostileBrain.nearestDrone(s, s.ship.position);
        return drone != null ? drone.position : s.ship.position;
    }
}
