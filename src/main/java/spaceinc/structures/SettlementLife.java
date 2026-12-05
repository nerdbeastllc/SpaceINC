package spaceinc.structures;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.config.ItemCatalog;
import spaceinc.config.SettlementRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import java.util.List;
import java.util.Map;

/**
 * What a standing settlement does each frame, in any system: it makes Holdout goods, takes its
 * needs from its store when they fall due, feels raids and hits, pays a colony's income, and
 * leaves (or falls back from a colony) when its mood runs out.
 */
final class SettlementLife {
    static final double HOUR = 3600.0;

    void update(GameState s, double dt) {
        for (PlayerStructure ps : List.copyOf(Settlements.all(s))) {
            Settlement people = ps.settlement;
            noticeDanger(s, ps, people);
            if (ps.isWorking()) produce(ps, people, dt);
            takeNeeds(s, ps, people);
            hourly(s, ps, people);
            settleMood(s, ps, people);
        }
    }

    /** Its level changed (or it was founded): what it makes and needs follow. */
    static void levelChanged(GameState s, PlayerStructure ps) {
        ps.yields.clear();
        ps.yields.putAll(ps.settlement.rules().goods());
        ps.settlement.timeNeeds(s.playClock.seconds());
    }

    /** Raiders in its system, hits it takes and being knocked out all lower its mood. */
    private static void noticeDanger(GameState s, PlayerStructure ps, Settlement people) {
        SettlementRules.Mood mood = SettlementRules.get().mood();
        noticeHits(ps, people, mood);
        if (ps.systemId.equals(s.currentSystemId)) noticeRaid(s, ps, people, mood);
    }

    private static void noticeHits(PlayerStructure ps, Settlement people, SettlementRules.Mood mood) {
        int hits = ps.hitpoints.hits();
        if (hits > people.hitsSeen) people.moveMood(-mood.hit() * (hits - people.hitsSeen));
        people.hitsSeen = hits;
        if (ps.offline && !people.wasOffline) people.moveMood(-mood.knockedOut());
        people.wasOffline = ps.offline;
    }

    /** A raid starting lowers its mood; one driven off while it still stands lifts it again. */
    private static void noticeRaid(GameState s, PlayerStructure ps, Settlement people, SettlementRules.Mood mood) {
        boolean raiders = s.combat.hostiles.all().stream().anyMatch(Hostile::isThreat);
        boolean was = people.underRaid;
        people.underRaid = raiders;
        if (raiders == was) return;
        if (raiders) {
            people.moveMood(-mood.raid());
            StoryEvents.raise(s, StoryEvent.SETTLEMENT_RAIDED, people.level.name());
        } else if (ps.isWorking()) {
            people.moveMood(mood.defended());
        }
    }

    /** Makes goods at its level's rate, scaled by mood and by a habitable world, up to its store. */
    private static void produce(PlayerStructure ps, Settlement people, double dt) {
        SettlementRules.LevelRules rules = people.rules();
        int room = rules.store() - made(ps);
        if (room <= 0) {
            ps.produced = 0.0;
            return;
        }
        double share = people.habitable ? SettlementRules.get().habitableShare() : 1.0;
        ps.produced += rules.perMinute() * share * people.mood / 100.0 * dt / 60.0;
        while (ps.produced >= 1.0 && room > 0) {
            ps.produced -= 1.0;
            ps.inventory.addOrStack(ItemCatalog.get().items.get(Outposts.next(ps)), 1);
            room--;
        }
    }

    /** Units of its own goods in its store; supplies brought to it do not count. */
    static int made(PlayerStructure ps) {
        int units = 0;
        for (String item : ps.yields.keySet()) units += Goods.count(ps.inventory, item);
        return units;
    }

