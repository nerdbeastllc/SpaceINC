package spaceinc.discovery;

import spaceinc.config.DiscoveryRules;
import spaceinc.game.GameState;

/** Holding V near a signal: when the scan completes, the site is identified. */
public final class SurveyScan {
    static final String RANGE_STAT = "surveyRange";
    static final String SPEED_STAT = "surveySpeed";

    private Site scanning;
    private double share;
    private boolean held;

    /** The signal being scanned, or null. */
    public Site scanning() {
        return scanning;
    }

    /** How far the scan has got, from 0 to 1. */
    public double share() {
        return share;
    }

    /** How close the ship must be, in km, with any survey scanner fitted. */
    public static double range(GameState s, DiscoveryRules rules) {
        return rules.scan().range() * (1.0 + s.ship.fitting.sumStat(RANGE_STAT));
    }

    /** How long a scan takes, in seconds, with any survey scanner fitted. */
    public static double seconds(GameState s, DiscoveryRules rules) {
        return rules.scan().seconds() / (1.0 + s.ship.fitting.sumStat(SPEED_STAT));
    }

    void update(GameState s, Discoveries d, boolean keyDown, double dt) {
        if (!keyDown) {
            stop();
            held = false;
            return;
        }
        Site near = d.sites.nearestSignal(s, range(s, d.rules));
        if (near == null) {
            if (!held) s.setStatus(String.format("NO SIGNAL WITHIN %.0f KM TO SCAN", range(s, d.rules)));
            held = true;
            stop();
            return;
        }
        held = true;
        if (near != scanning) {
            scanning = near;
            share = 0.0;
        }
        share += dt / seconds(s, d.rules);
        if (share >= 1.0) {
            stop();
            d.found(s, near);
        }
    }

    private void stop() {
        scanning = null;
        share = 0.0;
    }
}
