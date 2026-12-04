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
    HANGAR_STORED;

    /** Subjects for where something happened. */
    public static final String CORE = "CORE";
    public static final String FRONTIER = "FRONTIER";

    public static String place(boolean core) {
        return core ? CORE : FRONTIER;
    }
}
