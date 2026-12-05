package spaceinc.combat.allies;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.config.AllyRules;
import spaceinc.game.GameState;
import spaceinc.story.StandingBand;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.world.StarSystem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The Holdouts defend their own system: while the company is FRIENDLY or better with them, militia
 * boats launch from their station a while after raiders appear, faster at ALLIED. Never saved.
 */
public final class HoldoutMilitia {
    private final List<AlliedShip> ships = new ArrayList<>();
    /** Seconds until the militia launches, or negative when it has not been called. */
    private double launchesIn = -1.0;

    public List<AlliedShip> ships() {
        return Collections.unmodifiableList(ships);
    }

    /** Seconds until a called militia launches, or negative when none is coming. */
    public double launchesIn() {
        return launchesIn;
    }

    public void clear() {
        ships.clear();
        launchesIn = -1.0;
    }

    /** True if the militia would answer raiders here now. */
    public static boolean defends(GameState s) {
        AllyRules.Militia rules = AllyRules.get().militia();
        return rules.systemId().equals(s.currentSystemId)
            && s.story.reputation.band(rules.faction()).atLeast(StandingBand.FRIENDLY);
    }

    /** Seconds the militia takes to launch: less at ALLIED. */
    static double responseSeconds(GameState s) {
        AllyRules.Militia rules = AllyRules.get().militia();
        return s.story.reputation.band(rules.faction()) == StandingBand.ALLIED ? rules.alliedSeconds() : rules.seconds();
    }

    public void update(GameState s, float dt) {
        if (!AllyRules.get().militia().systemId().equals(s.currentSystemId)) {
            clear();
            return;
        }
        if (ships.isEmpty()) call(s, dt);
        for (AlliedShip ship : List.copyOf(ships)) fly(s, ship, dt);
        AlliedFlight.removeLost(s, ships);
        ships.removeIf(ship -> AlliedFlight.isGone(s, ship));
    }

    private void call(GameState s, float dt) {
        boolean raiders = s.combat.hostiles.all().stream().anyMatch(Hostile::isThreat);
        if (!raiders || !defends(s)) {
            launchesIn = -1.0;
            return;
        }
        if (launchesIn < 0.0) {
            launchesIn = responseSeconds(s);
            s.setStatus(String.format("HOLDOUT MILITIA RESPONDING - LAUNCH IN %.0f S", launchesIn));
            StoryEvents.raise(s, StoryEvent.MILITIA_RESPONDING);
            return;
        }
        launchesIn -= dt;
        if (launchesIn <= 0.0) launch(s);
    }

    private void launch(GameState s) {
        launchesIn = -1.0;
        AllyRules.Militia rules = AllyRules.get().militia();
        StarSystem.MarketStation station = station(s, rules.stationId());
        if (station == null) return;
        ships.addAll(AlliedFlight.arrive(rules.faction(), AlliedShip.Role.MILITIA, rules.ships(), station.position));
        s.setStatus("HOLDOUT MILITIA LAUNCHED: " + ships.size() + " BOATS");
    }

    private static void fly(GameState s, AlliedShip ship, float dt) {
        if (ship.isLeaving() || !AlliedFlight.fightNearest(s, ship, ship.position, Double.MAX_VALUE, dt)) AlliedFlight.leave(s, ship, dt);
    }

    static StarSystem.MarketStation station(GameState s, String id) {
        for (StarSystem.MarketStation st : s.starSystem.marketStations) {
            if (st.id.equals(id)) return st;
        }
        return null;
    }
}
