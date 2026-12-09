package spaceinc.combat.threat;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.config.DefenceRules;
import spaceinc.config.FrontierRules;
import spaceinc.config.HostileRules;
import spaceinc.config.ThreatRules;
import spaceinc.game.Difficulty;
import spaceinc.game.GameState;

import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Decides when hostiles come. The core is calm at first; then lone scavengers are sighted
 * near the drones; then, once the ship is armed or enough time has passed, first contact.
 * After that, and from the start in frontier systems, an event every so often: a random
 * wait from the end of the last fight, never shorter than the system's least (which holds
 * for sightings too, and after jumping away and back), and picked by the tier's weights. Only
 * one event runs in a system at a time. Nothing comes while a station window is open, just
 * after a tow, or ever on the peaceful setting.
 */
public final class ThreatDirector {
    /** In a core system, the first event after arriving waits at least this long. */
    static final double ARRIVAL_SECONDS = 120.0;

    /** What the director has done so far; saved with the game. */
    public boolean firstContactDone;
    public double nextSightingAt;
    public double nextEncounterAt;
    /** Play time until which each system is left alone, after a tow out of it. */
    public final Map<String, Double> graceUntil = new HashMap<>();
    /** Raids announced and on their way, by system id. */
    public final Map<String, PendingRaid> pending = new HashMap<>();
    /** Tribute demanded and not yet answered, by system id. */
    public final Map<String, TributeDemand> demands = new HashMap<>();
    /** Play time until which a faction that was paid tribute leaves a system alone, by {@link #tributeKey}. */
    public final Map<String, Double> tributeUntil = new HashMap<>();
    /** Seconds until an ambush springs once the ship is out of warp, or below 0 for none; not saved. */
    double ambushIn = -1.0;
    /** Structures elsewhere calling for help, or null. */
    public DistressCall distress;
    /** Play time of the next distress call, at the soonest. */
    public double nextDistressAt;
    /** How often the player has jumped away from the adapting faction's ships, less what it has forgotten. */
    public double escapes;
    /** When hostiles last visited each system; saved with the game. */
    public final SystemVisits visits = new SystemVisits();
    /** What arriving in a system brought, to tell the player once the jump is done; not saved. */
    private String arrivalNews;
    /** True while hostiles were here last frame, so that the end of a fight is noticed; not saved. */
    private boolean fighting;
    /** The system the last fight was in, which a jump may have left behind; not saved. */
    private String fightSystem;
    private final HeatWarning heatWarning = new HeatWarning();

    public void update(GameState s, double dt) {
        forget(dt);
        boolean peaceful = s.settings.difficulty() == Difficulty.PEACEFUL;
        if (!peaceful) {
            DistressCalls.update(s, dt);
            heatWarning.update(s);
        }
        if (watchFight(s)) return;
        if (peaceful) {
            pending.clear();
            demands.clear();
            distress = null;
            ambushIn = -1.0;
            return;
        }
        if (countDownRaid(s, dt) || FrontierEvents.update(s, dt) || isBusy(s)) return;
        double now = s.playClock.seconds();
        if (graceUntil.getOrDefault(s.currentSystemId, 0.0) > now) return;
        if (isCore(s) && !firstContactDone) updateCalm(s, now);
        else if (now >= nextEncounterAt) startEvent(s);
    }

    /**
     * Notes whether a fight is on. When one ends, the next wave is timed afresh from then.
     *
     * @return true while hostiles are here, when nothing new may start
     */
    private boolean watchFight(GameState s) {
        boolean here = !s.combat.hostiles.isEmpty();
        if (here) fightSystem = s.currentSystemId;
        else if (fighting) endFight(s);
        fighting = here;
        return here;
    }

    /** A fight has ended, here or in the system just left: the next wave waits, and so does that system. */
    private void endFight(GameState s) {
        double now = s.playClock.seconds();
        nextEncounterAt = Math.max(nextEncounterAt, now + interval(s));
        visits.note(fightSystem != null ? fightSystem : s.currentSystemId, now);
    }

    /** Runs the countdown of a raid on this system. @return true while one is coming */
    private boolean countDownRaid(GameState s, double dt) {
        PendingRaid raid = pending.get(s.currentSystemId);
        if (raid == null) return false;
        raid.secondsLeft -= dt;
        if (raid.secondsLeft <= 0.0) {
            pending.remove(s.currentSystemId);
            ThreatEvents.launch(s, raid);
        }
        return true;
    }

