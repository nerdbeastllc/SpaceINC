package spaceinc.combat.threat;

import spaceinc.audio.CombatSounds;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.config.FrontierRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEffects;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The events of the outer tiers: an ambush that drops a squad close round the ship, a
 * faction demanding tribute on pain of a raid, and a patrol that roams the system and
 * fights whatever comes near.
 */
public final class FrontierEvents {
    /** From this tier an ambush brings a ship that scrambles the drives. */
    static final int TACKLE_TIER = 4;
    /** Seconds after arriving by jump before an ambush springs. */
    static final double ARRIVAL_DELAY = 4.0;
    /** A patrol is bought with this share of the encounter budget. */
    static final double PATROL_SHARE = 0.7;

    private FrontierEvents() {}

    /**
     * Runs an ambush that is waiting to spring, or a tribute demand's countdown.
     *
     * @return true while either is under way, when no other event may start
     */
    static boolean update(GameState s, double dt) {
        ThreatDirector threat = s.combat.threat;
        if (threat.ambushIn >= 0.0) {
            if (!s.ship.isWarping()) countDownAmbush(s, dt);
            return true;
        }
        TributeDemand demand = threat.demands.get(s.currentSystemId);
        if (demand == null) return false;
        demand.secondsLeft -= dt;
        if (demand.secondsLeft <= 0.0) refused(s, demand);
        return true;
    }

    private static void countDownAmbush(GameState s, double dt) {
        ThreatDirector threat = s.combat.threat;
        threat.ambushIn -= dt;
        if (threat.ambushIn > 0.0) return;
        threat.ambushIn = -1.0;
        spring(s);
    }

    /** An ambush: at once, or as soon as the ship drops out of warp. */
    static void ambush(GameState s) {
        if (s.ship.isWarping()) s.combat.threat.ambushIn = 0.0;
        else spring(s);
    }

    /** A squad drops in close round the ship. @return the ships that came */
    static List<Hostile> spring(GameState s) {
        HostileRules.Faction faction = ThreatEvents.faction(s);
        if (faction == null) return List.of();
        FrontierRules.Ambush rules = FrontierRules.get().ambush();
        double budget = EncounterBudget.budget(s);
        List<String> hulls = new ArrayList<>(ThreatEvents.squad(s, budget, faction));
        if (HostileSpawner.tier(s) >= TACKLE_TIER) addTackler(faction, hulls);
        double km = rules.nearKm() + s.combat.random.nextDouble() * (rules.farKm() - rules.nearKm());
        Vector3f at = HostileSpawner.pointAround(s, s.ship.position, km);
        HostileSpawner.Party party = new HostileSpawner.Party(faction, hulls, Hostile.Mode.RAID, budget);
        List<Hostile> came = HostileSpawner.arriveAt(s, party, at);
        s.setStatus(String.format("AMBUSH: %d %s SHIPS DROPPED IN %.0f KM AWAY", came.size(), faction.name(), km));
        if (!came.isEmpty()) StoryEvents.raise(s, StoryEvent.HOSTILES_INBOUND, StoryEvent.AMBUSH);
        return came;
    }

    /** Adds a ship that scrambles drives: one of the faction's own, or else any there is. */
    static void addTackler(HostileRules.Faction faction, List<String> hulls) {
        HostileRules rules = HostileRules.get();
        List<String> keys = new ArrayList<>(faction.hulls());
        keys.addAll(rules.hulls().keySet());
        keys.stream().filter(key -> rules.hull(key).role() == HostileRules.Role.TACKLER)
            .findFirst().ifPresent(hulls::add);
    }

    /** A faction that takes tribute demands it here; with none about, a raid comes instead. */
    static void demandTribute(GameState s) {
        HostileRules.Faction faction = tributeTaker(s);
        if (faction == null) {
            ThreatEvents.announceRaid(s);
            return;
        }
        FrontierRules.Tribute rules = FrontierRules.get().tribute();
        int asked = (int) Math.max(rules.least(), Math.round(s.credits * rules.share()));
        int amount = (int) Math.round(asked * StoryEffects.tributeShare(s.story.reputation));
        TributeDemand demand = new TributeDemand(faction.key(), amount, rules.answerSeconds());
        s.combat.threat.demands.put(s.currentSystemId, demand);
        s.setStatus(demand.text());
        CombatSounds.alarm(s);
        StoryEvents.raise(s, StoryEvent.TRIBUTE_DEMANDED, faction.key());
    }

    /** The first faction flying this tier that takes tribute and has not been paid off here, or null. */
    static HostileRules.Faction tributeTaker(GameState s) {
        return HostileRules.get().factionsIn(HostileSpawner.tier(s)).stream()
            .filter(f -> f.tribute() && !s.combat.threat.isPaidOff(s, f.key()))
            .findFirst().orElse(null);
    }

    /** Pays the tribute demanded here, if there is one and the credits to pay it. @return true if paid */
    public static boolean pay(GameState s) {
        ThreatDirector threat = s.combat.threat;
        TributeDemand demand = threat.demands.get(s.currentSystemId);
        if (demand == null) {
            s.setStatus("NO TRIBUTE IS DEMANDED HERE");
            return false;
        }
        if (s.credits < demand.amount) {
            s.setStatus("NOT ENOUGH CREDITS FOR THE TRIBUTE: " + demand.amount + " CR");
            return false;
        }
        s.credits -= demand.amount;
        threat.demands.remove(s.currentSystemId);
        double minutes = FrontierRules.get().tribute().quietMinutes();
        threat.tributeUntil.put(ThreatDirector.tributeKey(s.currentSystemId, demand.faction),
            s.playClock.seconds() + minutes * 60.0);
        String name = HostileRules.get().faction(demand.faction).name();
        s.setStatus(String.format("TRIBUTE PAID: %s LEAVE THIS SYSTEM ALONE FOR %.0f MIN", name, minutes));
        StoryEvents.raise(s, StoryEvent.TRIBUTE_PAID, demand.faction);
        return true;
    }

    /** The demand went unanswered: the faction raids at once. */
    static void refused(GameState s, TributeDemand demand) {
        s.combat.threat.demands.remove(s.currentSystemId);
        PendingRaid raid = new PendingRaid(0.0, EncounterBudget.budget(s), ThreatEvents.raidAngle(s), demand.faction);
        ThreatEvents.launch(s, raid);
        s.setStatus("TRIBUTE REFUSED: " + s.statusMsg);
        StoryEvents.raise(s, StoryEvent.TRIBUTE_REFUSED, demand.faction);
    }

    /** A squad roams the system for a while, round the drones, fighting what comes near. */
    static List<Hostile> patrol(GameState s) {
        HostileRules.Faction faction = ThreatEvents.faction(s);
        if (faction == null) return List.of();
        double budget = EncounterBudget.budget(s) * PATROL_SHARE;
        Vector3f home = new Vector3f(ThreatEvents.target(s));
        HostileSpawner.Party party = new HostileSpawner.Party(faction, ThreatEvents.squad(s, budget, faction),
            Hostile.Mode.ROAM, 0.0);
        HostileSpawner.Approach approach = HostileSpawner.approach(s, home);
        List<Hostile> came = HostileSpawner.inbound(s, party, approach, home);
        for (Hostile h : came) h.home = new Vector3f(home);
        s.setStatus(faction.name() + " PATROL: " + came.size() + " SHIPS INBOUND " + approach.text() + ". KEEP CLEAR");
        if (!came.isEmpty()) StoryEvents.raise(s, StoryEvent.HOSTILES_INBOUND, StoryEvent.PATROL);
        return came;
    }
}
