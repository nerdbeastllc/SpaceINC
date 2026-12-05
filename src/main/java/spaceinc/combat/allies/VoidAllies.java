package spaceinc.combat.allies;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.config.DirectiveRules;
import spaceinc.directive.PostGame;
import spaceinc.game.GameState;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The Void on the company's side, in the frontier after the Directive: under Take command a wing
 * that comes in close to the ship when raiders appear, and under Rewrite patrols that answer raiders
 * as the Federation's do in the core. Never saved.
 */
public final class VoidAllies {
    static final String VOID = "VOID";
    /** Km from the ship at which a wing arrives. */
    static final float WING_KM = 25f;

    private final List<AlliedShip> ships = new ArrayList<>();
    /** Seconds until they arrive, or negative when they have not been called. */
    private double arrivesIn = -1.0;

    public List<AlliedShip> ships() {
        return Collections.unmodifiableList(ships);
    }

    public void clear() {
        ships.clear();
        arrivesIn = -1.0;
    }

    public void update(GameState s, float dt) {
        DirectiveRules.VoidAllies rules = PostGame.voidAllies(s);
        if (rules == null) {
            clear();
            return;
        }
        if (ships.isEmpty()) call(s, rules, dt);
        for (AlliedShip ship : List.copyOf(ships)) fly(s, ship, dt);
        AlliedFlight.removeLost(s, ships);
        ships.removeIf(ship -> AlliedFlight.isGone(s, ship));
    }

    /** Calls them when raiders appear, never against the Void itself, and brings them in once they have had time to come. */
    private void call(GameState s, DirectiveRules.VoidAllies rules, float dt) {
        boolean raiders = s.combat.hostiles.all().stream().anyMatch(Hostile::isThreat);
        boolean voidRaiders = s.combat.hostiles.all().stream().anyMatch(h -> h.isThreat() && h.faction.key().equals(VOID));
        if (!raiders || voidRaiders) {
            arrivesIn = -1.0;
            return;
        }
        if (arrivesIn < 0.0) {
            arrivesIn = rules.seconds();
            s.setStatus(String.format("%s ANSWERING - ETA %.0f S", label(rules), arrivesIn));
            return;
        }
        arrivesIn -= dt;
        if (arrivesIn <= 0.0) arrive(s, rules);
    }

    private void arrive(GameState s, DirectiveRules.VoidAllies rules) {
        arrivesIn = -1.0;
        Vector3f centre = rules.wing() ? HostileSpawner.pointAround(s, s.ship.position, WING_KM)
            : HostileSpawner.arrivalPoint(s, s.ship.position);
        AlliedShip.Role role = rules.wing() ? AlliedShip.Role.VOID_WING : AlliedShip.Role.VOID_PATROL;
        ships.addAll(AlliedFlight.arrive(VOID, role, rules.ships(), centre));
        s.setStatus(label(rules) + " ARRIVED: " + ships.size() + " INTERCEPTORS");
    }

    static String label(DirectiveRules.VoidAllies rules) {
        return rules.wing() ? "VOID WING" : "VOID PATROL";
    }

    private static void fly(GameState s, AlliedShip ship, float dt) {
        if (ship.isLeaving() || !AlliedFlight.fightNearest(s, ship, s.ship.position, Double.MAX_VALUE, dt)) AlliedFlight.leave(s, ship, dt);
    }
}
