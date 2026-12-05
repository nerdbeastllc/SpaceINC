package spaceinc.structures;

import spaceinc.company.Company;
import spaceinc.config.ItemCatalog;
import spaceinc.config.SettlementRules;
import spaceinc.discovery.SurveyScan;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.testsupport.TestGames;
import spaceinc.world.Bodies;

import java.util.List;
import java.util.Map;

/** A game at Tau Ceti with TAU CETI F surveyed, mined and ready to settle, or settled. */
final class SettlementFixture {
    static final String WORLD = "TAU CETI F";
    static final String HOLDOUTS = "HOLDOUTS";

    private SettlementFixture() {}

    /** Surveyed, with a working mine, at rank 3, FRIENDLY with the Holdouts and able to pay. */
    static GameState ready() {
        GameState s = TestGames.in("TAU_CETI");
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        survey(s);
        assertPlaced(Outposts.place(s, StructureType.SURFACE_MINE));
        Outposts.on(s, "TAU_CETI", WORLD, StructureType.SURFACE_MINE).proto = false;
        rank(s, 3);
        standing(s, 30.0);
        s.credits = 1_000_000;
        s.ship.inventory.setCapacityBonus(100_000.0, 100_000.0);
        give(s, SettlementRules.get().found().goods());
        give(s, SettlementRules.get().colony().goods());
        return s;
    }

    /** As ready, with the settlement founded and its colonists landed. */
    static PlayerStructure settled(GameState s) {
        target(s);
        String said = s.settlements.found(s);
        if (s.settlements.landings().isEmpty()) throw new AssertionError(said);
        Settlements.Landing landing = s.settlements.landings().get(0);
        s.settlements.landed(s, landing, 2);
        return Settlements.on(s, "TAU_CETI", WORLD);
    }

    static Bodies.Body target(GameState s) {
        Bodies.Body body = Bodies.find(s.starSystem, WORLD);
        s.selectedTarget = s.starSystem.describe(body.planet());
        s.ship.position.set(body.position()).add(body.radius() + 5f, 0f, 0f);
        return body;
    }

    private static void survey(GameState s) {
        target(s);
        double seconds = SurveyScan.surveySeconds(s, s.discoveries) + 0.3;
        for (double t = 0.0; t < seconds; t += 0.1) s.discoveries.update(s, true, 0.1);
        target(s);
    }

    private static void assertPlaced(String said) {
        if (!said.startsWith("PLACED PROTO")) throw new AssertionError(said);
    }

    static void rank(GameState s, int rank) {
        s.company.restore(new Company.Saved(rank, "", Company.Saved.NONE.livery(), true, 0, 1, List.of()));
    }

    static void standing(GameState s, double value) {
        s.story.reputation.adjust(HOLDOUTS, value - s.story.reputation.of(HOLDOUTS));
    }

    static void give(GameState s, Map<String, Integer> goods) {
        goods.forEach((id, n) -> s.ship.inventory.addOrStack(ItemCatalog.get().items.get(id), n));
    }

    static void runFor(GameState s, double seconds) {
        for (double t = 0.0; t < seconds; t += 1.0) {
            s.playClock.restore(s.playClock.seconds() + 1.0);
            s.settlements.update(s, 1.0);
        }
    }
}
