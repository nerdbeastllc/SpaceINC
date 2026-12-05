package spaceinc.combat.allies;

import spaceinc.game.GameState;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The ships on the company's side besides its own: hired escorts, the Holdout militia, convoy
 * freighters and a campaign's wing, along with the Federation patrol, which keeps its own place in the combat world.
 */
public final class Allies {
    public final EscortHire escorts = new EscortHire();
    public final HoldoutMilitia militia = new HoldoutMilitia();
    public final Convoys convoys = new Convoys();
    public final CampaignWing wing = new CampaignWing();
    /** After Take command or Rewrite, the Void's ships on the company's side in the frontier. */
    public final VoidAllies voids = new VoidAllies();

    public void update(GameState s, float dt) {
        escorts.update(s, dt);
        militia.update(s, dt);
        convoys.update(s, dt);
        wing.update(s, dt);
        voids.update(s, dt);
    }

    /** The ship is leaving the system: what is here stays here, but escorts come along. */
    public void leaveSystem() {
        escorts.leaveSystem();
        militia.clear();
        convoys.clear();
        wing.clear();
        voids.clear();
    }

    /** Every allied ship in the current system. */
    public static List<AlliedShip> all(GameState s) {
        Allies a = s.combat.allies;
        List<AlliedShip> all = new ArrayList<>(s.combat.patrol.ships());
        all.addAll(a.escorts.ships());
        all.addAll(a.militia.ships());
        all.addAll(a.convoys.ships());
        all.addAll(a.wing.ships());
        all.addAll(a.voids.ships());
        return all;
    }

    /** The nearest allied ship that is not leaving, or null. */
    public static AlliedShip nearest(GameState s, Vector3f from) {
        AlliedShip best = null;
        float bestDistance = Float.MAX_VALUE;
        for (AlliedShip ship : all(s)) {
            float distance = ship.position.distance(from);
            if (!ship.isLeaving() && !ship.isDestroyed() && distance < bestDistance) {
                bestDistance = distance;
                best = ship;
            }
        }
        return best;
    }
}
