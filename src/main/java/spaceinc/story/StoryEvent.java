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
    SCANNER_FITTED;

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
