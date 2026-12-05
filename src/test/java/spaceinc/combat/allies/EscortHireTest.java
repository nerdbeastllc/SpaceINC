package spaceinc.combat.allies;

import spaceinc.config.AllyRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hiring escorts from a friendly faction, flying with them, and losing or letting them go. */
class EscortHireTest {
    private static final String FEDERATION = "FEDERATION";
    private final GameState s = TestGames.sol();
    private final EscortHire escorts = s.combat.allies.escorts;
    private final AllyRules.Escorts rules = AllyRules.get().escorts();
    private final int fee = rules.fees().get(FEDERATION);

    @BeforeEach
    void begin() {
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.credits = 100_000;
    }

    private void befriend(double standing) {
        s.story.reputation.adjust(FEDERATION, standing - s.story.reputation.of(FEDERATION));
    }

    private void runFor(double seconds) {
        for (double t = 0.0; t < seconds; t += 0.1) escorts.update(s, 0.1f);
    }

    @Test
    void onlyFriendsMayHireEscorts() {
        assertEquals("THE SOLAR FEDERATION HIRE OUT ESCORTS ONLY TO FRIENDS", escorts.hire(s, FEDERATION));
        assertEquals(100_000, s.credits);
        assertEquals("NO ESCORTS FOR HIRE HERE", escorts.refusal(s, "SCAVENGERS"));
    }

    @Test
    void aFriendlyHireCostsTheFeeAndBringsTheShips() {
        befriend(30.0);

        String said = escorts.hire(s, FEDERATION);

        assertTrue(said.startsWith("ESCORTS HIRED"), said);
        assertEquals(100_000 - fee, s.credits);
        assertEquals(rules.ships(), escorts.ships().size());
        assertEquals(FEDERATION, escorts.faction());
        assertEquals("ESCORTS ARE ALREADY HIRED", escorts.refusal(s, FEDERATION));
    }

    @Test
    void alliesPayLess() {
        befriend(70.0);

        assertEquals(Math.round(fee * rules.alliedShare()), EscortHire.fee(s, FEDERATION));
    }

    @Test
    void escortsWithoutTheCreditsAreRefused() {
        befriend(30.0);
        s.credits = 10;

        assertEquals("NOT ENOUGH CREDITS FOR ESCORTS", escorts.hire(s, FEDERATION));
    }

    @Test
    void escortsFollowTheShipThroughAJump() {
        befriend(30.0);
        escorts.hire(s, FEDERATION);

        escorts.leaveSystem();
        assertTrue(escorts.ships().isEmpty());
        escorts.update(s, 0.1f);

        assertEquals(rules.ships(), escorts.ships().size());
        AlliedShip first = escorts.ships().get(0);
        assertTrue(first.position.distance(s.ship.position) < 3 * EscortHire.FORMATION);
    }

    @Test
    void whenTheHireRunsOutTheyLeaveAndStandingRises() {
        befriend(30.0);
        escorts.hire(s, FEDERATION);
        double before = s.story.reputation.of(FEDERATION);

        s.playClock.restore(s.playClock.seconds() + rules.hours() * 3600.0 + 1.0);
        escorts.update(s, 0.1f);

        escorts.update(s, 0.1f);

        assertNull(escorts.faction());
        assertEquals(before + rules.standing(), s.story.reputation.of(FEDERATION), 1e-6);
        assertTrue(escorts.ships().stream().allMatch(AlliedShip::isLeaving));
        runFor(60.0);
        assertTrue(escorts.ships().isEmpty());
    }

    @Test
    void losingEveryEscortEndsTheHireAndCostsStanding() {
        befriend(30.0);
        escorts.hire(s, FEDERATION);
        double before = s.story.reputation.of(FEDERATION);

        for (AlliedShip ship : escorts.ships()) destroy(ship);
        escorts.update(s, 0.1f);

        assertNull(escorts.faction());
        assertTrue(escorts.ships().isEmpty());
        assertEquals(before - rules.lostStanding(), s.story.reputation.of(FEDERATION), 1e-6);
        assertTrue(s.statusMsg.contains("EVERY SOLAR FEDERATION ESCORT WAS LOST"), s.statusMsg);
    }

    @Test
    void aSavedHireComesBackWithTheEscortsStillAlive() {
        befriend(30.0);
        escorts.hire(s, FEDERATION);
        destroy(escorts.ships().get(0));
        escorts.update(s, 0.1f);
        EscortHire.Saved saved = escorts.saved();

        EscortHire loaded = new EscortHire();
        loaded.restore(saved);
        loaded.update(s, 0.1f);

        assertEquals(rules.ships() - 1, loaded.alive());
        assertEquals(rules.ships() - 1, loaded.ships().size());
        assertEquals(escorts.secondsLeft(s), loaded.secondsLeft(s), 1e-6);
    }

    static void destroy(AlliedShip ship) {
        ship.hitpoints.restore(ship.hull.capacity().shield(), ship.hull.capacity().hull());
    }
}
