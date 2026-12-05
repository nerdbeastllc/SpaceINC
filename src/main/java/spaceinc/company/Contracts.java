package spaceinc.company;

import spaceinc.config.CompanyRules;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.PlayerStructure;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The company's contracts: the boards at the stations, the contracts it holds, and how many it
 * has completed. A contract is paid when its goal is met, and fails when its time runs out.
 */
public final class Contracts {
    private final CompanyRules.Contracts rules;
    private final ContractMaker maker;
    private final Random random;
    private final Map<String, ContractBoard> boards = new LinkedHashMap<>();
    private final List<Contract> held = new ArrayList<>();
    private int completed;
    private int nextId = 1;

    public Contracts(CompanyRules.Contracts rules, Random random) {
        this.rules = rules;
        this.random = random;
        this.maker = new ContractMaker(rules, random);
    }

    public List<Contract> held() {
        return Collections.unmodifiableList(held);
    }

    public int completed() {
        return completed;
    }

    public int most() {
        return rules.tracked();
    }

    public CompanyRules.Poster poster(String key) {
        return rules.poster(key);
    }

    /** Back to a game's start, or to what a save kept. */
    void restore(List<Contract> contracts, int completedCount, int next) {
        boards.clear();
        held.clear();
        held.addAll(contracts);
        completed = completedCount;
        nextId = Math.max(1, next);
    }

    int nextId() {
        return nextId;
    }

    /** A station's board, brought up to date: offers replaced as time has passed. */
    public ContractBoard board(GameState s, String stationId) {
        ContractBoard board = boards.computeIfAbsent(stationId, id -> newBoard(s, id));
        refresh(s, board);
        return board;
    }

    private ContractBoard newBoard(GameState s, String stationId) {
        int[] size = rules.boardSize();
        ContractBoard board = new ContractBoard(ContractPlaces.of(s, stationId), size[0] + random.nextInt(size[1] - size[0] + 1));
        while (board.offers.size() < board.size && post(s, board)) {
            // Fill the board.
        }
        board.nextRefresh = s.playClock.seconds() + rules.refreshMinutes() * 60.0;
        return board;
    }

    /** One offer is replaced each refresh; after a long absence, at most a whole board's worth. */
    private void refresh(GameState s, ContractBoard board) {
        double now = s.playClock.seconds();
        for (int i = 0; i <= board.size && now >= board.nextRefresh; i++) {
            if (board.offers.size() >= board.size) board.offers.remove(0);
            post(s, board);
            board.nextRefresh += rules.refreshMinutes() * 60.0;
        }
        if (now >= board.nextRefresh) board.nextRefresh = now + rules.refreshMinutes() * 60.0;
    }

    private boolean post(GameState s, ContractBoard board) {
        ContractTerms terms = maker.make(board.place, s.company.rank(), nextId, s.company.name());
        if (terms == null) return false;
        nextId++;
        board.offers.add(terms);
        return true;
    }

    /** Takes an offer from a board. @return what the status line says */
    public String accept(GameState s, ContractBoard board, ContractTerms terms) {
        if (!ContractStations.inRange(s, board.stationId)) return ContractStations.tooFar(board.stationId);
        if (held.size() >= rules.tracked()) return "THE COMPANY HOLDS " + rules.tracked() + " CONTRACTS. FINISH OR ABANDON ONE FIRST";
        if (!board.take(terms)) return "THAT CONTRACT IS NO LONGER ON OFFER";
        held.add(new Contract(terms, s.playClock.seconds() + terms.minutes() * 60.0, 0, false));
        StoryEvents.raise(s, StoryEvent.CONTRACT_ACCEPTED, terms.poster());
        return "CONTRACT ACCEPTED: " + Contract.goal(terms);
    }

    /**
     * Hands over what the hold has toward a delivery, at the station it is for.
     *
     * @return what the status line says
     */
    public String deliver(GameState s, Contract contract) {
        if (!held.contains(contract) || !contract.terms.type().handsIn()) return "NOTHING TO DELIVER";
        if (!ContractStations.inRange(s, contract.terms.stationId())) return ContractStations.tooFar(contract.terms.stationId());
        int moved = take(s.ship.inventory, contract.terms.target(), contract.remaining());
        if (moved == 0) return "NO " + Contract.itemName(contract.terms.target()) + " IN THE HOLD";
        contract.progress += moved;
        if (contract.isDone()) return complete(s, contract);
        return "DELIVERED " + moved + " " + Contract.itemName(contract.terms.target()) + " · " + contract.remaining() + " TO GO";
    }

