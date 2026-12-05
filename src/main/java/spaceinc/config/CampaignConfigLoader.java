package spaceinc.config;

import spaceinc.world.GalaxyMap;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads config/campaigns.yaml, and rejects mistakes at startup. */
final class CampaignConfigLoader {
    private CampaignConfigLoader() {}

    static CampaignRules load(String resource) {
        return read(YamlSection.fromResource(resource).block("campaigns"));
    }

    static CampaignRules read(YamlSection def) {
        List<CampaignRules.Campaign> campaigns = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (YamlSection c : def.blocks("list")) {
            CampaignRules.Campaign campaign = campaign(c);
            if (!ids.add(campaign.id())) throw c.error("id", "is used twice");
            campaigns.add(campaign);
        }
        for (YamlSection c : def.blocks("list")) requiresKnown(c, ids);
        return new CampaignRules(def.wholeNumber("rank", 1), def.positiveNumber("abandonStanding"),
            def.positiveNumber("allySeconds"), def.positiveNumber("holdGapSeconds"), def.positiveNumber("holdWarningSeconds"),
            drops(def), List.copyOf(campaigns));
    }

    /** A campaign may wait for others to be won first, which must be campaigns in the list. */
    private static void requiresKnown(YamlSection c, Set<String> ids) {
        if (!c.has("requires")) return;
        for (String id : c.texts("requires")) {
            if (!ids.contains(id)) throw c.error("requires", "names " + id + ", which is not a campaign");
        }
    }

    private static Map<String, CampaignRules.Drop> drops(YamlSection def) {
        if (!def.has("drops")) return Map.of();
        YamlSection drops = def.block("drops");
        Map<String, CampaignRules.Drop> result = new LinkedHashMap<>();
        for (String faction : drops.keys()) {
            hostile(drops, faction, faction);
            YamlSection drop = drops.block(faction);
            double chance = drop.positiveNumber("chance");
            if (chance > 1.0) throw drop.error("chance", "must be no more than 1");
            result.put(faction, new CampaignRules.Drop(item(drop, "item"), chance));
        }
        return Map.copyOf(result);
    }

    private static CampaignRules.Campaign campaign(YamlSection c) {
        List<CampaignRules.Stage> stages = stages(c);
        if (stages.isEmpty()) throw c.error("stages", "must list at least one stage");
        List<CampaignRules.Ending> endings = new ArrayList<>();
        if (c.has("endings")) {
            for (YamlSection e : c.blocks("endings")) endings.add(ending(e));
        }
        CampaignRules.Outcome outcome = c.has("outcome") ? outcome(c.block("outcome")) : CampaignRules.Outcome.NONE;
        String blueprint = c.has("blueprint") ? item(c, "blueprint") : "";
        return new CampaignRules.Campaign(c.text("id"), c.text("name"), standingFaction(c, "poster"), hostile(c, "against"),
            c.text("brief"), allies(c), c.wholeNumber("pay", 0), standing(c), blueprint, stages, outcome, List.copyOf(endings),
            c.has("requires") ? List.copyOf(c.texts("requires")) : List.of());
    }

    private static CampaignRules.Ending ending(YamlSection e) {
        List<CampaignRules.Stage> stages = e.has("stages") ? stages(e) : List.of();
        CampaignRules.Outcome outcome = e.has("outcome") ? outcome(e.block("outcome")) : CampaignRules.Outcome.NONE;
        return new CampaignRules.Ending(e.text("id"), e.text("label"), e.text("text"), (int) e.optionalNumber("cost", 0),
            stages, outcome);
    }

    private static List<CampaignRules.Stage> stages(YamlSection def) {
        List<CampaignRules.Stage> stages = new ArrayList<>();
        for (YamlSection st : def.blocks("stages")) stages.add(stage(st));
        return List.copyOf(stages);
    }

