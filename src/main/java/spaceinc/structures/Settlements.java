package spaceinc.structures;

import spaceinc.config.BodyRules;
import spaceinc.config.SettlementRules;
import spaceinc.game.GameState;
import spaceinc.story.Reputation;
import spaceinc.story.StandingBand;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.world.Bodies;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The company's settlements: founding one on a secured frontier world, the colonists on their way
 * there, and those that have landed. What a standing settlement does each frame is in
 * {@link SettlementLife}; what the player does at one is in {@link SettlementActions}.
 */
public final class Settlements {
    /** How far round from the ship a settlement sits from its world's outposts, in radians. */
    static final float BESIDE = 0.6f;

    /** Colonists on their way to a world: their convoy sets out once the ship is in that system. */
    public record Landing(String systemId, String body, float angle, double setsOutAt) {}

    private final List<Landing> landings = new ArrayList<>();
    private final SettlementLife life = new SettlementLife();

    public List<Landing> landings() {
        return List.copyOf(landings);
    }

    public void restore(List<Landing> saved) {
        landings.clear();
        landings.addAll(saved);
    }

    /** The settlements and colonies standing, in every system. */
    public static List<PlayerStructure> all(GameState s) {
        return s.playerStructures.stream().filter(ps -> ps.settlement != null).toList();
    }

    /** True if a settlement stands in this system: its raider outpost is not rebuilt. */
    public static boolean holds(GameState s, String systemId) {
        return all(s).stream().anyMatch(ps -> ps.systemId.equals(systemId));
    }

    /** The settlement on a body, or null. */
    public static PlayerStructure on(GameState s, String systemId, String body) {
        return Outposts.on(s, systemId, body, StructureType.SETTLEMENT);
    }

    /** Units of a settlement's own goods in its store. */
    public static int made(PlayerStructure ps) {
        return SettlementLife.made(ps);
    }

    public void update(GameState s, double dt) {
        life.update(s, dt);
    }

    /** Founds a settlement on the targeted world. @return what the status line says */
    public String found(GameState s) {
        Bodies.Body body = Outposts.targetBody(s);
        String problem = problem(s, body);
        if (problem != null) return problem;
        SettlementRules.Found rules = SettlementRules.get().found();
        s.credits -= rules.credits();
        Goods.takeAll(s.ship.inventory, rules.goods());
        Vector3f toShip = new Vector3f(s.ship.position).sub(body.position());
        float angle = (float) Math.atan2(toShip.z, toShip.x) + BESIDE;
        landings.add(new Landing(s.currentSystemId, body.name(), angle, s.playClock.seconds() + rules.waitSeconds()));
        StoryEvents.raise(s, StoryEvent.SETTLEMENT_FOUNDED, body.name());
        return String.format("SETTLEMENT FOUNDED ON %s - HOLDOUT COLONISTS ARRIVE IN %.0f S", body.name(), rules.waitSeconds());
    }

    /** Why a settlement cannot be founded on this body now, or null if it can. */
    public String problem(GameState s, Bodies.Body body) {
        if (body == null) return "TARGET A SURVEYED FRONTIER WORLD TO FOUND A SETTLEMENT ON IT";
        String where = SettlementSites.problem(s, body);
        if (where != null) return where;
        if (isLanding(s.currentSystemId, body.name())) return "COLONISTS ARE ALREADY ON THEIR WAY TO " + body.name();
        double reach = body.radius() + Outposts.BUILD_RANGE;
        if (body.position().distance(s.ship.position) > reach) {
            return String.format("FLY WITHIN %.0f KM OF %s TO FOUND A SETTLEMENT", reach, body.name());
        }
        String secured = SettlementSites.unsecured(s, body);
        return secured != null ? secured : cost(s);
    }

