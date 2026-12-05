package spaceinc.discovery;

import spaceinc.config.BodyRules;
import spaceinc.config.DiscoveryRules;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import java.util.List;
import java.util.Map;

/**
 * Discoveries in a game: the sites and what the player knows of them, the survey scan, the ship's
 * salvage job and the Archive.
 */
public final class Discoveries {
    public final DiscoveryRules rules;
    public final Sites sites;
    public final Archive archive;
    public final BodySurveys surveys;
    public final SurveyScan scan = new SurveyScan();
    public final SiteSalvage salvage = new SiteSalvage();
    /** True once LEDGER has remarked on a survey scanner being fitted. */
    private boolean scannerNoted;

    /** What a save keeps. */
    public record Saved(Map<String, Site.Saved> sites, Archive.Saved archive, boolean scannerNoted, List<String> surveyed) {
        public static final Saved NONE = new Saved(Map.of(), Archive.Saved.NONE, false, List.of());
    }

    public Discoveries() {
        this(DiscoveryRules.get(), BodyRules.get());
    }

    public Discoveries(DiscoveryRules rules, BodyRules bodies) {
        this.rules = rules;
        this.sites = new Sites(rules);
        this.archive = new Archive(rules.archive());
        this.surveys = new BodySurveys(bodies);
    }

    public Saved saved() {
        return new Saved(sites.saved(), archive.saved(), scannerNoted, surveys.saved());
    }

    /** Back to what a save kept; an older save has no discoveries yet. The load's jump then shows signals. */
    public void restore(GameState s, Saved saved) {
        sites.restore(saved.sites());
        archive.restore(saved.archive());
        scannerNoted = saved.scannerNoted();
        surveys.restore(saved.surveyed());
        scan.update(s, this, false, 0.0);
        salvage.cancel();
    }

    /** The shown site here nearest along the ray, as a target, or null. */
    public spaceinc.game.TargetInfo pick(GameState s, org.joml.Vector3f rayOrigin, org.joml.Vector3f rayDir) {
        Site site = sites.pick(s, rayOrigin, rayDir);
        return site == null ? null : site.toTarget(s.starSystem, rules);
    }

    /** Systems with signals to identify or bodies to survey, and how many of each, together. */
    public Map<String, Integer> toSurvey(List<String> systems) {
        Map<String, Integer> counts = new java.util.LinkedHashMap<>(sites.unidentified(systems));
        for (String systemId : systems) {
            int bodies = surveys.unsurveyedIn(systemId);
            if (bodies > 0) counts.merge(systemId, bodies, Integer::sum);
        }
        return counts;
    }

    /** The ship arrived in a system. */
    public void arrive(GameState s) {
        salvage.cancel();
        sites.arrive(s);
        surveys.apply(s);
    }

    /** Each frame of play. */
    public void update(GameState s, boolean scanKey, double dt) {
        scan.update(s, this, scanKey, dt);
        salvage.update(s, this, dt);
        archive.deliver(s);
        if (!scannerNoted && SurveyScan.range(s, rules) > rules.scan().range()) {
            scannerNoted = true;
            StoryEvents.raise(s, StoryEvent.SCANNER_FITTED);
        }
    }

    /** A scan identified a site; an anomaly is read there and then. */
    void found(GameState s, Site site) {
        site.state = Site.State.FOUND;
        s.setStatus("SIGNAL IDENTIFIED: " + site.def.name() + " (" + site.def.kind().label() + ")");
        StoryEvents.raise(s, StoryEvent.SITE_FOUND, site.def.kind().name());
        if (!site.def.kind().salvageable()) salvaged(s, site, "");
    }

    /** A survey of a planet or moon completed: the Bureau pays for the data, and it may hide an ore or a site. */
    void surveyed(GameState s, spaceinc.world.Bodies.Body body) {
        String systemId = s.currentSystemId;
        MineralRegistry.OreType ore = surveys.survey(systemId, body);
        BodyRules.Profile profile = surveys.profile(systemId, body);
        int pay = surveys.rules.survey().payFor(profile.habitability());
        s.credits += pay;
        s.setStatus(String.format("SURVEYED %s: %s · +%,d CR%s", body.name(), profile.habitability(), pay,
            ore == null ? "" : " · NEW DEPOSIT: " + ore.displayName));
        if (s.selectedTarget != null && body.name().equals(s.selectedTarget.name)) s.selectedTarget = describe(s, body);
        StoryEvents.raise(s, StoryEvent.BODY_SURVEYED, profile.habitability().name());
        if (ore != null) StoryEvents.raise(s, StoryEvent.HIDDEN_DEPOSIT, ore.key);
        if (sites.revealOn(systemId, body.name()) > 0) StoryEvents.raise(s, StoryEvent.SURFACE_SIGNAL, systemId);
    }

    private static spaceinc.game.TargetInfo describe(GameState s, spaceinc.world.Bodies.Body body) {
        return body.planet() != null ? s.starSystem.describe(body.planet()) : s.starSystem.describe(body.moon());
    }

    /** The ship took what was there: credits, the Archive entry, and items already in the hold. */
    void salvaged(GameState s, Site site, String items) {
        site.state = Site.State.SALVAGED;
        int credits = site.def.loot().credits();
        s.credits += credits;
        String verb = site.def.kind().salvageable() ? "SALVAGED " : "READINGS TAKEN: ";
        s.setStatus(String.format("%s%s: +%,d CR%s", verb, site.def.name(), credits, items));
        StoryEvents.raise(s, StoryEvent.SITE_SALVAGED, site.def.kind().name());
        if (site.def.entry() != null) archive.unlock(s, site.def.entry());
    }
}
