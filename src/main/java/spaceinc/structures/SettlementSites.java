package spaceinc.structures;

import spaceinc.combat.hostiles.Outpost;
import spaceinc.config.BodyRules;
import spaceinc.config.SettlementRules;
import spaceinc.game.GameState;
import spaceinc.world.Bodies;

/** Which worlds may be settled, and whether one is secured. */
public final class SettlementSites {
    private SettlementSites() {}

    /** Why nobody can settle this world, or null if it is a fit place. */
    static String problem(GameState s, Bodies.Body body) {
        if (s.starSystem.isCoreFederation) return "THE CORE IS SETTLED ALREADY - LOOK TO THE FRONTIER";
        SettlementRules rules = SettlementRules.get();
        if (rules.excluded().contains(SettlementRules.key(s.currentSystemId, body.name()))) {
            return body.name() + " IS ALREADY THE HOLDOUTS' HOME";
        }
        if (!s.discoveries.surveys.isSurveyed(s.currentSystemId, body.name())) return "SURVEY " + body.name() + " FIRST (HOLD V)";
        BodyRules.Habitability habitability = habitability(s, body);
        if (!rules.habitability().contains(habitability)) return body.name() + " IS TOO HOSTILE TO SETTLE (" + habitability + ")";
        if (Settlements.on(s, s.currentSystemId, body.name()) != null) return body.name() + " ALREADY HAS A SETTLEMENT";
        return null;
    }

    /**
     * True if this system has a surveyed world that could be settled, and, when asked, a working
     * outpost on it: for SECOND_LANDING's steps.
     */
    public static boolean settleableHere(GameState s, boolean withOutpost) {
        for (Bodies.Body body : Bodies.all(s.starSystem)) {
            if (problem(s, body) == null && (!withOutpost || hasWorkingOutpost(s, body))) return true;
        }
        return false;
    }

    /** What is still missing for the world to be secured, or null once it is. */
    static String unsecured(GameState s, Bodies.Body body) {
        if (!hasWorkingOutpost(s, body)) return "NEEDS: A WORKING OUTPOST ON " + body.name();
        Outpost raiders = s.combat.outposts.here(s);
        if (raiders != null) return "NEEDS: THE " + raiders.name() + " IN THIS SYSTEM DESTROYED";
        if (!Settlements.welcome(s)) return "NEEDS: FRIENDLY STANDING WITH THE HOLDOUTS";
        return null;
    }

    static boolean hasWorkingOutpost(GameState s, Bodies.Body body) {
        return s.playerStructures.stream().anyMatch(ps -> ps.type.isOutpost() && body.name().equals(ps.body)
            && ps.systemId.equals(s.currentSystemId) && ps.isWorking());
    }

    public static BodyRules.Habitability habitability(GameState s, Bodies.Body body) {
        return BodyRules.get().profile(s.currentSystemId, body.name(), body.category()).habitability();
    }
}
