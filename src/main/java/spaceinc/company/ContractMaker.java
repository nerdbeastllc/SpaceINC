package spaceinc.company;

import spaceinc.config.CompanyRules;
import spaceinc.config.HostileRules;
import spaceinc.economy.MarketCatalog;
import spaceinc.structures.StructureType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Makes the contracts a board posts, from the templates that suit its station and the company's rank. */
final class ContractMaker {
    /** What a salvage contract asks for. */
    static final String DATA_CORE = "DATA_CORE";
    private final CompanyRules.Contracts rules;
    private final Random random;

    ContractMaker(CompanyRules.Contracts rules, Random random) {
        this.rules = rules;
        this.random = random;
    }

    /**
     * Where a board is.
     *
     * @param destinations systems a delivery from here may go to, this one first
     * @param raiders      factions that raid this system
     * @param outpost      true if this system can hold a raider outpost
     * @param surveys      nearby systems with sites still to identify, and how many
     * @param dataCores    true if a site somewhere still holds a data core
     * @param convoyTo     where a convoy from this station may go: other stations here, and gates
     */
    record Place(String stationId, String systemId, boolean core, List<String> destinations,
                 List<HostileRules.Faction> raiders, boolean outpost, Map<String, Integer> surveys, boolean dataCores,
                 List<String> convoyTo) {
        Place(String stationId, String systemId, boolean core, List<String> destinations,
              List<HostileRules.Faction> raiders, boolean outpost) {
            this(stationId, systemId, core, destinations, raiders, outpost, Map.of(), false, List.of());
        }
    }

    /** The templates this board may post for a company of this rank. */
    List<CompanyRules.Template> templatesFor(Place place, int rank) {
        List<CompanyRules.Template> fit = new ArrayList<>();
        for (CompanyRules.Template t : rules.templates()) {
            if (t.rank() <= rank && rules.poster(t.poster()).core() == place.core() && suits(t, place)) fit.add(t);
        }
        return fit;
    }

    private static boolean suits(CompanyRules.Template t, Place place) {
        return switch (t.type()) {
            case BOUNTY -> !place.raiders().isEmpty();
            case OUTPOST -> place.outpost();
            case SURVEY -> !place.surveys().isEmpty();
            case SALVAGE -> place.dataCores();
            case ESCORT -> !place.convoyTo().isEmpty();
            default -> true;
        };
    }

    /** A new contract from one of the fitting templates, or null if none fits. */
    ContractTerms make(Place place, int rank, int id, String company) {
        List<CompanyRules.Template> fit = templatesFor(place, rank);
        if (fit.isEmpty()) return null;
        return make(fit.get(random.nextInt(fit.size())), place, id, company);
    }

    ContractTerms make(CompanyRules.Template t, Place place, int id, String company) {
        CompanyRules.Poster poster = rules.poster(t.poster());
        Ask ask = ask(t, place);
        int pay = (int) Math.round(ask.value() * poster.payShare() / 100.0) * 100;
        double minutes = between(t.minutes()[0], t.minutes()[1]);
        String brief = brief(t, ask, company);
        return new ContractTerms(id, t.id(), t.poster(), t.type(), t.size(), ask.target(), ask.amount(), ask.stationId(),
            place.systemId(), pay, poster.standingFor(t.size()), Math.round(minutes), brief);
    }

    /** What a contract asks for and what it is worth before the poster's share. */
    private record Ask(String target, String targetName, int amount, String stationId, String system, double value) {}

    private Ask ask(CompanyRules.Template t, Place place) {
        return switch (t.type()) {
            case DELIVERY -> delivery(t, place);
            case CONSTRUCTION -> construction(t, place);
            case BOUNTY -> bounty(t, place);
            case OUTPOST -> new Ask("", "", 1, place.stationId(), place.systemId(), t.fee());
            case SURVEY -> survey(t, place);
            case SALVAGE -> salvage(t, place);
            case ESCORT -> escort(t, place);
        };
    }

    /** Freighters to see from the board's station to another station or a gate here, paid per freighter. */
    private Ask escort(CompanyRules.Template t, Place place) {
        String to = pick(place.convoyTo());
        int ships = Math.max(1, (int) Math.round(between(t.amount()[0], t.amount()[1])));
        return new Ask(to, Contract.placeName(to), ships, place.stationId(), place.systemId(), ships * t.perKill() + t.fee());
    }

    /** Signals to identify in a nearby system: no more than it has. */
    private Ask survey(CompanyRules.Template t, Place place) {
        String system = pick(List.copyOf(place.surveys().keySet()));
        int signals = Math.max(1, Math.min(place.surveys().get(system), (int) Math.round(between(t.amount()[0], t.amount()[1]))));
        return new Ask(system, system, signals, place.stationId(), system, signals * t.perKill() + t.fee());
    }

    /** Data cores, recovered from any site, handed in at the board's own station. */
    private Ask salvage(CompanyRules.Template t, Place place) {
        int cores = Math.max(1, (int) Math.round(between(t.amount()[0], t.amount()[1])));
        double value = (double) cores * MarketCatalog.sellPriceFor(DATA_CORE) * t.markup() + t.fee();
        return new Ask(DATA_CORE, Contract.itemName(DATA_CORE), cores, place.stationId(), place.systemId(), value);
    }

    private Ask delivery(CompanyRules.Template t, Place place) {
        String item = pick(t.picks());
        int price = Math.max(1, MarketCatalog.sellPriceFor(item));
        int amount = Math.max(1, (int) Math.round(between(t.amount()[0], t.amount()[1]) / price));
        String to = Contract.stationOf(pick(place.destinations()));
        return new Ask(item, Contract.itemName(item), amount, to, place.systemId(), (double) amount * price * t.markup() + t.fee());
    }

    private Ask construction(CompanyRules.Template t, Place place) {
        String type = pick(t.picks());
        double parts = 0.0;
        for (Map.Entry<String, Integer> part : StructureType.valueOf(type).cost.entrySet()) {
            parts += (double) MarketCatalog.sellPriceFor(part.getKey()) * part.getValue();
        }
        return new Ask(type, Contract.structureName(type), 1, place.stationId(), place.systemId(), parts * t.markup() + t.fee());
    }

    private Ask bounty(CompanyRules.Template t, Place place) {
        HostileRules.Faction faction = place.raiders().get(random.nextInt(place.raiders().size()));
        int kills = (int) Math.round(between(t.amount()[0], t.amount()[1]));
        return new Ask(faction.key(), faction.name(), kills, place.stationId(), place.systemId(), kills * t.perKill() + t.fee());
    }

    private String brief(CompanyRules.Template t, Ask ask, String company) {
        String text = pick(t.briefs());
        return text.replace("{amount}", String.valueOf(ask.amount()))
            .replace("{item}", itemWords(ask))
            .replace("{structure}", ask.targetName().toLowerCase(java.util.Locale.ROOT))
            .replace("{faction}", ask.targetName())
            .replace("{destination}", ask.targetName())
            .replace("{station}", Contract.stationName(ask.stationId()))
            .replace("{system}", ask.system())
            .replace("{company}", company);
    }

    /** "hull plates" for parts, counted one by one; "units of oxygen" for elements. */
    static String itemWords(Ask ask) {
        String name = ask.targetName().toLowerCase(java.util.Locale.ROOT);
        if (!ask.target().startsWith("SUB_")) return "units of " + name;
        return ask.amount() == 1 ? name : name + "s";
    }

    private <T> T pick(List<T> from) {
        return from.get(random.nextInt(from.size()));
    }

    private double between(double low, double high) {
        return low + random.nextDouble() * (high - low);
    }
}
