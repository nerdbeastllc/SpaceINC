package spaceinc.structures;

import spaceinc.config.BodyRules;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.items.OrePurity;
import spaceinc.items.ShipInventory;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.world.Bodies;

import org.joml.Vector3f;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Outposts: surface mines and gas harvesters, built on a surveyed planet or moon. They ride on their
 * body and fill their own store with what it yields, even while the ship is in another system.
 */
public final class Outposts {
    /** How close the ship must be to a body's surface to build on it, in km. */
    public static final double BUILD_RANGE = 60.0;
    /** How far out from a body's centre an outpost sits, in body radii. */
    static final float SURFACE = 1.04f;
    static final double SECONDS_PER_MINUTE = 60.0;

    /** Outposts seen under construction, so that finishing one is news but loading a game is not. */
    private final Set<String> building = new HashSet<>();

    /** What config/bodies.yaml says an outpost of this type produces. */
    public static BodyRules.Outpost rules(StructureType type) {
        return BodyRules.get().outpost(type.name());
    }

    /** Builds an outpost of this type on the targeted body. @return what happened, for the status line */
    public static String place(GameState s, StructureType type) {
        Bodies.Body body = targetBody(s);
        String problem = problem(s, type, body);
        if (problem != null) return problem;
        Map<String, Integer> yields = yields(s, type, body);
        if (yields.isEmpty()) return body.name() + " HAS NOTHING A " + type.displayName + " CAN TAKE";
        PlayerStructure ps = new PlayerStructure("PSTRUCT_" + (s.nextStructureId++), s.currentSystemId, type, body.position());
        Vector3f toShip = new Vector3f(s.ship.position).sub(body.position());
        ps.body = body.name();
        ps.bodyAngle = (float) Math.atan2(toShip.z, toShip.x);
        ps.yields.putAll(yields);
        ps.yieldFactor = OrePurity.yieldFactor(deposits(s, body));
        anchor(ps, body);
        s.playerStructures.add(ps);
        s.selectedTarget = TargetInfo.forStructure(ps);
        return "PLACED PROTO " + type.displayName + " ON " + body.name() + " - ASSIGN BUILDER DRONES";
    }

    /** The targeted planet or moon here, or null. */
    static Bodies.Body targetBody(GameState s) {
        if (s.selectedTarget == null || !s.selectedTarget.body) return null;
        return Bodies.find(s.starSystem, s.selectedTarget.name);
    }

    /** Why an outpost of this type cannot be built on this body now, or null if it can. */
    static String problem(GameState s, StructureType type, Bodies.Body body) {
        if (body == null) return "TARGET A PLANET OR MOON TO BUILD A " + type.displayName + " ON IT";
        if (!s.discoveries.surveys.isSurveyed(s.currentSystemId, body.name())) return "SURVEY " + body.name() + " FIRST (HOLD V)";
        boolean harvester = type == StructureType.GAS_HARVESTER;
        if (harvester != body.isGiant()) {
            return harvester ? "A GAS HARVESTER NEEDS A GAS OR ICE GIANT" : "A SURFACE MINE NEEDS SOLID GROUND, NOT A GIANT";
        }
        double reach = body.radius() + BUILD_RANGE;
        if (body.position().distance(s.ship.position) > reach) {
            return String.format("FLY WITHIN %.0f KM OF %s TO BUILD ON IT", reach, body.name());
        }
        if (on(s, s.currentSystemId, body.name(), type) != null) return body.name() + " ALREADY HAS A " + type.displayName;
        return null;
    }

