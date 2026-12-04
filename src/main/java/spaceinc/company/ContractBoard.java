package spaceinc.company;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One station's contract board: the contracts on offer, and when the next one is replaced.
 * Boards are not saved; a loaded game posts fresh ones.
 */
public final class ContractBoard {
    public final String stationId;
    final ContractMaker.Place place;
    final List<ContractTerms> offers = new ArrayList<>();
    /** Play time when one offer is next replaced. */
    double nextRefresh;
    /** How many offers this board keeps up. */
    final int size;

    ContractBoard(ContractMaker.Place place, int size) {
        this.stationId = place.stationId();
        this.place = place;
        this.size = size;
    }

    public List<ContractTerms> offers() {
        return Collections.unmodifiableList(offers);
    }

    /** The posting company is the Federation's, or an independent broker's: CORE or FRONTIER boards. */
    public boolean isCore() {
        return place.core();
    }

    public String systemId() {
        return place.systemId();
    }

    /** Takes an offer off the board. @return true if it was there */
    boolean take(ContractTerms terms) {
        return offers.remove(terms);
    }
}
