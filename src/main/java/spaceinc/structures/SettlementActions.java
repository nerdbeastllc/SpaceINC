package spaceinc.structures;

import spaceinc.config.SettlementRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import java.util.ArrayList;
import java.util.List;

/** What the player does at a settlement: bring it what it needs, and raise it to a colony. */
public final class SettlementActions {
    /** How close the ship must be to a settlement to hand things over, in km. */
    public static final double RANGE = 80.0;

    private SettlementActions() {}

    public static boolean inRange(GameState s, PlayerStructure ps) {
        return ps.systemId.equals(s.currentSystemId) && ps.position.distance(s.ship.position) <= RANGE;
    }

    /** Moves what its needs still lack from the hold to its store. @return what the status line says */
    public static String deliver(GameState s, PlayerStructure ps) {
        if (!inRange(s, ps)) return String.format("FLY WITHIN %.0f KM OF %s TO DELIVER", RANGE, ps.settlement.name);
        List<String> moved = new ArrayList<>();
        for (SettlementRules.Need need : ps.settlement.rules().needs()) {
            int lacking = need.count() - Goods.count(ps.inventory, need.item());
            int taken = lacking <= 0 ? 0 : Goods.take(s.ship.inventory, need.item(), lacking);
            if (taken <= 0) continue;
            ps.inventory.addOrStack(spaceinc.config.ItemCatalog.get().items.get(need.item()), taken);
            moved.add(taken + " " + Goods.code(need.item()));
        }
        if (moved.isEmpty()) return "NOTHING IN THE HOLD THAT " + ps.settlement.name + " STILL NEEDS";
        return "DELIVERED " + String.join(", ", moved) + " TO " + ps.settlement.name;
    }

    /** Raises a contented settlement to a colony under the charter. @return what the status line says */
    public static String raise(GameState s, PlayerStructure ps) {
        String problem = raiseProblem(s, ps);
        if (problem != null) return problem;
        SettlementRules.Colony rules = SettlementRules.get().colony();
        s.credits -= rules.credits();
        Goods.takeAll(s.ship.inventory, rules.goods());
        ps.settlement.level = SettlementRules.Level.COLONY;
        SettlementLife.levelChanged(s, ps);
        StoryEvents.raise(s, StoryEvent.COLONY_RAISED, ps.settlement.name);
        return ps.settlement.name + " IS NOW A COLONY UNDER THE COMPANY'S CHARTER";
    }

    /** Why it cannot be raised to a colony now, or null if it can. */
    public static String raiseProblem(GameState s, PlayerStructure ps) {
        Settlement people = ps.settlement;
        SettlementRules.Colony rules = SettlementRules.get().colony();
        if (people.level == SettlementRules.Level.COLONY) return people.name + " IS ALREADY A COLONY";
        if (s.company.ranking.rank() < rules.rank()) {
            return "COLONIES NEED COMPANY RANK " + rules.rank() + " (" + s.company.ranking.name(rules.rank()) + ")";
        }
        double minutes = contentMinutes(s, people);
        if (minutes < rules.minutes()) {
            return String.format("%s MUST STAY AT MOOD %.0f+ FOR %.0f MIN (%.0f SO FAR)", people.name, rules.mood(),
                rules.minutes(), minutes);
        }
        if (!inRange(s, ps)) return String.format("FLY WITHIN %.0f KM OF %s TO RAISE IT", RANGE, people.name);
        if (s.credits < rules.credits() || !Goods.hasAll(s.ship.inventory, rules.goods())) {
            return String.format("A COLONY NEEDS %,d CR, %s IN THE HOLD", rules.credits(), Goods.list(rules.goods()));
        }
        return null;
    }

    static double contentMinutes(GameState s, Settlement people) {
        return people.contentSince < 0.0 ? 0.0 : (s.playClock.seconds() - people.contentSince) / 60.0;
    }
}
