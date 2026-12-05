package spaceinc.discovery;

import spaceinc.config.DiscoveryRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import java.util.Map;

/**
 * Discoveries in a game: the sites and what the player knows of them, the survey scan, the ship's
 * salvage job and the Archive.
 */
public final class Discoveries {
    public final DiscoveryRules rules;
    public final Sites sites;
    public final Archive archive;
    public final SurveyScan scan = new SurveyScan();
    public final SiteSalvage salvage = new SiteSalvage();
    /** True once LEDGER has remarked on a survey scanner being fitted. */
    private boolean scannerNoted;

    /** What a save keeps. */
    public record Saved(Map<String, Site.Saved> sites, Archive.Saved archive, boolean scannerNoted) {
        public static final Saved NONE = new Saved(Map.of(), Archive.Saved.NONE, false);
    }

    public Discoveries() {
        this(DiscoveryRules.get());
    }

    public Discoveries(DiscoveryRules rules) {
        this.rules = rules;
        this.sites = new Sites(rules);
        this.archive = new Archive(rules.archive());
    }

    public Saved saved() {
        return new Saved(sites.saved(), archive.saved(), scannerNoted);
    }

    /** Back to what a save kept; an older save has no discoveries yet. The load's jump then shows signals. */
    public void restore(GameState s, Saved saved) {
        sites.restore(saved.sites());
        archive.restore(saved.archive());
        scannerNoted = saved.scannerNoted();
        scan.update(s, this, false, 0.0);
        salvage.cancel();
    }

    /** The shown site here nearest along the ray, as a target, or null. */
    public spaceinc.game.TargetInfo pick(GameState s, org.joml.Vector3f rayOrigin, org.joml.Vector3f rayDir) {
        Site site = sites.pick(s, rayOrigin, rayDir);
        return site == null ? null : site.toTarget(s.starSystem, rules);
    }

    /** The ship arrived in a system. */
    public void arrive(GameState s) {
        salvage.cancel();
        sites.arrive(s);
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
