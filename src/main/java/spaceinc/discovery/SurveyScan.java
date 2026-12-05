package spaceinc.discovery;

import spaceinc.config.DiscoveryRules;
import spaceinc.game.GameState;
import spaceinc.world.Bodies;

/**
 * Holding V: near a signal, a scan that identifies its site; else, with a planet or moon targeted and
 * close enough, a survey of that body.
 */
public final class SurveyScan {
    static final String RANGE_STAT = "surveyRange";
    static final String SPEED_STAT = "surveySpeed";

    private Site scanning;
    private String surveying;
    private double share;
    private boolean held;

    /** The signal being scanned, or null. */
    public Site scanning() {
        return scanning;
    }

    /** The planet or moon being surveyed, or null. */
    public String surveying() {
        return surveying;
    }

    /** True while a scan or a survey runs. */
    public boolean active() {
        return scanning != null || surveying != null;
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

    /** How long a survey of a body takes, in seconds. */
    public static double surveySeconds(GameState s, Discoveries d) {
        return seconds(s, d.rules) * d.surveys.rules.survey().secondsFactor();
    }

    void update(GameState s, Discoveries d, boolean keyDown, double dt) {
        if (!keyDown) {
            stop();
            held = false;
            return;
        }
        Site near = d.sites.nearestSignal(s, range(s, d.rules));
        if (near != null) {
            scanSite(s, d, near, dt);
            return;
        }
        Bodies.Body body = targetBody(s);
        String problem = body == null ? noSignal(s, d) : problem(s, d, body);
        if (problem != null) {
            if (!held) s.setStatus(problem);
            held = true;
            stop();
            return;
        }
        surveyBody(s, d, body, dt);
    }

    private void scanSite(GameState s, Discoveries d, Site near, double dt) {
        held = true;
        if (near != scanning) restart(near, null);
        if (advance(dt, seconds(s, d.rules))) d.found(s, near);
    }

    private void surveyBody(GameState s, Discoveries d, Bodies.Body body, double dt) {
        held = true;
        if (!body.name().equals(surveying)) restart(null, body.name());
        if (advance(dt, surveySeconds(s, d))) d.surveyed(s, body);
    }

    private void restart(Site site, String body) {
        scanning = site;
        surveying = body;
        share = 0.0;
    }

    /** @return true when the scan completes, which stops it */
    private boolean advance(double dt, double seconds) {
        share += dt / seconds;
        if (share < 1.0) return false;
        stop();
        return true;
    }

    /** The targeted planet or moon here, or null. */
    static Bodies.Body targetBody(GameState s) {
        if (s.selectedTarget == null || s.selectedTarget.site != null) return null;
        return Bodies.find(s.starSystem, s.selectedTarget.name);
    }

    private static String noSignal(GameState s, Discoveries d) {
        return String.format("NO SIGNAL WITHIN %.0f KM TO SCAN · TARGET A PLANET OR MOON TO SURVEY IT", range(s, d.rules));
    }

    /** Why this body cannot be surveyed now, or null if it can. */
    static String problem(GameState s, Discoveries d, Bodies.Body body) {
        if (d.surveys.isSurveyed(s.currentSystemId, body.name())) return body.name() + " IS ALREADY SURVEYED";
        double reach = body.radius() + range(s, d.rules);
        if (body.position().distance(s.ship.position) > reach) {
            return String.format("FLY WITHIN %.0f KM OF %s TO SURVEY IT", reach, body.name());
        }
        return null;
    }

    private void stop() {
        scanning = null;
        surveying = null;
        share = 0.0;
    }
}
