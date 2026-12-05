package spaceinc.config;

import spaceinc.story.StandingBand;
import spaceinc.world.GalaxyMap;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

/** Reads config/directive.yaml, and rejects mistakes at startup. */
final class DirectiveConfigLoader {
    private DirectiveConfigLoader() {}

    static DirectiveRules load(String resource) {
        return read(YamlSection.fromResource(resource).block("directive"));
    }

    static DirectiveRules read(YamlSection def) {
        String opensAfter = def.text("opensAfter");
        if (CampaignRules.get().campaign(opensAfter) == null) throw def.error("opensAfter", "names " + opensAfter + ", which is not a campaign");
        return new DirectiveRules(relay(def.block("relay")), opensAfter, def.texts("text"), def.texts("charter"),
            rewrite(def.block("rewrite")), endings(def.block("endings")), epilogues(def.block("epilogue")),
            postGames(def.block("postgame")), eldest(def.block("eldest")));
    }

    private static Map<DirectiveRules.Ending, List<DirectiveRules.EpilogueCard>> epilogues(YamlSection def) {
        Map<DirectiveRules.Ending, List<DirectiveRules.EpilogueCard>> all = new EnumMap<>(DirectiveRules.Ending.class);
        for (DirectiveRules.Ending ending : DirectiveRules.Ending.values()) {
            List<DirectiveRules.EpilogueCard> cards = new ArrayList<>();
            for (YamlSection card : def.blocks(ending.name())) cards.add(card(card));
            if (cards.isEmpty()) throw def.error(ending.name(), "needs at least one epilogue card");
            all.put(ending, List.copyOf(cards));
        }
        return Map.copyOf(all);
    }

    private static DirectiveRules.EpilogueCard card(YamlSection def) {
        YamlSection said = def.block("said");
        String speaker = said.text("speaker");
        if (!CommsRules.get().speakers().containsKey(speaker)) throw said.error("speaker", "is " + speaker + ", which is not a speaker");
        return new DirectiveRules.EpilogueCard(def.text("title"), def.texts("text"), CommsConfigLoader.line(speaker, said));
    }

    private static Map<DirectiveRules.Ending, DirectiveRules.PostGame> postGames(YamlSection def) {
        Map<DirectiveRules.Ending, DirectiveRules.PostGame> all = new EnumMap<>(DirectiveRules.Ending.class);
        for (DirectiveRules.Ending ending : DirectiveRules.Ending.values()) all.put(ending, postGame(def.block(ending.name())));
        return Map.copyOf(all);
    }

    private static DirectiveRules.PostGame postGame(YamlSection def) {
        String favoured = def.has("favoured") ? faction(def, "favoured") : null;
        return new DirectiveRules.PostGame(standing(def.block("standing")), (int) def.optionalNumber("darkSalvage", 0), favoured,
            def.optionalNumber("favouredShare", 0), def.optionalNumber("holdoutsAtMost", ReputationRules.HIGHEST),
            works(def), voidAllies(def), def.flag("choirEverywhere"));
    }

    private static Map<String, Double> standing(YamlSection def) {
        Map<String, Double> byFaction = new LinkedHashMap<>();
        for (String key : def.keys()) byFaction.put(faction(def, key, key), def.optionalNumber(key, 0));
        return Map.copyOf(byFaction);
    }

    private static String faction(YamlSection def, String key) {
        return faction(def, key, def.text(key));
    }

    private static String faction(YamlSection def, String key, String faction) {
        if (!ReputationRules.get().factions().containsKey(faction)) throw def.error(key, "names " + faction + ", which is not a faction");
        return faction;
    }

    private static DirectiveRules.Works works(YamlSection def) {
        if (!def.has("works")) return null;
        YamlSection w = def.block("works");
        String item = w.text("item");
        if (!ItemCatalog.get().items.containsKey(item)) throw w.error("item", "is not an item in config/items.yaml");
        return new DirectiveRules.Works(item, w.positiveNumber("everyHours"), w.wholeNumber("most", 1));
    }

    private static DirectiveRules.VoidAllies voidAllies(YamlSection def) {
        if (!def.has("voidAllies")) return null;
        YamlSection v = def.block("voidAllies");
        return new DirectiveRules.VoidAllies(v.flag("wing"), v.wholeNumber("ships", 1), v.positiveNumber("seconds"));
    }

    private static DirectiveRules.Eldest eldest(YamlSection def) {
        String system = def.text("system");
        if (WellRules.get().in(system) == null) throw def.error("system", "names " + system + ", which has no well");
        return new DirectiveRules.Eldest(system, def.positiveNumber("out"), (float) def.positiveNumber("radius"),
            def.positiveNumber("near"), def.positiveNumber("listenSeconds"), def.positiveNumber("singEverySeconds"),
            def.wholeNumber("harmAtMost", 0), archiveEntry(def, "stirEntry"), archiveEntry(def, "closedEntry"));
    }

    private static String archiveEntry(YamlSection def, String key) {
        String id = def.text(key);
        if (DiscoveryRules.get().archive().entry(id) == null) throw def.error(key, "is " + id + ", which is not an Archive entry");
        return id;
    }

    private static DirectiveRules.Relay relay(YamlSection def) {
        String system = def.text("system");
        if (new GalaxyMap().findById(system) == null) throw def.error("system", "names " + system + ", which is not a system");
        return new DirectiveRules.Relay(system, def.optionalNumber("angle", 0), def.positiveNumber("distance"),
            (float) def.positiveNumber("radius"), def.positiveNumber("near"), def.positiveNumber("turnSeconds"));
    }

    private static DirectiveRules.Rewrite rewrite(YamlSection def) {
        String band = def.text("holdouts");
        StandingBand holdouts;
        try {
            holdouts = StandingBand.valueOf(band);
        } catch (IllegalArgumentException e) {
            throw def.error("holdouts", "names " + band + ", which is not a standing band");
        }
        return new DirectiveRules.Rewrite(holdouts, def.wholeNumber("harmAtMost", 0), def.wholeNumber("gentleResin", 0));
    }

    private static Map<DirectiveRules.Ending, DirectiveRules.EndingText> endings(YamlSection def) {
        Map<DirectiveRules.Ending, DirectiveRules.EndingText> endings = new EnumMap<>(DirectiveRules.Ending.class);
        for (DirectiveRules.Ending ending : DirectiveRules.Ending.values()) {
            YamlSection e = def.block(ending.name());
            endings.put(ending, new DirectiveRules.EndingText(e.text("name"), e.text("now"), e.text("becomes")));
        }
        return Map.copyOf(endings);
    }
}
