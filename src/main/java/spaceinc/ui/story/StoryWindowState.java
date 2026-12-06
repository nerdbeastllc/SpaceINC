package spaceinc.ui.story;

/** Which story and company windows are open, and how far the comms log is scrolled. */
public final class StoryWindowState {
    public boolean logOpen;
    /** Messages scrolled past at the top of the comms log. */
    public int logScroll;
    public boolean factionsOpen;
    /** The induction's SKIP was clicked once: a second click skips. */
    public boolean skipArmed;
    /** The contracts window: the company's contracts, and a station's board. */
    public boolean contractsOpen;
    /** The station whose board the contracts window shows, or null for none. */
    public String boardStationId;
    /** The contract whose ABANDON was clicked once, by id; 0 for none. A second click abandons it. */
    public int abandonArmed;
    /** The card where the company's name and livery are chosen. */
    public boolean companyCardOpen;
    /** The name being typed on the company card. */
    public String nameInput = "";
    /** The Archive window, the chain it shows (by index) and the entry being read, or null. */
    public boolean archiveOpen;
    public int archiveChain;
    public String archiveEntry;
    /** The gate window: the system of the well a jump gate is being begun on, or null when closed. */
    public String gateFrom;
    /** The living well whose LINK was clicked once, by system; a second click builds. */
    public String gateArmed;
    /** The DIRECTIVE window, opened by hailing the relay once the Foundry has fallen. */
    public boolean directiveOpen;
    /** The ending whose button was clicked once, by name; a second click chooses it. */
    public String directiveArmed;
    /** The epilogue card shown once an ending is chosen, by index; -1 when closed. */
    public int epilogueCard = -1;
    /** The prologue card shown at the start of a STORY game, by index; -1 when closed. */
    public int prologueCard = -1;
    /** The prologue is being seen for the first time, not replayed: skipping it still greets the player. */
    public boolean prologueFirst;

    /** True if any of these windows is open. */
    public boolean anyOpen() {
        return logOpen || factionsOpen || contractsOpen || companyCardOpen || archiveOpen || gateFrom != null
            || directiveOpen || epilogueCard >= 0 || prologueCard >= 0;
    }

    /** True while the player is typing on the company card, so keys do not fly the ship. */
    public boolean typing() {
        return companyCardOpen;
    }

    public void closeAll() {
        logOpen = false;
        factionsOpen = false;
        contractsOpen = false;
        companyCardOpen = false;
        archiveOpen = false;
        abandonArmed = 0;
        gateFrom = null;
        gateArmed = null;
        directiveOpen = false;
        directiveArmed = null;
        epilogueCard = -1;
        prologueCard = -1;
        prologueFirst = false;
    }
}
