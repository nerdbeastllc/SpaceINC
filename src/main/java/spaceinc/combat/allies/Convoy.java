package spaceinc.combat.allies;

import spaceinc.config.AllyRules;
import spaceinc.config.StationRules;
import spaceinc.directive.Aftermath;
import spaceinc.game.GameState;
import spaceinc.structures.Settlements;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Freighters flying together from one of a system's stations or gates to another. They do not fight:
 * under attack they keep on for where they are going.
 */
public final class Convoy {
    /** Km from its destination at which a freighter has arrived. */
    static final float ARRIVED = 5f;
    static final String GATE = "GATE:";
    /** The key prefix of a world a colony convoy lands on. */
    static final String BODY = "BODY:";
    /** The key of a dark outpost Kessler-Vance holds the salvage rights to. */
    static final String CLAIM = "CLAIM";

    /** A station or gate a convoy sets out from or makes for. */
    public record Endpoint(String key, String name, Supplier<Vector3f> position) {
        /** The station's owner, a story faction key, or Kessler-Vance for its claim; null for a gate or an unlisted station. */
        String owner() {
            if (CLAIM.equals(key)) return Aftermath.KESSLER_VANCE;
            return key.startsWith(GATE) || key.startsWith(BODY) ? null : StationRules.get().owner(key);
        }
    }

    /** The stations and gates of the ship's system, stations first, and a dark outpost Kessler-Vance works. */
    public static List<Endpoint> endpoints(GameState s) {
        List<Endpoint> all = new ArrayList<>();
        for (StarSystem.MarketStation st : s.starSystem.marketStations) all.add(new Endpoint(st.id, st.name, () -> st.position));
        for (StarSystem.JumpGate g : s.starSystem.jumpGates) {
            all.add(new Endpoint(GATE + g.targetSystemId, "THE " + g.targetSystemName + " GATE", () -> g.position));
        }
        Vector3f claim = Aftermath.KESSLER_VANCE.equals(Aftermath.salvageRights(s)) ? s.combat.outposts.darkHere(s) : null;
        if (claim != null) all.add(new Endpoint(CLAIM, "THE KESSLER-VANCE CLAIM", () -> claim));
        return all;
    }

    /** The endpoint here with this key, or null. */
    public static Endpoint endpoint(GameState s, String key) {
        for (Endpoint e : endpoints(s)) {
            if (e.key().equals(key)) return e;
        }
        return null;
    }

    public final Endpoint from;
    public final Endpoint to;
    /** The ESCORT contract it is for, or 0 for a convoy of the system's own traffic. */
    public final int contractId;
    final List<AlliedShip> freighters = new ArrayList<>();
    final int setOut;
    int arrived;
    /** Seconds since it set out, and when raiders come for it (negative for never). */
    double age;
    final double raidAt;
    boolean raided;
    boolean attacked;
    boolean heardAttack;
    /** For a colony convoy, the settlement its colonists are founding; null for any other. */
    Settlements.Landing landing;

    Convoy(Route route, int ships, int contractId, double raidAt) {
        this.from = route.from();
        this.to = route.to();
        this.contractId = contractId;
        this.raidAt = raidAt;
        this.setOut = ships;
        String owner = from.owner() != null ? from.owner() : to.owner();
        for (AlliedShip ship : AlliedFlight.arrive(AllyRules.FREIGHTER, AlliedShip.Role.FREIGHTER, ships, from.position().get())) {
            ship.owner = owner;
            ship.doing = "BOUND FOR " + to.name();
            freighters.add(ship);
        }
    }

    /** Where a convoy goes. */
    public record Route(Endpoint from, Endpoint to) {}

    /** The owner of its freighters, or null. */
    public String owner() {
        return freighters.isEmpty() ? from.owner() : freighters.get(0).owner;
    }

    /** Freighters still on their way. */
    public List<AlliedShip> freighters() {
        return List.copyOf(freighters);
    }

    public int arrived() {
        return arrived;
    }

    /** True once every freighter has arrived or been lost. */
    public boolean isOver() {
        return freighters.isEmpty();
    }

    /** Moves the freighters a frame; those that reach the destination are done. */
    void fly(float dt) {
        age += dt;
        Vector3f goal = to.position().get();
        for (AlliedShip ship : List.copyOf(freighters)) {
            ship.flyToward(goal, dt);
            if (ship.attacked) attacked = true;
            if (ship.position.distance(goal) <= ARRIVED) {
                freighters.remove(ship);
                arrived++;
            }
        }
    }

    /** The middle of the convoy, where raiders aim. */
    Vector3f centre() {
        Vector3f centre = new Vector3f();
        for (AlliedShip ship : freighters) centre.add(ship.position);
        return freighters.isEmpty() ? centre : centre.div(freighters.size());
    }
}
