package spaceinc.story;

/**
 * Something that happened that characters may speak about and factions may care about.
 * Each is raised once, where it happens, with a subject saying what it was about where that
 * matters: a faction key, CORE or FRONTIER, or FACTION_BAND for a change of standing.
 */
public enum StoryEvent {
    NEW_GAME,
    LOAD_GAME,
    DRONE_DESTROYED,
    /** A drone that was working has nothing to do; the subject is its kind, such as MINING. */
    DRONE_IDLE,
    STRUCTURE_COMPLETE,
    SCAVENGERS_SIGHTED,
    FIRST_CONTACT,
    /** The last hostile of a fight is gone; the subject is the faction that fought. */
    ENCOUNTER_ENDED,
    RAID_INCOMING,
    OUTPOST_DESTROYED,
    DISTRESS_CALL,
    /** A distress call ended with the structures' defences holding. */
    DISTRESS_HELD,
    SHIP_DISABLED,
    VOID_ADAPTING,
    TRIBUTE_DEMANDED,
    TRIBUTE_PAID,
    TRIBUTE_REFUSED,
    /** The ship arrives in a system for the first time; the subject is CORE or FRONTIER. */
    FIRST_VISIT,
    /** One sale over the big-sale amount; the subject is CORE or FRONTIER. */
    BIG_SALE,
    PATROL_RESPONDING,
    PATROL_CONTRACT,
    BOUNTY_PAID,
    HOSTILE_KILLED,
    RUMOUR,
    STANDING_CHANGED,
    /** Cargo was sold at a station market. */
    ITEM_SOLD,
    /** Raw ore was sold at a station market, unrefined. Remembered for the whole game. */
    RAW_ORE_SOLD,
    /** Something was bought at a station market, into its hangar. */
    ITEM_BOUGHT,
    /** Cargo was moved from the ship into a station hangar or a structure's storage. */
    HANGAR_STORED,
    /** Hostile ships enter the system; the subject is how they came: SQUAD, RAID, AMBUSH or PATROL. */
    HOSTILES_INBOUND,
    /** The oxygen in the hold falls under the low mark. */
    OXYGEN_LOW,
    /** The oxygen in the hold falls under the critical mark. */
    OXYGEN_CRITICAL,
    /** The hydrogen in the hold falls under the low mark. */
    HYDROGEN_LOW,
    /** The xenon in the hold falls under the low mark in a system with no jump gate. */
    XENON_LOW,
    /** The ship's hull falls under the low share of its full strength. */
    HULL_LOW,
    /** The company took a contract; the subject is its poster, such as FEDERATION. */
    CONTRACT_ACCEPTED,
    /** A contract was completed; the subject is its poster and size, such as FEDERATION_LARGE. */
    CONTRACT_COMPLETED,
    /** A contract ran out of time or was abandoned; the subject is its poster. */
    CONTRACT_FAILED,
    /** A contract is running out of time; the subject is its poster. */
    CONTRACT_EXPIRING,
    /** The company reached a new rank; the subject is RANK_ and its number, such as RANK_2. */
    RANK_UP,
    /** The company chose its name and livery. */
    LIVERY_CHOSEN,
    /** Hidden sites in a system show as signals; the subject is the system's id. */
    SIGNAL_DETECTED,
    /** A survey scan identified a site; the subject is its kind, such as WRECK. */
    SITE_FOUND,
    /** The ship salvaged a site, or an anomaly was read; the subject is its kind. */
    SITE_SALVAGED,
    /** An Archive entry was decrypted; the subject is its chain's id. */
    ARCHIVE_UNLOCKED,
    /** Every entry of an Archive chain is decrypted; the subject is the chain's id. */
    CHAIN_COMPLETE,
    /** A survey scanner was fitted for the first time. */
    SCANNER_FITTED,
    /** A survey of a planet or moon completed; the subject is its habitability, such as HABITABLE. */
    BODY_SURVEYED,
    /** A survey found an ore a body was hiding; the subject is the ore, such as SPERRYLITE. */
    HIDDEN_DEPOSIT,
    /** A survey found a site on a body's surface; the subject is the system's id. */
    SURFACE_SIGNAL,
    /** An outpost on a planet or moon was finished; the subject is its type, such as SURFACE_MINE. */
    OUTPOST_ONLINE,
    /** An outpost's store filled up and it stopped; the subject is its type. */
    OUTPOST_FULL,
    /** A station refused to trade because its owner is hostile; the subject is the owner. */
    STATION_REFUSED,
    /** Goods were bought at a station; the subject is the station's owner, such as HOLDOUTS. */
    GOODS_BOUGHT,
    /** An allied ship was destroyed; the subject is its role, such as ESCORT or FREIGHTER. */
    ALLY_LOST,
    /** Escorts were hired; the subject is the faction that hired them out. */
    ESCORT_HIRED,
    /** Escorts came through a gate with the ship; the subject is their faction. */
    ESCORT_ARRIVED,
    /** A hire ran out with escorts alive, and they left; the subject is their faction. */
    ESCORT_ENDED,
    /** The Holdout militia launched against raiders. */
    MILITIA_RESPONDING,
    /** A convoy set out in the ship's system; the subject is CONTRACT for one the company escorts, else NONE. */
    CONVOY_SPOTTED,
    /** Raiders went for a convoy; the subject is CONTRACT or NONE. */
    CONVOY_ATTACKED,
    /** A convoy arrived with at least one freighter; the subject is CONTRACT or NONE. */
    CONVOY_DELIVERED,
    /** Every freighter of a convoy was lost; the subject is CONTRACT, NONE or COLONY. */
    CONVOY_LOST,
    /** A settlement was founded and its colonists are on their way; the subject is the world. */
    SETTLEMENT_FOUNDED,
    /** A colony convoy landed and the settlement stands; the subject is the world. */
    COLONISTS_LANDED,
    /** Raiders appeared in a settlement's system; the subject is SETTLEMENT or COLONY. */
    SETTLEMENT_RAIDED,
    /** A settlement's need was met when it fell due; the subject is SETTLEMENT or COLONY. */
    SETTLEMENT_SUPPLIED,
    /** A settlement's need fell due and was not met; the subject is SETTLEMENT or COLONY. */
    SETTLEMENT_NEED_MISSED,
    /** A settlement's mood fell low; the subject is SETTLEMENT or COLONY. */
    SETTLEMENT_UNHAPPY,
    /** A settlement's colonists went home (SETTLEMENT), or a colony fell back to one (COLONY). */
    SETTLEMENT_LEFT,
    /** A settlement was raised to a colony; the subject is its name. */
    COLONY_RAISED,
    /** A colony paid its hourly tax; the subject is its name. */
    COLONY_INCOME,
    /** A campaign is offered to the company; the subject is the campaign's id. */
    CAMPAIGN_OFFERED,
    /** The company took on a campaign; the subject is its id. */
    CAMPAIGN_ACCEPTED,
    /** A campaign's stage was done; the subject is the campaign's id. */
    CAMPAIGN_STAGE,
    /** A campaign's stages are done and how it ends must be chosen; the subject is its id. */
    CAMPAIGN_CHOICE,
    /** A campaign was won; the subject is its id, and its ending's after an underscore if it had a choice. */
    CAMPAIGN_WON,
    /** The company gave up a campaign; the subject is its id. */
    CAMPAIGN_ABANDONED,
    /** A frontier well is found; subject EMPTY or LIVING. */
    WELL_FOUND,
    /** The player is about to build a jump gate on a living well, and must click again. */
    GATE_LIVING_WARNING,
    /** Building a jump gate begins; subject EMPTY or LIVING (either end living). */
    GATE_BEGUN,
    /** A jump gate is finished and its far end appears; subject EMPTY or LIVING. */
    GATE_FINISHED,
    /** A herd of Choir drifters grazes in the system the ship arrived in. */
    CHOIR_HERD_FOUND,
    /** A leviathan is up out of its gas giant here. */
    CHOIR_LEVIATHAN_RISEN,
    /** Staying near the Choir left resin in the hold. */
    CHOIR_RESIN_SHED,
    /** The player killed a drifter. */
    CHOIR_DRIFTER_KILLED,
    /** The player's weapons made a leviathan bleed resin. */
    CHOIR_LEVIATHAN_HURT,
    /** A leviathan hurt badly dived into its gas giant. */
    CHOIR_LEVIATHAN_DIVED,
    /** A campaign's stage begins; the subject is the campaign's id and the stage's number from 1, as RIGEL_LINE_4. */
    CAMPAIGN_STAGE_STARTED,
    /** FOREMAN asks for the company's Halcyon registration, on arrival in a tier 5 system from Act 3. */
    FOREMAN_REGISTRATION,
    /** The ship got away from the Void, which FOREMAN answers by adapting, from Act 3. */
    FOREMAN_ADAPTING,
    /** The ship comes into the Crab system, where the command relay is. */
    RELAY_FOUND,
    /** The relay is hailed before the Foundry has fallen. */
    RELAY_DENIED,
    /** The relay is hailed after the Foundry, and the DIRECTIVE window opens. */
    DIRECTIVE_OPENED,
    /** An ending is clicked once in the DIRECTIVE window; the subject is the ending. */
    DIRECTIVE_ARMED,
    /** An ending is confirmed; the subject is the ending. */
    DIRECTIVE_CHOSEN,
    /** After an ending, the ship comes into a frontier system; the subject is the ending. */
    POSTGAME_ARRIVAL,
    /** After Rewrite, the Choir is harmed in the frontier and the Void comes for the ship. */
    CHOIR_AVENGED,
    /** The ship first stays near the eldest at WR-104. */
    ELDEST_NEAR,
    /** The eldest is a third, then two thirds, of the way through listening; the subject is ONE_THIRD or TWO_THIRDS. */
    ELDEST_LISTENING,
    /** The eldest decides; the subject is STIR or CLOSED. */
    ELDEST_DECIDED,
    /** Just after the eldest decides, a last word from those who mattered in the ending; the subject is the ending. */
    ELDEST_FAREWELL,
    /** A story mission is offered; the subject is its id. */
    MISSION_OFFERED,
    /** A story mission is taken, or taken up again; the subject is its id. */
    MISSION_TAKEN,
    /** One of a story mission's choices is made; the subject is the mission's id, a dot and the option's id. */
    MISSION_CHOICE,
    /** A story mission is done; the subject is its id. */
    MISSION_DONE,
    /** Between THE CODES and the ending, Holdout standing fell below what Rewrite needs; the subject is HOLDOUTS. */
    REWRITE_SLIPPING;

    /** Subjects for where something happened. */
    public static final String CORE = "CORE";
    public static final String FRONTIER = "FRONTIER";

    /** Subjects for how hostiles came: after the drones, as an announced raid, close round the ship, or roaming. */
    public static final String SQUAD = "SQUAD";
    public static final String RAID = "RAID";
    public static final String AMBUSH = "AMBUSH";
    public static final String PATROL = "PATROL";

    public static String place(boolean core) {
        return core ? CORE : FRONTIER;
    }
}
