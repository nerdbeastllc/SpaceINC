package spaceinc.save;

import spaceinc.config.SettlementRules;
import spaceinc.proto.LandingState;
import spaceinc.proto.PlayerStructureState;
import spaceinc.proto.SaveGame;
import spaceinc.proto.SettlementState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.Settlement;
import spaceinc.structures.Settlements;

import java.util.ArrayList;
import java.util.List;

/** Settlements' people, kept with their structures, and colonists on their way. */
final class SettlementSaves {
    private SettlementSaves() {}

    static void add(PlayerStructureState.Builder b, PlayerStructure ps) {
        Settlement people = ps.settlement;
        if (people == null) return;
        b.setSettlement(SettlementState.newBuilder().setName(people.name).setHabitable(people.habitable)
            .setLevel(people.level.name()).setMood(people.mood).putAllDueAt(people.dueAt).setContentSince(people.contentSince)
            .setNextHourAt(people.nextHourAt).setHitsSeen(people.hitsSeen));
    }

    /** A settlement's people; an item config no longer defines is dropped from its needs. */
    static void restore(PlayerStructureState ss, PlayerStructure ps) {
        if (!ss.hasSettlement()) return;
        SettlementState saved = ss.getSettlement();
        Settlement people = new Settlement(saved.getName(), saved.getHabitable());
        people.restore(level(saved.getLevel()), saved.getMood(), saved.getContentSince(), saved.getNextHourAt(), saved.getHitsSeen());
        saved.getDueAtMap().forEach((item, at) -> {
            if (people.rules().needs().stream().anyMatch(n -> n.item().equals(item))) people.dueAt.put(item, at);
        });
        people.timeNeeds(saved.getNextHourAt() - 3600.0);
        ps.settlement = people;
    }

    private static SettlementRules.Level level(String name) {
        for (SettlementRules.Level level : SettlementRules.Level.values()) {
            if (level.name().equals(name)) return level;
        }
        return SettlementRules.Level.SETTLEMENT;
    }

    static void addLandings(SaveGame.Builder b, Settlements settlements) {
        for (Settlements.Landing l : settlements.landings()) {
            b.addLandings(LandingState.newBuilder().setSystemId(l.systemId()).setBody(l.body()).setAngle(l.angle())
                .setSetsOutAt(l.setsOutAt()));
        }
    }

    static List<Settlements.Landing> landings(SaveGame proto) {
        List<Settlements.Landing> all = new ArrayList<>();
        for (LandingState l : proto.getLandingsList()) {
            all.add(new Settlements.Landing(l.getSystemId(), l.getBody(), l.getAngle(), l.getSetsOutAt()));
        }
        return all;
    }
}