    private static CampaignRules.Stage stage(YamlSection st) {
        CampaignRules.Kind kind = kind(st);
        String message = st.has("message") ? st.text("message") : "";
        int pay = (int) st.optionalNumber("pay", 0);
        if (kind == CampaignRules.Kind.DELIVER) {
            String station = st.text("station");
            StationRules.Station known = StationRules.get().stations().get(station);
            if (known == null) throw st.error("station", "is " + station + ", which is not a station in config/stations.yaml");
            return new CampaignRules.Stage(kind, station.replaceFirst("_MARKET$", ""), "", st.wholeNumber("count", 1),
                item(st, "item"), station, pay, st.text("text"), message);
        }
        boolean fought = kind == CampaignRules.Kind.KILL || kind == CampaignRules.Kind.HOLD;
        String faction = fought ? hostile(st, "faction") : "";
        int count = kind == CampaignRules.Kind.OUTPOST ? 1 : st.wholeNumber("count", 1);
        return new CampaignRules.Stage(kind, system(st, "system"), faction, count, "", "", pay, st.text("text"), message);
    }

    private static CampaignRules.Kind kind(YamlSection st) {
        String name = st.text("kind");
        try {
            return CampaignRules.Kind.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw st.error("kind", "is " + name + ", which is not KILL, OUTPOST, SURVEY, DELIVER or HOLD");
        }
    }

    private static CampaignRules.Outcome outcome(YamlSection def) {
        Map<String, List<String>> withdraw = new LinkedHashMap<>();
        if (def.has("withdraw")) {
            YamlSection w = def.block("withdraw");
            for (String faction : w.keys()) {
                hostile(w, faction, faction);
                List<String> systems = w.texts(faction);
                for (String system : systems) knownSystem(w, faction, system);
                withdraw.put(faction, List.copyOf(systems));
            }
        }
        return new CampaignRules.Outcome(Map.copyOf(withdraw), standing(def));
    }

    private static Map<String, Integer> allies(YamlSection c) {
        if (!c.has("allies")) return Map.of();
        YamlSection allies = c.block("allies");
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String hull : allies.keys()) {
            if (!AllyRules.get().hulls().containsKey(hull)) throw allies.error(hull, "is not a hull in config/allies.yaml");
            result.put(hull, allies.wholeNumber(hull, 1));
        }
        return Map.copyOf(result);
    }

    private static Map<String, Double> standing(YamlSection def) {
        if (!def.has("standing")) return Map.of();
        YamlSection standing = def.block("standing");
        Map<String, Double> result = new LinkedHashMap<>();
        for (String faction : standing.keys()) {
            if (!ReputationRules.get().factions().containsKey(faction)) throw standing.error(faction, "is not a faction in config/story.yaml");
            result.put(faction, standing.optionalNumber(faction, 0));
        }
        return Map.copyOf(result);
    }

    private static String standingFaction(YamlSection def, String key) {
        String faction = def.text(key);
        if (!ReputationRules.get().factions().containsKey(faction)) throw def.error(key, "is " + faction + ", which is not a faction in config/story.yaml");
        return faction;
    }

    private static String hostile(YamlSection def, String key) {
        return hostile(def, key, def.text(key));
    }

    private static String hostile(YamlSection def, String key, String faction) {
        if (!HostileRules.get().factions().containsKey(faction)) throw def.error(key, "is " + faction + ", which is not a hostile faction");
        return faction;
    }

    private static String system(YamlSection def, String key) {
        return knownSystem(def, key, def.text(key));
    }

    private static String knownSystem(YamlSection def, String key, String system) {
        boolean known = new GalaxyMap().systems.stream().anyMatch(n -> n.id.equals(system));
        if (!known) throw def.error(key, "names " + system + ", which is not a system");
        return system;
    }

    private static String item(YamlSection def, String key) {
        String item = def.text(key);
        if (!ItemCatalog.get().items.containsKey(item)) throw def.error(key, "is " + item + ", which is not an item in config/items.yaml");
        return item;
    }
}