    /** The outpost of this type on a body, or null. */
    public static PlayerStructure on(GameState s, String systemId, String body, StructureType type) {
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.type == type && body.equals(ps.body) && ps.systemId.equals(systemId)) return ps;
        }
        return null;
    }

    /** What an outpost of this type would produce on this body, by share. */
    static Map<String, Integer> yields(GameState s, StructureType type, Bodies.Body body) {
        Map<String, Integer> yields = new LinkedHashMap<>();
        if (type == StructureType.GAS_HARVESTER) {
            String good = rules(type).goods().get(body.category());
            if (good != null) yields.put(good, 1);
            return yields;
        }
        for (MineralRegistry.OreDeposit d : deposits(s, body)) yields.merge(d.ore.item.id, d.percent, Integer::sum);
        return yields;
    }

    private static List<MineralRegistry.OreDeposit> deposits(GameState s, Bodies.Body body) {
        return body.planet() != null ? body.planet().getDeposits(s.starSystem.isCoreFederation) : body.moon().deposits;
    }

    /** Each frame: outposts here ride on their bodies, finished ones are announced, and all produce. */
    public void update(GameState s, double dt) {
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.body == null) continue;
            if (ps.systemId.equals(s.currentSystemId)) follow(s, ps);
            if (!ps.type.isOutpost()) continue;
            noteFinished(s, ps);
            if (ps.isWorking()) produce(s, ps, dt);
        }
    }

    private void noteFinished(GameState s, PlayerStructure ps) {
        if (ps.proto) {
            building.add(ps.id);
        } else if (building.remove(ps.id)) {
            s.setStatus(ps.type.displayName + " ON " + ps.body + " IS ONLINE");
            StoryEvents.raise(s, StoryEvent.OUTPOST_ONLINE, ps.type.name());
        }
    }

    private static void follow(GameState s, PlayerStructure ps) {
        Bodies.Body body = Bodies.find(s.starSystem, ps.body);
        if (body != null) anchor(ps, body);
    }

    static void anchor(PlayerStructure ps, Bodies.Body body) {
        ps.position.set((float) Math.cos(ps.bodyAngle), 0f, (float) Math.sin(ps.bodyAngle))
            .mul(body.radius() * SURFACE).add(body.position());
    }

    /** Units in an outpost's store. */
    public static int stored(PlayerStructure ps) {
        int units = 0;
        for (ShipInventory.CargoItem item : ps.inventory.items) units += item.count;
        return units;
    }

    /** Fills the store at the outpost's rate; LEDGER hears when it fills up. */
    static void produce(GameState s, PlayerStructure ps, double dt) {
        BodyRules.Outpost rules = rules(ps.type);
        int room = rules.store() - stored(ps);
        if (room <= 0 || ps.yields.isEmpty()) {
            ps.produced = 0.0;
            return;
        }
        ps.produced += rules.perMinute() * ps.yieldFactor * dt / SECONDS_PER_MINUTE;
        while (ps.produced >= 1.0 && room > 0) {
            ps.produced -= 1.0;
            ps.inventory.addOrStack(ItemCatalog.get().items.get(next(ps)), 1);
            room--;
        }
        if (room == 0) {
            ps.produced = 0.0;
            s.setStatus(ps.type.displayName + " ON " + ps.body + ": STORE FULL, COLLECT FROM ITS INVENTORY");
            StoryEvents.raise(s, StoryEvent.OUTPOST_FULL, ps.type.name());
        }
    }

    /** The next item an outpost makes, picked by share. */
    static String next(PlayerStructure ps) {
        int total = ps.yields.values().stream().mapToInt(Integer::intValue).sum();
        int pick = new Random(ps.id.hashCode() * 31L + ps.made).nextInt(Math.max(1, total));
        ps.made++;
        for (Map.Entry<String, Integer> e : ps.yields.entrySet()) {
            pick -= e.getValue();
            if (pick < 0) return e.getKey();
        }
        return ps.yields.keySet().iterator().next();
    }

    /** The status line on an outpost's card. */
    public static String status(PlayerStructure ps) {
        int store = rules(ps.type).store();
        int stored = stored(ps);
        String verb = ps.type == StructureType.GAS_HARVESTER ? "HARVESTING " : "MINING ";
        if (stored >= store) return "STATUS: STORE FULL (" + stored + " / " + store + ") - COLLECT FROM INVENTORY";
        return "STATUS: " + verb + ps.body + " // STORE " + stored + " / " + store;
    }
}
