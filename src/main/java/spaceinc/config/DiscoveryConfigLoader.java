package spaceinc.config;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads config/discoveries.yaml and config/archive.yaml, and rejects mistakes at startup. */
final class DiscoveryConfigLoader {
    private DiscoveryConfigLoader() {}

    static DiscoveryRules load(String sitesResource, String archiveResource) {
        DiscoveryRules.Archive archive = archive(YamlSection.fromResource(archiveResource));
        YamlSection root = YamlSection.fromResource(sitesResource);
        YamlSection signal = root.block("signal");
        YamlSection scan = root.block("scan");
        return new DiscoveryRules(
            new DiscoveryRules.Signal(signal.positiveNumber("radius"), signal.optionalNumber("offset", 0.0)),
            new DiscoveryRules.Scan(scan.positiveNumber("range"), scan.positiveNumber("seconds")),
            salvage(root.block("salvage")), root.wholeNumber("stripPurity", 1), sites(root, archive), archive);
    }

    private static DiscoveryRules.Salvage salvage(YamlSection def) {
        Map<DiscoveryRules.Kind, Double> seconds = new EnumMap<>(DiscoveryRules.Kind.class);
        YamlSection by = def.block("seconds");
        for (String kind : by.keys()) seconds.put(kind(by, kind), by.positiveNumber(kind));
        for (DiscoveryRules.Kind kind : DiscoveryRules.Kind.values()) {
            if (kind.salvageable() && !seconds.containsKey(kind)) throw def.error("seconds", "needs a time for " + kind);
        }
        return new DiscoveryRules.Salvage(def.positiveNumber("range"), seconds);
    }

    private static List<DiscoveryRules.Site> sites(YamlSection root, DiscoveryRules.Archive archive) {
        List<DiscoveryRules.Site> sites = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        Set<String> entries = new HashSet<>();
        for (YamlSection def : root.blocks("sites")) {
            DiscoveryRules.Site site = site(def, archive);
            if (!ids.add(site.id())) throw def.error("id", "is " + site.id() + ", which is already a site");
            if (site.entry() != null && !entries.add(site.entry())) throw def.error("entry", "is unlocked by another site too");
            sites.add(site);
        }
        return List.copyOf(sites);
    }

    private static DiscoveryRules.Site site(YamlSection def, DiscoveryRules.Archive archive) {
        DiscoveryRules.Kind kind = kind(def, def.text("kind"));
        YamlSection place = def.block("place");
        String body = place.has("body") ? place.text("body") : null;
        return new DiscoveryRules.Site(def.text("id"), def.text("system"), kind, def.text("name"), def.text("description"),
            def.flag("hidden"), body != null ? null : place(place), loot(def.block("loot")), strip(def, kind),
            entry(def, archive), body);
    }

    /** A spot on a planet's orbit; a surface site gives a body instead. */
    private static DiscoveryRules.Place place(YamlSection place) {
        return new DiscoveryRules.Place(place.wholeNumber("planet", 1), place.optionalNumber("angle", 0.0),
            place.positiveNumber("out"));
    }

    private static String entry(YamlSection def, DiscoveryRules.Archive archive) {
        if (!def.has("entry")) return null;
        String entry = def.text("entry");
        if (archive.entry(entry) == null) throw def.error("entry", "is " + entry + ", which is not in the Archive");
        return entry;
    }

    private static int strip(YamlSection def, DiscoveryRules.Kind kind) {
        if (!def.has("strip")) return 0;
        if (!kind.strippable()) throw def.error("strip", "is only for wrecks and dead stations");
        return def.wholeNumber("strip", 1);
    }

    private static String optionalItem(YamlSection def, String key) {
        if (!def.has(key)) return null;
        String id = def.text(key);
        if (!ItemCatalog.get().items.containsKey(id)) throw def.error(key, "is not an item");
        return id;
    }

    private static DiscoveryRules.Loot loot(YamlSection def) {
        Map<String, Integer> items = new LinkedHashMap<>();
        if (def.has("items")) {
            YamlSection by = def.block("items");
            for (String id : by.keys()) {
                if (!ItemCatalog.get().items.containsKey(id)) throw by.error(id, "is not an item");
                items.put(id, by.wholeNumber(id, 1));
            }
        }
        return new DiscoveryRules.Loot((int) def.optionalNumber("credits", 0), Map.copyOf(items));
    }

    private static DiscoveryRules.Kind kind(YamlSection def, String name) {
        try {
            return DiscoveryRules.Kind.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw def.error("kind", "is " + name + ", which is not WRECK, DEAD_STATION, DATA_CACHE or ANOMALY");
        }
    }

    static DiscoveryRules.Archive archive(YamlSection root) {
        List<DiscoveryRules.Chain> chains = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (YamlSection def : root.blocks("chains")) {
            List<DiscoveryRules.Entry> entries = new ArrayList<>();
            for (YamlSection e : def.blocks("entries")) {
                if (!ids.add(e.text("id"))) throw e.error("id", "is " + e.text("id") + ", which is already an entry");
                entries.add(new DiscoveryRules.Entry(e.text("id"), e.text("title"), e.text("date"), e.text("source"),
                    e.text("hint"), List.copyOf(e.texts("text")), only(e)));
            }
            if (entries.isEmpty()) throw def.error("entries", "must list at least one entry");
            chains.add(new DiscoveryRules.Chain(def.text("id"), def.text("name"), reward(def.block("reward")), List.copyOf(entries)));
        }
        return new DiscoveryRules.Archive(List.copyOf(chains));
    }

    private static String only(YamlSection def) {
        if (!def.has("only")) return null;
        String only = def.text("only");
        if (!DiscoveryRules.ONLY.contains(only)) throw def.error("only", "is " + only + ", which is not one of " + DiscoveryRules.ONLY);
        return only;
    }

    private static DiscoveryRules.Reward reward(YamlSection def) {
        String blueprint = optionalItem(def, "blueprint");
        String faction = def.has("faction") ? def.text("faction") : null;
        double standing = def.optionalNumber("standing", 0.0);
        if (faction == null && standing != 0.0) throw def.error("standing", "needs a faction");
        return new DiscoveryRules.Reward((int) def.optionalNumber("credits", 0), blueprint, faction, standing);
    }
}