    private static String cost(GameState s) {
        SettlementRules rules = SettlementRules.get();
        int rank = rules.foundRank();
        if (s.company.ranking.rank() < rank) {
            return "SETTLEMENTS NEED COMPANY RANK " + rank + " (" + s.company.ranking.name(rank) + ")";
        }
        if (s.credits < rules.found().credits() || !Goods.hasAll(s.ship.inventory, rules.found().goods())) {
            return "FOUNDING NEEDS " + costText() + " IN THE HOLD";
        }
        return null;
    }

    /** What founding costs, for the build menu and the status line. */
    public static String costText() {
        SettlementRules.Found found = SettlementRules.get().found();
        return String.format("%,d CR, ", found.credits()) + Goods.list(found.goods());
    }

    boolean isLanding(String systemId, String body) {
        return landings.stream().anyMatch(l -> l.systemId().equals(systemId) && l.body().equals(body));
    }

    /**
     * A colony convoy has ended: with any freighter down, the settlement stands; with none, the
     * colonists are lost and the Holdouts think less of the company.
     */
    public void landed(GameState s, Landing landing, int arrived) {
        landings.remove(landing);
        if (arrived <= 0) {
            StoryEvents.standing(s, SettlementRules.get().faction(), -SettlementRules.get().found().lostStanding());
            s.setStatus("COLONISTS LOST: NO FREIGHTER REACHED " + landing.body());
            return;
        }
        Bodies.Body body = Bodies.find(s.starSystem, landing.body());
        if (body == null) return;
        PlayerStructure ps = settle(s, landing, body);
        s.setStatus(ps.settlement.name + " FOUNDED ON " + landing.body() + " - THE HOLDOUTS HAVE LANDED");
        StoryEvents.raise(s, StoryEvent.COLONISTS_LANDED, landing.body());
    }

    private static PlayerStructure settle(GameState s, Landing landing, Bodies.Body body) {
        PlayerStructure ps = new PlayerStructure("PSTRUCT_" + (s.nextStructureId++), landing.systemId(), StructureType.SETTLEMENT,
            body.position());
        ps.proto = false;
        ps.body = body.name();
        ps.bodyAngle = landing.angle();
        Outposts.anchor(ps, body);
        boolean habitable = SettlementSites.habitability(s, body) == BodyRules.Habitability.HABITABLE;
        Settlement people = new Settlement(nextName(s), habitable);
        people.mood = SettlementRules.get().mood().start();
        people.nextHourAt = s.playClock.seconds() + 3600.0;
        ps.settlement = people;
        SettlementLife.levelChanged(s, ps);
        s.playerStructures.add(ps);
        return ps;
    }

    /** The first Holdout name no settlement has yet, or a numbered one. */
    static String nextName(GameState s) {
        List<String> names = SettlementRules.get().names();
        List<String> taken = all(s).stream().map(ps -> ps.settlement.name).toList();
        for (String name : names) {
            if (!taken.contains(name)) return name;
        }
        return names.get(0) + " " + (taken.size() + 1);
    }

    /** The factions whose good standing does not drift down: the colonists', while any settlement stands. */
    public static Set<String> steadyFactions(GameState s) {
        return all(s).isEmpty() ? Set.of() : Set.of(SettlementRules.get().faction());
    }

    /** The standing founding still needs, as "FRIENDLY WITH THE HOLDOUTS (14 / 20)", or null once it is met. */
    public static String standingNeeded(GameState s) {
        if (welcome(s)) return null;
        String faction = SettlementRules.get().faction();
        Reputation reputation = s.story.reputation;
        return String.format(Locale.ROOT, "FRIENDLY WITH THE %s (%d / %d)", faction, (int) Math.floor(reputation.of(faction)),
            (int) Math.ceil(reputation.floor(StandingBand.FRIENDLY)));
    }

    /** True if the company is FRIENDLY or better with the colonists' faction. */
    static boolean welcome(GameState s) {
        return s.story.reputation.band(SettlementRules.get().faction()).atLeast(StandingBand.FRIENDLY);
    }
}
