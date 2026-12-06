package spaceinc.ui.company;

import spaceinc.company.Company;
import spaceinc.company.Contract;
import spaceinc.company.ContractBoard;
import spaceinc.company.ContractStations;
import spaceinc.company.ContractTerms;
import spaceinc.config.CompanyRules;
import spaceinc.game.GameState;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.story.StoryWindowState;
import spaceinc.ui.story.TextWrap;

import java.util.Locale;

/**
 * The contracts window (H, or CONTRACTS on a Trade Exchange's card): the company and its rank,
 * its campaign, the board of the station it was opened at, and the contracts the company holds.
 */
public final class ContractsWindow {
    static final float WIDTH = 900f;
    static final float TOP = 60f;
    static final String TITLE = "CONTRACTS";
    static final String HINT = "H OR ESC TO CLOSE";
    private static final float TEXT = 1.25f;

    private ContractsWindow() {}

    /** H: opens at the station the ship is trading with, if any, or closes. */
    public static void toggle(GameState s) {
        StoryWindowState w = s.storyWindows;
        if (w.contractsOpen) {
            w.contractsOpen = false;
            return;
        }
        openAt(s, s.activeStation == null ? null : s.activeStation.id);
    }

    /** Opens on a station's board; null shows only the company's own contracts. */
    public static void openAt(GameState s, String stationId) {
        StoryWindowState w = s.storyWindows;
        w.logOpen = false;
        w.factionsOpen = false;
        w.archiveOpen = false;
        w.contractsOpen = true;
        w.abandonArmed = 0;
        w.boardStationId = ContractStations.hasBoard(stationId) ? stationId : null;
    }

    public static void draw(HudOverlay hud, GameState s) {
        if (s.storyWindows.contractsOpen) page(s).draw(hud, TITLE, HINT);
    }

    /** A click while the window is open. @return true if it was on the window */
    public static boolean click(GameState s, float x, float y) {
        if (!s.storyWindows.contractsOpen) return false;
        Page page = page(s);
        if (!page.area().contains(x, y)) return false;
        page.press(s, x, y);
        return true;
    }

    static Page page(GameState s) {
        Page page = new Page((s.winWidth - WIDTH) * 0.5f, TOP, WIDTH).gap(34f);
        company(page, s);
        CampaignSection.add(page, s);
        board(page, s);
        held(page, s);
        return page;
    }

    private static void company(Page page, GameState s) {
        Company c = s.company;
        if (c.canChooseLivery()) page.button(0, "COMPANY", HudOverlay.GOLD, CompanyCard::open);
        if (s.mode.hasStory()) page.button(c.canChooseLivery() ? 1 : 0, "PROLOGUE", HudOverlay.CYAN, spaceinc.story.Prologue::replay);
        page.text(c.name() + " · RANK " + c.rank() + " " + c.rankName(), 1.45f, HudOverlay.GOLD);
        if (s.directive.isSettled()) {
            page.button(0, "EPILOGUE", HudOverlay.CYAN, spaceinc.directive.Epilogue::replay);
            page.text("THE DIRECTIVE: " + s.directive.rules.ending(s.directive.ending()).name(), TEXT, HudOverlay.CYAN);
        }
        page.text(RankText.next(s), TEXT, HudOverlay.MUTED).gap(Page.GAP);
    }

    private static void board(Page page, GameState s) {
        String stationId = s.storyWindows.boardStationId;
        if (ContractStations.here(s, stationId) == null) {
            page.text("TO SEE A BOARD, TARGET A TRADE EXCHANGE AND PRESS CONTRACTS ON ITS CARD.", TEXT, HudOverlay.MUTED).gap(Page.GAP);
            return;
        }
        ContractBoard board = s.company.contracts.board(s, stationId);
        String poster = board.isCore() ? "SOLAR FEDERATION" : "INDEPENDENT BROKERS";
        page.text("BOARD · " + ContractStations.here(s, stationId).name + " · POSTED BY " + poster, 1.35f, HudOverlay.CYAN);
        if (!ContractStations.inRange(s, stationId)) page.text("APPROACH WITHIN TRADING RANGE TO TAKE CONTRACTS.", TEXT, HudOverlay.MUTED);
        if (board.isCore()) patrolRow(page, s);
        EscortHireRow.add(page, s, stationId);
        if (board.offers().isEmpty()) page.text("NOTHING POSTED. CHECK BACK LATER.", TEXT, HudOverlay.MUTED);
        for (ContractTerms terms : board.offers()) offerRow(page, board, terms);
        page.gap(Page.GAP);
    }

