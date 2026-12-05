package spaceinc.combat.allies;

import spaceinc.config.AllyRules;
import spaceinc.config.SettlementRules;
import spaceinc.game.GameState;
import spaceinc.structures.Settlements;
import spaceinc.world.Bodies;

import org.joml.Vector3f;

/**
 * Holdout colonists on their way to a settlement: once its wait is over and the ship is in the
 * system, freighters come in from the outer system and make for the world. Raiders may go for them.
 */
final class ColonyConvoys {
    /** The key of the outer-system endpoint a colony convoy comes in from. */
    static final String EDGE = "EDGE";

    private ColonyConvoys() {}

    /** Sets out the convoy of each landing due here that is not already flying. */
    static void start(GameState s, Convoys convoys) {
        for (Settlements.Landing landing : s.settlements.landings()) {
            if (!landing.systemId().equals(s.currentSystemId) || s.playClock.seconds() < landing.setsOutAt()) continue;
            if (convoys.isLanding(landing)) continue;
            Convoy c = convoy(s, landing);
            if (c != null) convoys.start(s, c);
        }
    }

    private static Convoy convoy(GameState s, Settlements.Landing landing) {
        Bodies.Body body = Bodies.find(s.starSystem, landing.body());
        if (body == null) return null;
        SettlementRules.Found rules = SettlementRules.get().found();
        Vector3f out = new Vector3f((float) Math.cos(landing.angle()), 0f, (float) Math.sin(landing.angle()));
        Vector3f edge = new Vector3f(out).mul((float) (body.radius() + rules.startKm())).add(body.position());
        Convoy.Endpoint from = new Convoy.Endpoint(EDGE, "THE OUTER SYSTEM", () -> edge);
        Convoy.Endpoint to = new Convoy.Endpoint(Convoy.BODY + body.name(), body.name(),
            () -> new Vector3f(out).mul(body.radius() * 1.1f).add(body.position()));
        double raidAt = s.combat.random.nextDouble() < AllyRules.get().convoys().raidChance() ? Convoys.raidTime(s) : -1.0;
        Convoy c = new Convoy(new Convoy.Route(from, to), rules.ships(), 0, raidAt);
        c.landing = landing;
        for (AlliedShip ship : c.freighters) ship.owner = SettlementRules.get().faction();
        return c;
    }
}
