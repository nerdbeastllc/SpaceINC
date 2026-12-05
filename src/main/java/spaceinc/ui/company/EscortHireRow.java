package spaceinc.ui.company;

import spaceinc.combat.allies.EscortHire;
import spaceinc.company.ContractStations;
import spaceinc.config.AllyRules;
import spaceinc.config.ReputationRules;
import spaceinc.config.StationRules;
import spaceinc.game.GameState;
import spaceinc.story.StandingBand;
import spaceinc.ui.hud.HudOverlay;

import java.util.Locale;

/** The escorts a station's owner hires out, a service on its contract board for its friends. */
final class EscortHireRow {
    private EscortHireRow() {}

    /** Adds the row if the station's owner hires out escorts. */
    static void add(Page page, GameState s, String stationId) {
        String owner = StationRules.get().owner(stationId);
        if (!AllyRules.get().escorts().offeredBy(owner)) return;
        String name = ReputationRules.get().factions().get(owner).name();
        if (!s.story.reputation.band(owner).atLeast(StandingBand.FRIENDLY)) {
            page.text("SERVICE · ESCORTS: THE " + name + " HIRE THEM OUT ONLY TO FRIENDS", 1.25f, HudOverlay.MUTED).gap(4f);
            return;
        }
        page.button(0, label(s, owner), HudOverlay.CYAN, w -> hire(w, stationId, owner));
        AllyRules.Escorts rules = AllyRules.get().escorts();
        page.text(String.format(Locale.ROOT, "SERVICE · %d %sS FLY WITH YOU FOR %.0f H AND FIGHT RAIDERS NEAR YOU",
            rules.ships(), AllyRules.get().hull(owner).name(), rules.hours()), 1.25f, HudOverlay.WHITE).gap(4f);
    }

    /** "ESCORTS: 15,000 CR", or how long the running hire has left. */
    static String label(GameState s, String owner) {
        EscortHire hire = s.combat.allies.escorts;
        if (hire.faction() == null) return String.format(Locale.ROOT, "ESCORTS: %,d CR", EscortHire.fee(s, owner));
        return String.format(Locale.ROOT, "ESCORTS: %d MIN", (long) Math.ceil(hire.secondsLeft(s) / 60.0));
    }

    private static void hire(GameState s, String stationId, String owner) {
        if (!ContractStations.inRange(s, stationId)) {
            s.setStatus("APPROACH THE STATION TO HIRE ESCORTS");
            return;
        }
        s.setStatus(s.combat.allies.escorts.hire(s, owner));
    }
}
