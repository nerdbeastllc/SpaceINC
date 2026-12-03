package spaceinc.story;

/** How a faction sees the company, from worst to best. */
public enum StandingBand {
    HOSTILE,
    UNFRIENDLY,
    NEUTRAL,
    FRIENDLY,
    ALLIED;

    /** True if this band is the given one or better. */
    public boolean atLeast(StandingBand band) {
        return compareTo(band) >= 0;
    }
}
