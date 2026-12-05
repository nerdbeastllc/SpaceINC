package spaceinc.combat.allies;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.config.CampaignRules;
import spaceinc.game.GameState;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * The allies a campaign brings: when raiders show up in the system of the stage under way, its
 * allied ships arrive near the player's ship a little later, fight, and leave once the raiders are
 * gone. Never saved.
 */
public final class CampaignWing {
    /** Km from the ship at which the wing arrives. */
    static final float ARRIVE_KM = 30f;

    private final List<AlliedShip> ships = new ArrayList<>();
    /** Seconds until the wing arrives, or negative when it has not been called. */
    private double arrivesIn = -1.0;

    public List<AlliedShip> ships() {
        return Collections.unmodifiableList(ships);
    }

    public void clear() {
        ships.clear();
        arrivesIn = -1.0;
    }

    /** The allies of the campaign held, if its stage is in this system; empty otherwise. */
    static Map<String, Integer> allies(GameState s) {
        CampaignRules.Stage stage = s.company.campaigns.current();
        if (stage == null || !stage.system().equals(s.currentSystemId)) return Map.of();
        return s.company.campaigns.active().allies();
    }

    public void update(GameState s, float dt) {
        if (ships.isEmpty()) call(s, dt);
        for (AlliedShip ship : List.copyOf(ships)) fly(s, ship, dt);
        AlliedFlight.removeLost(s, ships);
        ships.removeIf(ship -> AlliedFlight.isGone(s, ship));
    }

    private void call(GameState s, float dt) {
        boolean raiders = s.combat.hostiles.all().stream().anyMatch(Hostile::isThreat);
        Map<String, Integer> allies = raiders ? allies(s) : Map.of();
        if (allies.isEmpty()) {
            arrivesIn = -1.0;
            return;
        }
        if (arrivesIn < 0.0) {
            arrivesIn = CampaignRules.get().allySeconds();
            s.setStatus(String.format("%s: ALLIES INBOUND IN %.0f S", s.company.campaigns.active().name(), arrivesIn));
            return;
        }
        arrivesIn -= dt;
        if (arrivesIn <= 0.0) arrive(s, allies);
    }

    private void arrive(GameState s, Map<String, Integer> allies) {
        arrivesIn = -1.0;
        Vector3f centre = HostileSpawner.pointAround(s, s.ship.position, ARRIVE_KM);
        allies.forEach((hull, count) -> ships.addAll(AlliedFlight.arrive(hull, AlliedShip.Role.CAMPAIGN, count, centre)));
        s.setStatus("CAMPAIGN WING ARRIVED: " + ships.size() + " SHIPS");
    }

    private static void fly(GameState s, AlliedShip ship, float dt) {
        if (ship.isLeaving() || !AlliedFlight.fightNearest(s, ship, s.ship.position, Double.MAX_VALUE, dt)) AlliedFlight.leave(s, ship, dt);
    }
}
