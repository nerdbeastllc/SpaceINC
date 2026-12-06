package spaceinc.config;

import spaceinc.economy.MarketCatalog;
import spaceinc.structures.StructureType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads config/company.yaml and rejects mistakes at startup. */
final class CompanyConfigLoader {
    private CompanyConfigLoader() {}

    static CompanyRules load(String resource) {
        YamlSection root = YamlSection.fromResource(resource);
        return new CompanyRules(contracts(root.block("contracts")), ranks(root), livery(root.block("company")));
    }

    static CompanyRules.Contracts contracts(YamlSection def) {
        Map<String, CompanyRules.Poster> posters = new LinkedHashMap<>();
        def.namedBlocks("posters").forEach((key, poster) -> posters.put(key, poster(key, poster)));
        List<CompanyRules.Template> templates = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (YamlSection t : def.blocks("templates")) {
            CompanyRules.Template template = TemplateReader.read(t, posters.keySet());
            if (!ids.add(template.id())) throw t.error("id", "is " + template.id() + ", which is already a template");
            templates.add(template);
        }
        int[] size = range(def, "boardSize");
        return new CompanyRules.Contracts(size, def.positiveNumber("refreshMinutes"), def.wholeNumber("tracked", 1),
            def.positiveNumber("warnMinutes"), def.optionalNumber("failStanding", 0.0), posters, List.copyOf(templates));
    }

    private static CompanyRules.Poster poster(String key, YamlSection def) {
        Map<CompanyRules.Size, Double> standing = new EnumMap<>(CompanyRules.Size.class);
        if (def.has("standing")) {
            YamlSection by = def.block("standing");
            by.keys().forEach(size -> standing.put(TemplateReader.size(def, size), by.positiveNumber(size)));
        }
        String faction = def.has("faction") ? def.text("faction") : null;
        if (faction == null && !standing.isEmpty()) throw def.error("standing", "needs a faction whose standing it moves");
        return new CompanyRules.Poster(key, def.text("name"), def.flag("core"), faction, def.positiveNumber("payShare"), standing);
    }

    private static List<CompanyRules.Rank> ranks(YamlSection root) {
        List<CompanyRules.Rank> ranks = new ArrayList<>();
        for (YamlSection rank : root.blocks("ranks")) {
            List<CompanyRules.Need> needs = new ArrayList<>();
            if (rank.has("needs")) {
                for (YamlSection need : rank.blocks("needs")) needs.add(need(need));
            }
            ranks.add(new CompanyRules.Rank(rank.text("name"), List.copyOf(needs), rank.optionalNumber("jumpTankShare", 0.0)));
        }
        if (ranks.isEmpty()) throw root.error("ranks", "must list at least one rank");
        return List.copyOf(ranks);
    }

    private static CompanyRules.Need need(YamlSection def) {
        CompanyRules.Need need = new CompanyRules.Need((int) def.optionalNumber("contracts", 0),
            (int) def.optionalNumber("structures", 0), def.optionalNumber("netWorth", 0), (int) def.optionalNumber("settlements", 0),
            (int) def.optionalNumber("campaigns", 0), def.has("mission") ? def.text("mission") : null,
            def.has("ready") ? def.text("ready") : null);
        if (need.isEmpty()) {
            throw def.error("contracts", "or another need must be set");
        }
        return need;
    }

    private static CompanyRules.Livery livery(YamlSection def) {
        List<CompanyRules.Colours> liveries = new ArrayList<>();
        for (YamlSection l : def.blocks("liveries")) {
            liveries.add(new CompanyRules.Colours(l.text("name"), l.numbers("primary", 3), l.numbers("trim", 3)));
        }
        if (liveries.isEmpty()) throw def.error("liveries", "must list at least one livery");
        return new CompanyRules.Livery(def.text("defaultName"), def.wholeNumber("nameLength", 4),
            def.wholeNumber("liveryRank", 1), List.copyOf(liveries));
    }

    /** Two whole numbers, lowest first. */
    static int[] range(YamlSection def, String key) {
        float[] pair = def.numbers(key, 2);
        if (pair[0] < 0 || pair[1] < pair[0]) throw def.error(key, "must be two numbers, lowest first");
        return new int[] {Math.round(pair[0]), Math.round(pair[1])};
    }

    /** Reads one contract template. */
    private static final class TemplateReader {
        private TemplateReader() {}

        static CompanyRules.Template read(YamlSection def, Set<String> posters) {
            String poster = def.text("poster");
            if (!posters.contains(poster)) throw def.error("poster", "is " + poster + ", which is not a poster");
            CompanyRules.Type type = type(def);
            List<String> picks = def.has("picks") ? List.copyOf(def.texts("picks")) : List.of();
            checkPicks(def, type, picks);
            double[] amount = needsAmount(type) ? doubles(range(def, "amount")) : new double[] {0, 0};
            List<String> briefs = List.copyOf(def.texts("briefs"));
            if (briefs.isEmpty()) throw def.error("briefs", "must list at least one brief");
            return new CompanyRules.Template(def.text("id"), poster, type, size(def, def.text("size")),
                def.wholeNumber("rank", 1), doubles(range(def, "minutes")), picks, amount,
                def.optionalNumber("markup", 1.0), def.optionalNumber("perKill", 0.0), def.optionalNumber("fee", 0.0), briefs);
        }

        static CompanyRules.Size size(YamlSection def, String name) {
            try {
                return CompanyRules.Size.valueOf(name);
            } catch (IllegalArgumentException e) {
                throw def.error("size", "is " + name + ", which is not SMALL or LARGE");
            }
        }

        private static CompanyRules.Type type(YamlSection def) {
            try {
                return CompanyRules.Type.valueOf(def.text("type"));
            } catch (IllegalArgumentException e) {
                throw def.error("type", "must be DELIVERY, CONSTRUCTION, BOUNTY, OUTPOST, SURVEY, SALVAGE or ESCORT");
            }
        }

        private static boolean needsAmount(CompanyRules.Type type) {
            return type != CompanyRules.Type.CONSTRUCTION && type != CompanyRules.Type.OUTPOST;
        }

        private static void checkPicks(YamlSection def, CompanyRules.Type type, List<String> picks) {
            boolean needsPicks = type == CompanyRules.Type.DELIVERY || type == CompanyRules.Type.CONSTRUCTION;
            if (needsPicks && picks.isEmpty()) throw def.error("picks", "must list at least one choice");
            for (String pick : picks) {
                if (type == CompanyRules.Type.DELIVERY && MarketCatalog.findById(pick) == null) {
                    throw def.error("picks", "lists " + pick + ", which the market does not trade");
                }
                if (type == CompanyRules.Type.CONSTRUCTION && !isStructure(pick)) {
                    throw def.error("picks", "lists " + pick + ", which is not a structure type");
                }
            }
        }

        private static boolean isStructure(String name) {
            for (StructureType t : StructureType.values()) {
                if (t.name().equals(name)) return true;
            }
            return false;
        }

        private static double[] doubles(int[] pair) {
            return new double[] {pair[0], pair[1]};
        }
    }
}
