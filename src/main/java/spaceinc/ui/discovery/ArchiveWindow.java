package spaceinc.ui.discovery;

import spaceinc.config.DiscoveryRules;
import spaceinc.config.ItemCatalog;
import spaceinc.discovery.Archive;
import spaceinc.game.GameState;
import spaceinc.ui.company.Page;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.story.StoryWindowState;
import spaceinc.ui.story.TextWrap;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Archive (U): LEDGER's Halcyon memory, chain by chain. Decrypted entries can be read;
 * encrypted ones give a hint of where to look.
 */
public final class ArchiveWindow {
    static final float WIDTH = 940f;
    static final float TOP = 60f;
    static final String TITLE = "ARCHIVE";
    static final String NO_ARCHIVE = "THE ARCHIVE IS PART OF STORY MODE";
    static final String HINT = "U OR ESC TO CLOSE";
    static final float TEXT = 1.25f;
    static final float SMALL = 1.15f;
    /** Chain buttons in one row: five fit across the window. */
    static final int CHAINS_PER_ROW = 5;
    /** The height of a row of chain buttons. */
    static final float CHAIN_ROW = 32f;

    private ArchiveWindow() {}

    /** U: opens or closes the Archive; FREE PLAY has none, and says so. */
    public static void toggle(GameState s) {
        if (!s.mode.hasStory()) {
            s.setStatus(NO_ARCHIVE);
            return;
        }
        StoryWindowState w = s.storyWindows;
        boolean open = !w.archiveOpen;
        w.closeAll();
        w.archiveOpen = open;
    }

    public static void draw(HudOverlay hud, GameState s) {
        if (s.storyWindows.archiveOpen) page(s).draw(hud, TITLE, HINT);
    }

    /** A click while the window is open. @return true if it was on the window */
    public static boolean click(GameState s, float x, float y) {
        if (!s.storyWindows.archiveOpen) return false;
        Page page = page(s);
        if (!page.area().contains(x, y)) return false;
        page.press(s, x, y);
        return true;
    }

    static DiscoveryRules.Chain chain(GameState s) {
        List<DiscoveryRules.Chain> chains = s.discoveries.archive.rules().chains();
        return chains.get(Math.floorMod(s.storyWindows.archiveChain, chains.size()));
    }

    static Page page(GameState s) {
        Page page = new Page((s.winWidth - WIDTH) * 0.5f, TOP, WIDTH).gap(34f);
        Archive archive = s.discoveries.archive;
        chainButtons(page, archive);
        page.text(archive.unlockedCount() + " ENTRIES DECRYPTED", TEXT, HudOverlay.MUTED).gap(Page.GAP);
        DiscoveryRules.Chain chain = chain(s);
        page.text(chain.name() + " · " + archive.unlockedIn(chain) + " / " + Archive.neededIn(chain), 1.4f, HudOverlay.GOLD);
        page.text("REWARD: " + reward(chain.reward()) + (archive.isComplete(chain) ? " · PAID" : ""), SMALL, HudOverlay.MUTED).gap(Page.GAP);
        List<DiscoveryRules.Entry> listed = archive.listed(s, chain);
        for (int i = 0; i < listed.size(); i++) entryRow(page, s, i + 1, listed.get(i));
        reading(page, s, chain);
        return page;
    }

    /** The chains' buttons, in rows of CHAINS_PER_ROW so they stay inside the window. */
    private static void chainButtons(Page page, Archive archive) {
        List<DiscoveryRules.Chain> chains = archive.rules().chains();
        for (int i = 0; i < chains.size(); i++) {
            int index = i;
            int inRow = Math.min(CHAINS_PER_ROW, chains.size() - i / CHAINS_PER_ROW * CHAINS_PER_ROW);
            String label = chains.get(i).name().replaceFirst("^THE ", "");
            page.button(inRow - 1 - i % CHAINS_PER_ROW, label, HudOverlay.CYAN, w -> pickChain(w, index));
            if (i % CHAINS_PER_ROW == CHAINS_PER_ROW - 1 && i < chains.size() - 1) page.gap(CHAIN_ROW);
        }
    }

    private static void pickChain(GameState s, int index) {
        s.storyWindows.archiveChain = index;
        s.storyWindows.archiveEntry = null;
    }

    private static void entryRow(Page page, GameState s, int number, DiscoveryRules.Entry e) {
        if (!s.discoveries.archive.isUnlocked(e.id())) {
            page.text(number + ". [ENCRYPTED] · " + e.hint().toUpperCase(Locale.ROOT), TEXT, HudOverlay.MUTED);
            return;
        }
        boolean open = e.id().equals(s.storyWindows.archiveEntry);
        page.button(0, open ? "CLOSE" : "READ", HudOverlay.GREEN, w -> w.storyWindows.archiveEntry = open ? null : e.id());
        page.text(number + ". " + e.title().toUpperCase(Locale.ROOT) + " · " + e.date(), TEXT, open ? HudOverlay.GOLD : HudOverlay.WHITE).gap(6f);
    }

    /** The entry being read, under the list. */
    private static void reading(Page page, GameState s, DiscoveryRules.Chain chain) {
        DiscoveryRules.Entry e = chain.entries().stream()
            .filter(x -> x.id().equals(s.storyWindows.archiveEntry) && s.discoveries.archive.isUnlocked(x.id()))
            .findFirst().orElse(null);
        if (e == null) return;
        page.gap(Page.GAP).text(e.source().toUpperCase(Locale.ROOT), SMALL, HudOverlay.CYAN);
        for (String paragraph : e.text()) {
            for (String line : TextWrap.lines(paragraph, page.chars(TEXT, false))) page.text(line, TEXT, HudOverlay.WHITE);
            page.gap(6f);
        }
    }

    /** "40,000 CR, BP: RAILGUN MK II". */
    static String reward(DiscoveryRules.Reward r) {
        List<String> parts = new ArrayList<>();
        if (r.credits() > 0) parts.add(String.format(Locale.ROOT, "%,d CR", r.credits()));
        if (r.blueprint() != null) parts.add(ItemCatalog.get().items.get(r.blueprint()).name);
        if (r.faction() != null) parts.add(String.format(Locale.ROOT, "%s STANDING +%.0f", r.faction(), r.standing()));
        return String.join(", ", parts);
    }
}
