package spaceinc.discovery;

import spaceinc.config.DiscoveryRules;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneController;
import spaceinc.game.GameState;
import spaceinc.render.RayPick;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every hand-placed site in the galaxy, and what the player knows of each. */
public final class Sites {
    static final String DATA_CORE = "DATA_CORE";

    private final DiscoveryRules rules;
    private final Map<String, Site> byId = new LinkedHashMap<>();

    Sites(DiscoveryRules rules) {
        this.rules = rules;
        for (DiscoveryRules.Site def : rules.sites()) byId.put(def.id(), new Site(def));
    }

    public Collection<Site> all() {
        return byId.values();
    }

    public Site site(String id) {
        return byId.get(id);
    }

    /** The sites in a system the player can see: signals and identified sites. */
    public List<Site> shownIn(String systemId) {
        List<Site> shown = new ArrayList<>();
        for (Site site : byId.values()) {
            if (site.def.systemId().equals(systemId) && site.state != Site.State.HIDDEN) shown.add(site);
        }
        return shown;
    }

    /** Of these systems, those with sites not yet identified, and how many each has. */
    public Map<String, Integer> unidentified(List<String> systems) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Site site : byId.values()) {
            if (waitsForScan(site) && systems.contains(site.def.systemId())) counts.merge(site.def.systemId(), 1, Integer::sum);
        }
        return counts;
    }

    /** Not identified yet, and not a surface site still waiting for its body's survey. */
    private static boolean waitsForScan(Site site) {
        return !site.isKnown() && !(site.def.body() != null && site.state == Site.State.HIDDEN);
    }

    /** True if a site somewhere still has a data core to salvage. */
    public boolean holdsDataCore() {
        return byId.values().stream()
            .anyMatch(site -> site.state != Site.State.SALVAGED && site.def.loot().items().containsKey(DATA_CORE));
    }

    Map<String, Site.Saved> saved() {
        Map<String, Site.Saved> saved = new LinkedHashMap<>();
        byId.forEach((id, site) -> saved.put(id, site.saved()));
        return saved;
    }

    void restore(Map<String, Site.Saved> saved) {
        for (Site site : byId.values()) {
            Site.Saved kept = saved.get(site.def.id());
            if (kept != null) site.restore(kept);
            else site.restore(new Site(site.def).saved());
        }
    }

    /**
     * The ship is in a system: its hidden sites show as signals.
     *
     * @return how many became signals
     */
    int reveal(String systemId) {
        return revealWhere(site -> site.def.systemId().equals(systemId) && site.def.body() == null);
    }

    /** A survey of a body: the hidden sites on it become signals. @return how many */
    int revealOn(String systemId, String body) {
        return revealWhere(site -> site.def.systemId().equals(systemId) && body.equals(site.def.body()));
    }

    /** The hidden sites that match become signals. @return how many */
    private int revealWhere(java.util.function.Predicate<Site> matches) {
        int revealed = 0;
        for (Site site : byId.values()) {
            if (site.state == Site.State.HIDDEN && matches.test(site)) {
                site.state = Site.State.SIGNAL;
                revealed++;
            }
        }
        return revealed;
    }

    /** Arrival in a system: LEDGER mentions any new signals. */
    void arrive(GameState s) {
        if (reveal(s.currentSystemId) > 0) StoryEvents.raise(s, StoryEvent.SIGNAL_DETECTED, s.currentSystemId);
    }

    /** The nearest signal here whose true spot is within range of the ship, or null. */
    Site nearestSignal(GameState s, double range) {
        Site best = null;
        double bestDistance = range;
        for (Site site : shownIn(s.currentSystemId)) {
            double d = site.position(s.starSystem).distance(s.ship.position);
            if (site.isSignal() && d <= bestDistance) {
                best = site;
                bestDistance = d;
            }
        }
        return best;
    }

    /** The nearest shown site here that the ray passes through, or null. */
    public Site pick(GameState s, Vector3f rayOrigin, Vector3f rayDir) {
        Site best = null;
        float bestT = Float.MAX_VALUE;
        for (Site site : shownIn(s.currentSystemId)) {
            Vector3f at = site.isKnown() ? site.position(s.starSystem) : site.signalCentre(s.starSystem, rules.signal().offset());
            float radius = site.isKnown() ? site.radius() : (float) rules.signal().radius();
            float t = RayPick.distanceAlong(at, radius, rayOrigin, rayDir);
            if (t < bestT) {
                bestT = t;
                best = site;
            }
        }
        return best;
    }

    /**
     * Links a drone stripping a site back to it, as after a jump or a load.
     *
     * @return true if the drone was stripping a site
     */
    public boolean relink(GameState s, Drone d) {
        Site site = stripped(d);
        if (site == null) return false;
        if (site.stripLeft <= 0) {
            DroneController.stopMining(d);
            return true;
        }
        Vector3f spot = new Vector3f();
        d.targetRadius = site.radius();
        d.targetDeposits = site.deposits(rules.stripPurity());
        d.targetPosSupplier = () -> spot.set(site.position(s.starSystem));
        d.takeTargetUnit = site::takeUnit;
        d.lastTargetPos.set(site.position(s.starSystem));
        return true;
    }

    private Site stripped(Drone d) {
        if (d.targetName == null) return null;
        for (Site site : byId.values()) {
            if (isStrippedBy(site, d)) return site;
        }
        return null;
    }

    private static boolean isStrippedBy(Site site, Drone d) {
        return site.def.systemId().equals(d.systemId) && site.def.kind().strippable() && site.def.name().equals(d.targetName);
    }
}
