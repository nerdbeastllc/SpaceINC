package spaceinc.structures;

import spaceinc.combat.allies.HoldoutMilitia;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.config.SettlementRules;
import spaceinc.game.GameState;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A standing settlement: its goods, needs, mood, raids, income and the ways it ends. */
class SettlementLifeTest {
    private final GameState s = SettlementFixture.ready();
    private final PlayerStructure ps = SettlementFixture.settled(s);
    private final Settlement people = ps.settlement;
    private final SettlementRules rules = SettlementRules.get();

    @Test
    void itMakesHoldoutGoodsScaledByMood() {
        people.mood = 100.0;

        SettlementFixture.runFor(s, 60.5);

        assertEquals((int) rules.level(SettlementRules.Level.SETTLEMENT).perMinute(), Settlements.made(ps));
    }

    @Test
    void aNeedMetWhenDueLiftsMood() {
        SettlementRules.Need need = people.rules().needs().get(0);
        ps.inventory.addOrStack(spaceinc.config.ItemCatalog.get().items.get(need.item()), need.count());
        people.dueAt.put(need.item(), s.playClock.seconds());
        double before = people.mood;

        s.settlements.update(s, 0.1);

        assertEquals(before + rules.mood().needMet(), people.mood, 1e-6);
        assertEquals(0, Goods.count(ps.inventory, need.item()));
    }

    @Test
    void aNeedMissedLowersMood() {
        SettlementRules.Need need = people.rules().needs().get(0);
        people.dueAt.put(need.item(), s.playClock.seconds());
        double before = people.mood;

        s.settlements.update(s, 0.1);

        assertEquals(before - rules.mood().needMissed(), people.mood, 1e-6);
        assertTrue(people.dueAt.get(need.item()) > s.playClock.seconds());
    }

    @Test
    void deliveringFillsItsNeedsFromTheHold() {
        s.ship.position.set(ps.position).add(5f, 0f, 0f);
        SettlementFixture.give(s, java.util.Map.of("VOLATILE_ICES", 50));

        String said = SettlementActions.deliver(s, ps);

        assertTrue(said.startsWith("DELIVERED"), said);
        assertEquals(20, Goods.count(ps.inventory, "VOLATILE_ICES"));
    }

    @Test
    void raidersLowerMoodAndDrivingThemOffLiftsIt() {
        double before = people.mood;
        Hostile h = HostileBrainTest.hostile(s, 2, Hostile.Mode.RAID, new Vector3f(ps.position).add(60f, 0f, 0f));
        h.doing = Hostile.Doing.CHASE;

        s.settlements.update(s, 0.1);
        assertEquals(before - rules.mood().raid(), people.mood, 1e-6);

        s.combat.hostiles.clear();
        s.settlements.update(s, 0.1);
        assertEquals(before - rules.mood().raid() + rules.mood().defended(), people.mood, 1e-6);
    }

    @Test
    void aColonyPaysItsTaxEachHour() {
        people.level = SettlementRules.Level.COLONY;
        SettlementLife.levelChanged(s, ps);
        people.mood = 100.0;
        people.nextHourAt = s.playClock.seconds();
        int before = s.credits;

        s.settlements.update(s, 0.1);

        assertEquals(before + rules.level(SettlementRules.Level.COLONY).income(), s.credits);
    }

    @Test
    void raisingAColonyNeedsRankFourAndTimeContent() {
        s.ship.position.set(ps.position).add(5f, 0f, 0f);
        assertTrue(SettlementActions.raiseProblem(s, ps).startsWith("COLONIES NEED COMPANY RANK 4"));

        SettlementFixture.rank(s, 4);
        people.mood = 90.0;
        s.settlements.update(s, 0.1);
        assertTrue(SettlementActions.raiseProblem(s, ps).contains("MUST STAY AT MOOD"));

        SettlementFixture.runFor(s, rules.colony().minutes() * 60.0 + 2.0);
        String said = SettlementActions.raise(s, ps);

        assertTrue(said.endsWith("IS NOW A COLONY UNDER THE COMPANY'S CHARTER"), said);
        assertEquals(SettlementRules.Level.COLONY, people.level);
        assertEquals(rules.level(SettlementRules.Level.COLONY).needs().size(), people.dueAt.size());
    }

    @Test
    void aColonyWithNoMoodFallsBackToASettlement() {
        people.level = SettlementRules.Level.COLONY;
        people.mood = 0.0;

        s.settlements.update(s, 0.1);

        assertEquals(SettlementRules.Level.SETTLEMENT, people.level);
        assertEquals(rules.mood().complain(), people.mood, 1e-6);
    }

    @Test
    void aSettlementWithNoMoodIsAbandoned() {
        double before = s.story.reputation.of(SettlementFixture.HOLDOUTS);
        people.mood = 0.0;

        s.settlements.update(s, 0.1);

        assertNull(Settlements.on(s, "TAU_CETI", SettlementFixture.WORLD));
        assertTrue(s.story.reputation.of(SettlementFixture.HOLDOUTS) < before);
    }

    @Test
    void beingKnockedOutHurtsMood() {
        double before = people.mood;
        ps.offline = true;

        s.settlements.update(s, 0.1);

        assertEquals(before - rules.mood().knockedOut(), people.mood, 1e-6);
    }

    @Test
    void aSettlementInGoodSpiritsRaisesMilitia() {
        SettlementFixture.standing(s, 0.0);
        assertTrue(HoldoutMilitia.defends(s));

        people.mood = rules.mood().militia() - 1.0;

        assertFalse(HoldoutMilitia.defends(s));
    }
}