    /** Sets the clock for a newly entered system: frontier systems come at the player quickly. */
    public void arrive(GameState s) {
        double now = s.playClock.seconds();
        HostileRules.Timing timing = HostileRules.get().timing();
        if (isCore(s)) nextEncounterAt = Math.max(nextEncounterAt, now + ARRIVAL_SECONDS);
        else nextEncounterAt = now + timing.frontierFirstMinutes() * 60.0;
        nextEncounterAt = Math.max(nextEncounterAt, visits.earliestNext(s));
        ambushIn = -1.0;
        if (DistressCalls.answer(s)) {
            arrivalNews = "YOU ANSWERED THE DISTRESS CALL: " + pending.get(s.currentSystemId).countdown();
            return;
        }
        FrontierRules.Ambush ambush = FrontierRules.get().ambush();
        boolean lawless = HostileSpawner.tier(s) >= ambush.fromTier() && s.settings.difficulty() != Difficulty.PEACEFUL;
        if (lawless && s.combat.random.nextDouble() < ambush.arrivalChance()) ambushIn = FrontierEvents.ARRIVAL_DELAY;
    }

    /** The key of {@link #tributeUntil} for a faction in a system. */
    public static String tributeKey(String systemId, String faction) {
        return systemId + "/" + faction;
    }

    /** True while tribute paid to this faction keeps it out of the current system. */
    boolean isPaidOff(GameState s, String faction) {
        return isPaidOff(s.currentSystemId, faction, s.playClock.seconds());
    }

    /** True while tribute paid to this faction keeps it out of a system at this play time. */
    boolean isPaidOff(String systemId, String faction, double now) {
        return tributeUntil.getOrDefault(tributeKey(systemId, faction), 0.0) > now;
    }

    /** What arriving brought, once; null if nothing. */
    public String takeArrivalNews() {
        String news = arrivalNews;
        arrivalNews = null;
        return news;
    }

    /**
     * The player is jumping out: if ships of the adapting faction were after them, it counts
     * an escape.
     */
    public void noteDeparture(GameState s) {
        String adapting = DefenceRules.get().adaptive().faction();
        boolean chased = s.combat.hostiles.all().stream()
            .anyMatch(h -> h.isThreat() && h.faction.key().equals(adapting));
        if (!chased) return;
        DefenceRules.Adaptive adaptive = DefenceRules.get().adaptive();
        int before = adaptive.interceptors(escapes);
        escapes += 1.0;
        int after = adaptive.interceptors(escapes);
        if (after > before) arrivalNews = adaptingText(adaptive.faction(), after);
        spaceinc.story.Foreman.escaped(s);
    }

    /** The news that the adapting faction now brings this many extra interceptors. */
    static String adaptingText(String factionKey, int interceptors) {
        String name = HostileRules.get().faction(factionKey).name();
        return name + " ADAPTING: +" + interceptors + (interceptors == 1 ? " INTERCEPTOR" : " INTERCEPTORS");
    }

    /** The adapting faction forgets escapes over time. */
    private void forget(double dt) {
        escapes = Math.max(0.0, escapes - DefenceRules.get().adaptive().decayPerHour() * dt / 3600.0);
    }

    /** The extra interceptors a faction's squads bring for the player's escapes. */
    public int extraInterceptors(HostileRules.Faction faction) {
        DefenceRules.Adaptive adaptive = DefenceRules.get().adaptive();
        return faction.key().equals(adaptive.faction()) ? adaptive.interceptors(escapes) : 0;
    }

    /** Leaves a system alone for a while after the player is towed out of it, calling off any raid on it. */
    public void grantGrace(String systemId, double now) {
        graceUntil.put(systemId, now + HostileRules.get().timing().graceMinutes() * 60.0);
        pending.remove(systemId);
        demands.remove(systemId);
    }

    /** The core before first contact: calm, then sightings, then first contact. */
    private void updateCalm(GameState s, double now) {
        HostileRules.Calm calm = HostileRules.get().timing().calm();
        double minutes = now / 60.0 / s.settings.difficulty().calm;
        if (minutes < calm.calmMinutes() || now < nextEncounterAt) return;
        boolean armedAndWarned = isArmed(s) && minutes >= calm.sightingsEnd();
        if (armedAndWarned || minutes >= calm.firstContactMinutes()) {
            firstContact(s);
        } else if (now >= nextSightingAt) {
            ThreatEvents.sighting(s);
            visits.note(s.currentSystemId, now);
            nextSightingAt = now + calm.sightingEvery() * 60.0 * s.settings.difficulty().calm;
            nextEncounterAt = now + waitHere(s).leastMinutes() * 60.0;
        }
    }

