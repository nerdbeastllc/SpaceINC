package spaceinc.combat.hostiles;

import spaceinc.config.FrontierRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.ship.WarpDrive;

/**
 * Hostiles that pin the ship down: a tackler within its scramble range stops the warp
 * drive and keeps the ship from jumping, by gate or by drive, until it is driven off.
 */
public final class Tackle {
    private Tackle() {}

    /** The nearest tackler that has the ship's drives scrambled, or null. */
    static Hostile scrambler(GameState s) {
        double range = FrontierRules.get().tactics().scrambleKm();
        Hostile best = null;
        for (Hostile h : s.combat.hostiles.all()) {
            double distance = h.position.distance(s.ship.position);
            if (h.role() == HostileRules.Role.TACKLER && h.isThreat() && distance <= range) {
                range = distance;
                best = h;
            }
        }
        return best;
    }

    /** Why the ship may not warp or jump now, or null if nothing scrambles its drives. */
    public static String refusal(GameState s) {
        Hostile h = scrambler(s);
        return h == null ? null : "DRIVES SCRAMBLED BY " + h.name();
    }

    /** Drops the ship out of warp while a tackler has it scrambled. */
    public static void update(GameState s) {
        if (!s.ship.isWarping()) return;
        String scrambled = refusal(s);
        if (scrambled != null) WarpDrive.shutDown(s, scrambled);
    }
}
