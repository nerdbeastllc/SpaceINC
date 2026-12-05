package spaceinc.company;

import spaceinc.config.CompanyRules;
import spaceinc.economy.MarketCatalog;
import spaceinc.structures.StructureType;

import java.util.Locale;

/** A contract the company has accepted, and how far it has got. */
public final class Contract {
    /** How a gate is named as a convoy's destination: "GATE:" and the system it leads to. */
    public static final String GATE = "GATE:";
    public final ContractTerms terms;
    /** Units delivered or kills made so far. */
    int progress;
    /** Play time by which it must be done. */
    final double deadline;
    /** True once LEDGER has said it is running out of time. */
    boolean warned;

    Contract(ContractTerms terms, double deadline, int progress, boolean warned) {
        this.terms = terms;
        this.deadline = deadline;
        this.progress = progress;
        this.warned = warned;
    }

    public int progress() {
        return progress;
    }

    public double deadline() {
        return deadline;
    }

    public boolean warned() {
        return warned;
    }

    public boolean isDone() {
        return progress >= terms.amount();
    }

    /** Units or kills still wanted. */
    public int remaining() {
        return Math.max(0, terms.amount() - progress);
    }

    /** One line for the HUD, as "DELIVER HULL PLATE TO KESSLER-VANCE YARDS · 120 / 400". */
    public String objective() {
        return goal(terms) + " · " + progress + " / " + terms.amount();
    }

    /** What a contract asks, in capitals, without its progress. */
    public static String goal(ContractTerms t) {
        return switch (t.type()) {
            case DELIVERY -> "DELIVER " + itemName(t.target()) + " TO " + stationName(t.stationId());
            case CONSTRUCTION -> "BUILD " + structureName(t.target()) + " IN " + t.systemId();
            case BOUNTY -> "DESTROY " + t.target() + " SHIPS IN " + t.systemId();
            case OUTPOST -> "DESTROY THE RAIDER OUTPOST IN " + t.systemId();
            case SURVEY -> "SURVEY OR SCAN " + t.amount() + (t.amount() == 1 ? " BODY OR SIGNAL IN " : " BODIES OR SIGNALS IN ") + t.target();
            case SALVAGE -> "RECOVER " + itemName(t.target()) + " FOR " + stationName(t.stationId());
            case ESCORT -> "ESCORT " + t.amount() + " FREIGHTERS FROM " + stationName(t.stationId()) + " TO " + placeName(t.target());
        };
    }

    /** A convoy's destination: a station by name, or "THE CENTAURI GATE" for "GATE:CENTAURI". */
    static String placeName(String key) {
        if (!key.startsWith(GATE)) return stationName(key);
        return "THE " + key.substring(GATE.length()).replace('_', ' ') + " GATE";
    }

    static String itemName(String id) {
        MarketCatalog.MarketListing listing = MarketCatalog.findById(id);
        return listing == null ? id : listing.item.name.toUpperCase(Locale.ROOT);
    }

    static String structureName(String type) {
        return StructureType.valueOf(type).displayName;
    }

    /** A Trade Exchange's name from its id, as config/stations.yaml gives it: "PROCYON_MARKET" is KESSLER-VANCE YARDS. */
    static String stationName(String stationId) {
        return spaceinc.config.StationRules.get().name(stationId, stationId.replaceFirst("_MARKET$", "") + " TRADE EXCHANGE");
    }

    /** A Trade Exchange's id in a system. */
    static String stationOf(String systemId) {
        return systemId + "_MARKET";
    }

    boolean isLarge() {
        return terms.size() == CompanyRules.Size.LARGE;
    }
}