    private static int take(ShipInventory hold, String itemId, int most) {
        int moved = 0;
        for (ShipInventory.CargoItem stack : List.copyOf(hold.items)) {
            if (moved >= most || !stack.id.equals(itemId)) continue;
            int units = Math.min(stack.count, most - moved);
            hold.removeUnits(stack, units);
            moved += units;
        }
        return moved;
    }

    /** Gives up a contract, as if it had failed. */
    public void abandon(GameState s, Contract contract) {
        if (held.remove(contract)) fail(s, contract, "CONTRACT ABANDONED: ");
    }

    /** Fails contracts whose time is up, and has LEDGER warn about any running short. */
    public void update(GameState s) {
        double now = s.playClock.seconds();
        for (Contract c : List.copyOf(held)) {
            if (now >= c.deadline) {
                held.remove(c);
                fail(s, c, "CONTRACT FAILED: ");
            } else if (!c.warned && c.deadline - now <= rules.warnMinutes() * 60.0) {
                c.warned = true;
                StoryEvents.raise(s, StoryEvent.CONTRACT_EXPIRING, c.terms.poster());
            }
        }
    }

    /** A kill, a destroyed outpost or an identified site counts toward the contracts it meets. */
    public void heard(GameState s, StoryEvent event, String subject) {
        CompanyRules.Type type = switch (event) {
            case HOSTILE_KILLED -> CompanyRules.Type.BOUNTY;
            case OUTPOST_DESTROYED -> CompanyRules.Type.OUTPOST;
            case SITE_FOUND, BODY_SURVEYED -> CompanyRules.Type.SURVEY;
            default -> null;
        };
        if (type == null) return;
        for (Contract c : List.copyOf(held)) {
            if (c.terms.type() == type && counts(c.terms, subject, s.currentSystemId)) progress(s, c);
        }
    }

    /** A bounty's kill must be of its faction, in its system; a survey's site must be in the system surveyed. */
    private static boolean counts(ContractTerms t, String subject, String here) {
        return switch (t.type()) {
            case SURVEY -> t.target().equals(here);
            case OUTPOST -> t.systemId().equals(here);
            default -> t.target().equals(subject) && t.systemId().equals(here);
        };
    }

    /** A finished structure meets a construction contract for its type in its system. */
    public void built(GameState s, PlayerStructure structure) {
        for (Contract c : List.copyOf(held)) {
            boolean fits = c.terms.type() == CompanyRules.Type.CONSTRUCTION && c.terms.target().equals(structure.type.name())
                && c.terms.systemId().equals(structure.systemId);
            if (fits) progress(s, c);
        }
    }

    private void progress(GameState s, Contract c) {
        c.progress++;
        if (c.isDone()) s.setStatus(complete(s, c));
        else s.setStatus("CONTRACT: " + c.objective());
    }

    private String complete(GameState s, Contract c) {
        return complete(s, c, c.terms.pay());
    }

    private String complete(GameState s, Contract c, int pay) {
        held.remove(c);
        completed++;
        s.credits += pay;
        CompanyRules.Poster poster = rules.poster(c.terms.poster());
        if (poster.faction() != null) StoryEvents.standing(s, poster.faction(), c.terms.standing());
        StoryEvents.raise(s, StoryEvent.CONTRACT_COMPLETED, c.terms.poster() + "_" + c.terms.size());
        return String.format("CONTRACT COMPLETE: +%,d CR", pay);
    }

    /**
     * An ESCORT contract's convoy is over: met if any freighter arrived, paid for those that did;
     * failed if none did.
     */
    public void escorted(GameState s, int contractId, int arrived) {
        Contract c = held.stream().filter(h -> h.terms.id() == contractId).findFirst().orElse(null);
        if (c == null) return;
        if (arrived <= 0) {
            held.remove(c);
            fail(s, c, "CONTRACT FAILED: ");
            return;
        }
        c.progress = Math.min(arrived, c.terms.amount());
        int pay = (int) Math.round((double) c.terms.pay() * c.progress / c.terms.amount());
        s.setStatus(complete(s, c, pay));
    }

    private void fail(GameState s, Contract c, String what) {
        CompanyRules.Poster poster = rules.poster(c.terms.poster());
        if (poster.faction() != null) StoryEvents.standing(s, poster.faction(), -rules.failStanding());
        StoryEvents.raise(s, StoryEvent.CONTRACT_FAILED, c.terms.poster());
        s.setStatus(what + Contract.goal(c.terms));
    }
}
