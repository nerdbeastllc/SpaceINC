package spaceinc.combat.allies;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.config.AllyRules;
import spaceinc.config.SettlementRules;
import spaceinc.directive.Aftermath;
import spaceinc.game.GameState;
import spaceinc.story.StandingBand;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.Settlements;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Holdout militia defending a system a while after raiders appear: at Tau Ceti, from their station,
 * while the company is FRIENDLY or better with them (faster at ALLIED); and anywhere the company has
 * a settlement in good enough spirits, from the settlement. Never saved.
 */
public final class HoldoutMilitia {
    /** Where the militia launches from, and how many boats. */
    record Base(Vector3f at, int ships) {}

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

    /** True if militia would answer raiders here now. */
    public static boolean defends(GameState s) {
        return base(s) != null;
    }

    /**
     * The Holdout station at Tau Ceti for a friend of theirs, else a dark outpost they hold the salvage
     * rights to, else the keenest settlement here, else null.
     */
    static Base base(GameState s) {
        AllyRules.Militia rules = AllyRules.get().militia();
        if (rules.systemId().equals(s.currentSystemId) && s.story.reputation.band(rules.faction()).atLeast(StandingBand.FRIENDLY)) {
            StarSystem.MarketStation station = station(s, rules.stationId());
            if (station != null) return new Base(station.position, rules.ships());
        }
        Vector3f dark = Aftermath.HOLDOUTS.equals(Aftermath.salvageRights(s)) ? s.combat.outposts.darkHere(s) : null;
        if (dark != null) return new Base(dark, rules.ships());
        PlayerStructure best = null;
        for (PlayerStructure ps : Settlements.all(s)) {
            if (willDefend(s, ps) && (best == null || ps.settlement.rules().militia() > best.settlement.rules().militia())) best = ps;
        }
        return best == null ? null : new Base(best.position, best.settlement.rules().militia());
    }

    private static boolean willDefend(GameState s, PlayerStructure ps) {
        return ps.systemId.equals(s.currentSystemId) && ps.isWorking() && ps.settlement.rules().militia() > 0
            && ps.settlement.mood >= SettlementRules.get().mood().militia();
    }

    /** Seconds the militia takes to launch: less for an ally of the Holdouts. */
    static double responseSeconds(GameState s) {
        AllyRules.Militia rules = AllyRules.get().militia();
        return s.story.reputation.band(rules.faction()) == StandingBand.ALLIED ? rules.alliedSeconds() : rules.seconds();
    }

    public void update(GameState s, float dt) {
        if (ships.isEmpty()) call(s, dt);
        for (AlliedShip ship : List.copyOf(ships)) fly(s, ship, dt);
        AlliedFlight.removeLost(s, ships);
        ships.removeIf(ship -> AlliedFlight.isGone(s, ship));
    }

    private void call(GameState s, float dt) {
        boolean raiders = s.combat.hostiles.all().stream().anyMatch(Hostile::isThreat);
        Base base = raiders ? base(s) : null;
        if (base == null) {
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
        if (launchesIn <= 0.0) launch(s, base);
    }

    private void launch(GameState s, Base base) {
        launchesIn = -1.0;
        ships.addAll(AlliedFlight.arrive(AllyRules.get().militia().faction(), AlliedShip.Role.MILITIA, base.ships(), base.at()));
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
