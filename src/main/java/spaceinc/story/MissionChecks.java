package spaceinc.story;

import spaceinc.config.CampaignRules;
import spaceinc.config.DirectiveRules;
import spaceinc.config.DiscoveryRules;
import spaceinc.config.WellRules;
import spaceinc.directive.Directive;
import spaceinc.directive.Relay;
import spaceinc.discovery.Site;
import spaceinc.game.GameState;
import spaceinc.world.GalaxyMap;

import org.joml.Vector3f;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/** What the goals story missions add read from the game, kept apart so each goal stays one line. */
final class MissionChecks {
    static final List<String> SITES = List.of("RELAY", "ELDEST", "WELL", "HERD", "STATION", "DARK_OUTPOST");
    static final String ANY = "ANY";
    static final List<String> ENDINGS = Stream.concat(Stream.of(ANY),
        Arrays.stream(DirectiveRules.Ending.values()).map(Enum::name)).toList();
    static final String STIR = "STIR";
    static final String CLOSED = "CLOSED";
    /** Km from a well's centre that counts as near it. */
    static final float WELL_KM = 60f;
    /** Km from a dark outpost that counts as near it. */
    static final float DARK_KM = 30f;

    private MissionChecks() {}

    /** True if the ship is near a site of this kind in the system it is in. */
    static boolean near(GameState s, String site) {
        return switch (site) {
            case "RELAY" -> Relay.isNear(s);
            case "ELDEST" -> s.directive.eldest.isNear(s);
            case "WELL" -> nearWell(s);
            case "HERD" -> s.choir.herd() != null && s.choir.shedIn(s) >= 0.0;
            case "DARK_OUTPOST" -> nearDark(s);
            default -> GoalChecks.inTradeRange(s, false);
        };
    }

    private static boolean nearWell(GameState s) {
        WellRules.Well well = s.wells.here(s);
        return well != null && s.ship.position.distance(well.position()) <= WELL_KM;
    }

    private static boolean nearDark(GameState s) {
        Vector3f dark = s.combat.outposts.darkHere(s);
        return dark != null && s.ship.position.distance(dark) <= DARK_KM;
    }

    /** True if standing with the faction is at the band or better; the target is FACTION:BAND. */
    static boolean standingAtLeast(GameState s, String target) {
        String[] parts = target.split(":", 2);
        return s.story.reputation.band(parts[0]).atLeast(StandingBand.valueOf(parts[1]));
    }

    /** True if the Directive is settled, by this ending or by ANY, at least this many minutes ago. */
    static boolean ending(GameState s, String target, double minutes) {
        Directive d = s.directive;
        boolean chosen = d.isSettled() && (ANY.equals(target) || d.ending().name().equals(target));
        return chosen && s.playClock.seconds() - d.chosenAt() >= minutes * 60.0;
    }

    /** True if the option was chosen at a mission's step; the target is MISSION.step.OPTION. */
    static boolean chose(GameState s, String target) {
        String[] parts = target.split("\\.", 3);
        return parts[2].equals(s.story.missions.choice(parts[0], parts[1]));
    }

    static String problemWithChoice(String target) {
        return target != null && target.split("\\.", 3).length == 3 ? null : "must be MISSION.step.OPTION, such as CLAIMS.rights.HOLDOUTS";
    }

    /** True if the eldest has decided, either way when the target is null, else STIR or CLOSED. */
    static boolean eldestDecided(GameState s, String target) {
        var eldest = s.directive.eldest;
        if (!eldest.hasDecided()) return false;
        return target == null || eldest.wellsStir() == STIR.equals(target);
    }

    /** Structures the company has finished building. */
    static int structuresBuilt(GameState s) {
        return (int) s.playerStructures.stream().filter(ps -> !ps.proto).count();
    }

    /** True if the tour with this id is done or was skipped. */
    static boolean tourOver(GameState s, String tourId) {
        Induction tour = s.story.tours.get(tourId);
        return tour != null && (tour.status() == Induction.Status.DONE || tour.status() == Induction.Status.SKIPPED);
    }

    /** True if the site with this id has come at least this far: FOUND, or SALVAGED. */
    static boolean siteAtLeast(GameState s, String siteId, Site.State state) {
        Site site = s.discoveries.sites.site(siteId);
        return site != null && site.state().compareTo(state) >= 0;
    }

    static String problemWithSite(String target) {
        return target != null && DiscoveryRules.get().site(target) != null ? null : "is " + target + ", which is not a site";
    }

    static String problemWithSystem(String target) {
        boolean known = target != null && new GalaxyMap().systems.stream().anyMatch(n -> n.id.equals(target));
        return known ? null : "is " + target + ", which is not a system";
    }

    static String problemWithStanding(String target) {
        String[] parts = target == null ? new String[0] : target.split(":", 2);
        if (parts.length != 2) return "must be FACTION:BAND, such as HOLDOUTS:FRIENDLY";
        boolean band = Arrays.stream(StandingBand.values()).anyMatch(b -> b.name().equals(parts[1]));
        return band ? null : "names " + parts[1] + ", which is not a standing band";
    }

    static String problemWithCampaign(String target) {
        return target != null && CampaignRules.get().campaign(target) != null ? null : "is " + target + ", which is not a campaign";
    }
}
