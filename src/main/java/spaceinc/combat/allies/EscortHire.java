package spaceinc.combat.allies;

import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.config.AllyRules;
import spaceinc.config.ReputationRules;
import spaceinc.game.GameState;
import spaceinc.story.StandingBand;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Escorts hired from a FRIENDLY faction's station: a few of its warships that fly with the ship for a
 * few hours, through gates too, and fight raiders that come near it. One hire runs at a time.
 */
public final class EscortHire {
    /** Km from the ship at which escorts hold formation, and at which they arrive. */
    static final float FORMATION = 14f;
    /** Km apart past which an escort has been left behind (the ship warped) and catches up at once. */
    static final float LEFT_BEHIND = 400f;

    /** A running hire as a save keeps it. */
    public record Saved(String faction, double until, int alive) {
        public static final Saved NONE = new Saved(null, 0.0, 0);
    }

    private final List<AlliedShip> ships = new ArrayList<>();
    /** Escorts whose hire ran out, on their way out of the system. */
    private final List<AlliedShip> departing = new ArrayList<>();
    private String faction;
    private double until;
    private int alive;

    /** The escorts here, those leaving included. */
    public List<AlliedShip> ships() {
        if (departing.isEmpty()) return Collections.unmodifiableList(ships);
        List<AlliedShip> all = new ArrayList<>(ships);
        all.addAll(departing);
        return all;
    }

    /** The faction whose escorts are hired, or null when none are. */
    public String faction() {
        return faction;
    }

    /** Escorts still alive in the running hire. */
    public int alive() {
        return alive;
    }

    /** Seconds the running hire has left; 0 when none runs. */
    public double secondsLeft(GameState s) {
        return faction == null ? 0.0 : Math.max(0.0, until - s.playClock.seconds());
    }

    public Saved saved() {
        return faction == null ? Saved.NONE : new Saved(faction, until, alive);
    }

    public void restore(Saved saved) {
        ships.clear();
        departing.clear();
        faction = saved.faction();
        until = saved.until();
        alive = saved.alive();
    }

    /** What a hire from this faction costs now: less at ALLIED. */
    public static int fee(GameState s, String owner) {
        AllyRules.Escorts rules = AllyRules.get().escorts();
        int fee = rules.fees().getOrDefault(owner, 0);
        if (s.story.reputation.band(owner) == StandingBand.ALLIED) fee = (int) Math.round(fee * rules.alliedShare());
        return fee;
    }

    /** Why this faction will not hire out escorts now, or null if it will. */
    public String refusal(GameState s, String owner) {
        if (!AllyRules.get().escorts().offeredBy(owner)) return "NO ESCORTS FOR HIRE HERE";
        if (!s.story.reputation.band(owner).atLeast(StandingBand.FRIENDLY)) {
            return "THE " + factionName(owner) + " HIRE OUT ESCORTS ONLY TO FRIENDS";
        }
        if (faction != null) return "ESCORTS ARE ALREADY HIRED";
        if (s.credits < fee(s, owner)) return "NOT ENOUGH CREDITS FOR ESCORTS";
        return null;
    }

    /** Hires escorts from this faction. @return what the status line says */
    public String hire(GameState s, String owner) {
        String refusal = refusal(s, owner);
        if (refusal != null) return refusal;
        AllyRules.Escorts rules = AllyRules.get().escorts();
        int fee = fee(s, owner);
        s.credits -= fee;
        faction = owner;
        until = s.playClock.seconds() + rules.hours() * 3600.0;
        alive = rules.ships();
        ships.clear();
        bringIn(s);
        StoryEvents.raise(s, StoryEvent.ESCORT_HIRED, owner);
        return String.format("ESCORTS HIRED: %d %s FOR %.0f H (-%,d CR)", alive, AllyRules.get().hull(owner).name() + "S",
            rules.hours(), fee);
    }

    public void update(GameState s, float dt) {
        for (AlliedShip ship : List.copyOf(departing)) AlliedFlight.leave(s, ship, dt);
        departing.removeIf(ship -> AlliedFlight.isGone(s, ship));
        if (faction == null) return;
        if (s.playClock.seconds() >= until) {
            finish(s);
            return;
        }
        if (ships.isEmpty()) arriveWithShip(s);
        for (AlliedShip ship : ships) fly(s, ship, dt);
        alive -= AlliedFlight.removeLost(s, ships);
        if (alive <= 0) allLost(s);
    }

    /** The ship has left the system: the escorts follow it, and come in again where it arrives. */
    public void leaveSystem() {
        ships.clear();
        departing.clear();
    }

    private void arriveWithShip(GameState s) {
        bringIn(s);
        StoryEvents.raise(s, StoryEvent.ESCORT_ARRIVED, faction);
    }

    private void bringIn(GameState s) {
        Vector3f centre = HostileSpawner.pointAround(s, s.ship.position, FORMATION);
        ships.addAll(AlliedFlight.arrive(faction, AlliedShip.Role.ESCORT, alive, centre));
    }

    private void fly(GameState s, AlliedShip ship, float dt) {
        if (AlliedFlight.fightNearest(s, ship, s.ship.position, AllyRules.get().escorts().guardRange(), dt)) return;
        if (ship.position.distance(s.ship.position) > LEFT_BEHIND) {
            ship.position.set(HostileSpawner.pointAround(s, s.ship.position, FORMATION));
        }
        ship.doing = "ESCORTING";
        int place = ships.indexOf(ship);
        double angle = place * 2.4 + 0.8;
        Vector3f goal = new Vector3f((float) Math.cos(angle), 0f, (float) Math.sin(angle)).mul(FORMATION).add(s.ship.position);
        ship.flyToward(goal, dt);
    }

    /** The hire ran out: the escorts say goodbye and leave, and the faction thinks a little better of the company. */
    private void finish(GameState s) {
        departing.addAll(ships);
        ships.clear();
        StoryEvents.standing(s, faction, AllyRules.get().escorts().standing());
        StoryEvents.raise(s, StoryEvent.ESCORT_ENDED, faction);
        s.setStatus("ESCORT HIRE ENDED: THE " + factionName(faction) + " ESCORTS ARE LEAVING");
        faction = null;
        alive = 0;
    }

    private void allLost(GameState s) {
        StoryEvents.standing(s, faction, -AllyRules.get().escorts().lostStanding());
        s.setStatus("ESCORT HIRE ENDED: EVERY " + factionName(faction) + " ESCORT WAS LOST");
        faction = null;
        alive = 0;
    }

    static String factionName(String key) {
        return ReputationRules.get().factions().get(key).name();
    }
}