    /** A need that falls due is taken from its store if there is enough, and mood moves either way. */
    private static void takeNeeds(GameState s, PlayerStructure ps, Settlement people) {
        double now = s.playClock.seconds();
        for (Map.Entry<String, Double> due : people.dueAt.entrySet()) {
            if (now < due.getValue()) continue;
            SettlementRules.Need need = people.need(due.getKey());
            due.setValue(now + need.everyHours() * HOUR);
            supply(s, ps, people, need);
        }
    }

    private static void supply(GameState s, PlayerStructure ps, Settlement people, SettlementRules.Need need) {
        SettlementRules.Mood mood = SettlementRules.get().mood();
        if (Goods.count(ps.inventory, need.item()) >= need.count()) {
            Goods.take(ps.inventory, need.item(), need.count());
            people.moveMood(mood.needMet());
            StoryEvents.raise(s, StoryEvent.SETTLEMENT_SUPPLIED, people.level.name());
            return;
        }
        people.moveMood(-mood.needMissed());
        s.setStatus(people.name + " WENT WITHOUT " + need.count() + " " + Goods.code(need.item()) + " - DELIVER FROM ITS CARD");
        StoryEvents.raise(s, StoryEvent.SETTLEMENT_NEED_MISSED, people.level.name());
    }

    /** Each hour of play: a contented settlement raises Holdout standing, and a colony pays its tax. */
    private static void hourly(GameState s, PlayerStructure ps, Settlement people) {
        if (s.playClock.seconds() < people.nextHourAt) return;
        people.nextHourAt += HOUR;
        if (!ps.isWorking()) return;
        SettlementRules.Mood mood = SettlementRules.get().mood();
        if (people.mood >= mood.good()) StoryEvents.standing(s, SettlementRules.get().faction(), mood.standingPerHour());
        int income = (int) Math.round(people.rules().income() * people.mood / 100.0);
        if (income <= 0) return;
        s.credits += income;
        s.setStatus(String.format("%s PAID ITS CHARTER TAX: +%,d CR", people.name, income));
        StoryEvents.raise(s, StoryEvent.COLONY_INCOME, people.name);
    }

    /** Low mood is complained of; content mood is timed toward a colony; no mood at all ends it. */
    private static void settleMood(GameState s, PlayerStructure ps, Settlement people) {
        SettlementRules rules = SettlementRules.get();
        if (people.mood < rules.mood().complain() && !people.complained) {
            people.complained = true;
            s.setStatus(people.name + " IS UNHAPPY - SEE ITS CARD");
            StoryEvents.raise(s, StoryEvent.SETTLEMENT_UNHAPPY, people.level.name());
        } else if (people.mood >= rules.mood().complain() + 10.0) {
            people.complained = false;
        }
        boolean content = people.mood >= rules.colony().mood();
        if (!content) people.contentSince = -1.0;
        else if (people.contentSince < 0.0) people.contentSince = s.playClock.seconds();
        if (people.mood <= 0.0) giveUp(s, ps, people);
    }

    /** A colony falls back to a settlement; a settlement's colonists go home. */
    private static void giveUp(GameState s, PlayerStructure ps, Settlement people) {
        SettlementRules rules = SettlementRules.get();
        if (people.level == SettlementRules.Level.COLONY) {
            people.level = SettlementRules.Level.SETTLEMENT;
            people.mood = rules.mood().complain();
            levelChanged(s, ps);
            s.setStatus(people.name + " HAS REVOKED ITS CHARTER AND IS A SETTLEMENT AGAIN");
            StoryEvents.raise(s, StoryEvent.SETTLEMENT_LEFT, SettlementRules.Level.COLONY.name());
            return;
        }
        s.playerStructures.remove(ps);
        if (s.selectedTarget != null && s.selectedTarget.playerStructure == ps) s.selectedTarget = null;
        StoryEvents.standing(s, rules.faction(), -rules.mood().leftStanding());
        s.setStatus(people.name + " IS ABANDONED - ITS COLONISTS HAVE GONE HOME");
        StoryEvents.raise(s, StoryEvent.SETTLEMENT_LEFT, SettlementRules.Level.SETTLEMENT.name());
    }
}