    private static void patrolRow(Page page, GameState s) {
        page.button(0, PatrolHire.label(s), HudOverlay.CYAN, ContractsWindow::hirePatrols);
        page.text("SERVICE · FEDERATION PATROLS ANSWER RAIDERS HERE TWICE AS FAST FOR A FEW HOURS", TEXT, HudOverlay.WHITE).gap(4f);
    }

    private static void hirePatrols(GameState s) {
        String stationId = s.storyWindows.boardStationId;
        s.setStatus(ContractStations.inRange(s, stationId) ? PatrolHire.hire(s) : "APPROACH THE STATION TO HIRE PATROLS");
    }

    private static void offerRow(Page page, ContractBoard board, ContractTerms terms) {
        page.button(0, "ACCEPT", HudOverlay.GREEN, s -> s.setStatus(s.company.contracts.accept(s, board, terms)));
        page.text(Contract.goal(terms), TEXT, HudOverlay.GOLD);
        page.text(terms(terms), TEXT, HudOverlay.WHITE);
        for (String line : TextWrap.lines("\"" + terms.brief() + "\"", page.chars(1.15f, false))) {
            page.text(line, 1.15f, HudOverlay.MUTED);
        }
        page.gap(4f);
    }

    /** "PAY 12,400 CR · STANDING +3 · 45 MIN · LARGE", or "... · 8 H 20 MIN" for a longer contract. */
    static String terms(ContractTerms t) {
        String standing = t.standing() > 0 ? String.format(" · STANDING +%.0f", t.standing()) : "";
        String size = t.size() == CompanyRules.Size.LARGE ? " · LARGE" : "";
        String time = ContractPanel.duration(Math.round(t.minutes()));
        return String.format(Locale.ROOT, "PAY %,d CR%s · %s%s", t.pay(), standing, time, size);
    }

    private static void held(Page page, GameState s) {
        page.text("HELD · " + s.company.contracts.held().size() + " / " + s.company.contracts.most(), 1.35f, HudOverlay.CYAN);
        if (s.company.contracts.held().isEmpty()) page.text("NO CONTRACTS HELD.", TEXT, HudOverlay.MUTED);
        for (Contract c : s.company.contracts.held()) heldRow(page, s, c);
    }

    private static void heldRow(Page page, GameState s, Contract c) {
        boolean armed = s.storyWindows.abandonArmed == c.terms.id();
        page.button(0, armed ? "SURE? CLICK AGAIN" : "ABANDON", armed ? HudOverlay.GOLD : HudOverlay.MUTED, w -> abandon(w, c));
        if (c.terms.type().handsIn() && ContractStations.inRange(s, c.terms.stationId())) {
            page.button(1, "DELIVER", HudOverlay.GREEN, w -> w.setStatus(w.company.contracts.deliver(w, c)));
        }
        page.text(c.objective(), TEXT, HudOverlay.WHITE);
        page.text(String.format(Locale.ROOT, "PAY %,d CR · %s LEFT · %s", c.terms.pay(), ContractPanel.timeLeft(s, c),
            s.company.contracts.poster(c.terms.poster()).name()), 1.15f, HudOverlay.MUTED).gap(4f);
    }

    private static void abandon(GameState s, Contract c) {
        StoryWindowState w = s.storyWindows;
        if (w.abandonArmed != c.terms.id()) {
            w.abandonArmed = c.terms.id();
            return;
        }
        w.abandonArmed = 0;
        s.company.contracts.abandon(s, c);
    }
}