    /** Picks and starts the tier's next event, and sets when the one after may come. */
    private void startEvent(GameState s) {
        ThreatRules.TierThreat tier = ThreatRules.get().tier(HostileSpawner.tier(s));
        ThreatEvents.start(s, ThreatEvents.pick(tier.events(), s.combat.random));
        visits.note(s.currentSystemId, s.playClock.seconds());
        nextEncounterAt = s.playClock.seconds() + interval(s);
    }

    /** Seconds until the next event: anywhere between the system's shortest and longest wait, at random. */
    static double interval(GameState s) {
        HostileRules.Wait wait = waitHere(s);
        double least = wait.leastMinutes();
        return (least + (wait.mostMinutes() - least) * s.combat.random.nextDouble()) * 60.0;
    }

    /** The wait between hostile visits here: the system's own, or its tier's. */
    static HostileRules.Wait waitHere(GameState s) {
        return HostileRules.get().timing().waitIn(s.currentSystemId, HostileSpawner.tier(s));
    }

    /** What the HUD says about the danger here. */
    public String outlook(GameState s) {
        int count = s.combat.hostiles.all().size();
        if (count > 0) return count + (count == 1 ? " HOSTILE" : " HOSTILES") + " IN SYSTEM";
        PendingRaid raid = pending.get(s.currentSystemId);
        if (raid != null) return raid.countdown();
        TributeDemand demand = demands.get(s.currentSystemId);
        if (demand != null) return demand.text();
        if (distress != null) return distress.text(s);
        if (s.settings.difficulty() == Difficulty.PEACEFUL) return "PEACEFUL";
        if (!isCore(s) || firstContactDone) return active(s);
        double calmMinutes = HostileRules.get().timing().calm().calmMinutes() * s.settings.difficulty().calm;
        double left = calmMinutes - s.playClock.minutes();
        if (left > 0.0) return String.format("SECTOR CALM (%d MIN)", (long) Math.ceil(left));
        return "SCAVENGERS SIGHTED";
    }

    /** Who is about: the scavengers alone, or how many factions. */
    static String active(GameState s) {
        int factions = HostileRules.get().factionsIn(HostileSpawner.tier(s)).size();
        return factions <= 1 ? "SCAVENGERS ACTIVE" : factions + " FACTIONS ACTIVE";
    }

    /** Two skiffs come for the drones, with a reminder of how to fight. */
    void firstContact(GameState s) {
        firstContactDone = true;
        visits.note(s.currentSystemId, s.playClock.seconds());
        nextEncounterAt = s.playClock.seconds() + interval(s);
        Vector3f target = ThreatEvents.target(s);
        HostileSpawner.Party party = new HostileSpawner.Party(HostileRules.get().firstFaction(),
            List.of(HostileSpawner.SKIFF, HostileSpawner.SKIFF), Hostile.Mode.RAID, 0.0);
        HostileSpawner.Approach approach = HostileSpawner.approach(s, target);
        HostileSpawner.inbound(s, party, approach, target);
        s.setStatus("FIRST CONTACT: 2 SCAVENGER SKIFFS INBOUND " + approach.text());
    }

    /**
     * A squad of this faction comes straight for the ship, whatever tribute or withdrawal holds, as the
     * Void does after Rewrite when the Choir is harmed.
     *
     * @return what the status line says
     */
    public String avenge(GameState s, String factionKey) {
        HostileRules.Faction faction = HostileRules.get().faction(factionKey);
        double budget = EncounterBudget.budget(s);
        HostileSpawner.Party party = new HostileSpawner.Party(faction, ThreatEvents.squad(s, budget, faction), Hostile.Mode.RAID, budget);
        HostileSpawner.Approach approach = HostileSpawner.approach(s, s.ship.position);
        int came = HostileSpawner.inbound(s, party, approach, s.ship.position).size();
        return faction.name() + ": " + came + (came == 1 ? " SHIP" : " SHIPS") + " INBOUND " + approach.text();
    }

    /** For testing: a raid of the full budget arrives at once. */
    public void raid(GameState s) {
        double angle = s.combat.random.nextDouble() * Math.PI * 2.0;
        ThreatEvents.launch(s, new PendingRaid(0.0, EncounterBudget.budget(s), angle));
    }

    public static boolean isCore(GameState s) {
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
