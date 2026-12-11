package spaceinc.ship;

import spaceinc.combat.threat.SystemAlert;
import spaceinc.game.GameState;
import spaceinc.game.Peril;

/**
 * CALL FOR TOW, on the ship's card: towed to the nearest station, or home, for the rescue's share of
 * the credits, with the cargo kept and the hydrogen tank filled. Like any tow, it leaves the system
 * it was called from alone for a while. It is the reward for asking before the ship is stranded. Not while hostiles are attacking, and it has to be asked for twice.
 */
public final class TowCall {
    /** Seconds a first click waits for the second. */
    static final double CONFIRM_SECONDS = 10.0;

    private TowCall() {}

    /** Why the ship cannot call a tow now, or null when it can. */
    public static String refusal(GameState s) {
        if (s.peril != Peril.NONE) return "THE SHIP CANNOT CALL A TOW NOW";
        if (SystemAlert.of(s) == SystemAlert.UNDER_ATTACK) return "NO TUG WILL COME WHILE HOSTILES ARE ATTACKING";
        return null;
    }

    /** The first click asks; a second click within a few seconds calls the tow. */
    public static void ask(GameState s) {
        String refusal = refusal(s);
        if (refusal != null) {
            s.setStatus(refusal);
            return;
        }
        double now = s.playClock.seconds();
        if (s.towAskedAt >= 0.0 && now - s.towAskedAt <= CONFIRM_SECONDS) {
            call(s);
            return;
        }
        s.towAskedAt = now;
        s.setStatus("CALL FOR TOW: " + SurvivalController.rescueFee(s) + " CR, CARGO KEPT. CLICK AGAIN TO CONFIRM");
    }

    static void call(GameState s) {
        int fee = SurvivalController.rescueFee(s);
        s.credits -= fee;
        s.towAskedAt = -1.0;
        s.combat.threat.grantGrace(s.currentSystemId, s.playClock.seconds());
        String place = SurvivalController.towToStation(s);
        s.ship.tanks.setLevel(ShipTanks.Tank.HYDROGEN, 1.0);
        s.setStatus("TOWED TO " + place + " FOR " + fee + " CR. YOUR CARGO IS STILL ABOARD");
    }
}
